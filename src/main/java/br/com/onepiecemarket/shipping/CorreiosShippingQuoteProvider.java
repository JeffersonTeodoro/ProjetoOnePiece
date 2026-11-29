package br.com.onepiecemarket.shipping;

import br.com.onepiecemarket.store.StoreAddressRepository;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.regex.Pattern;

import static br.com.onepiecemarket.shipping.ShippingExceptions.ShippingIntegrationUnavailableException;
import static br.com.onepiecemarket.shipping.ShippingExceptions.ShippingQuoteException;

@Component
public class CorreiosShippingQuoteProvider implements ShippingQuoteProvider {

    private static final Pattern POSTAL_CODE = Pattern.compile("\\d{8}");
    private static final String PROVIDER_CODE = "correios";
    private final CorreiosProperties properties;
    private final CorreiosClient client;
    private final StoreAddressRepository storeAddressRepository;

    public CorreiosShippingQuoteProvider(
            CorreiosProperties properties,
            CorreiosClient client,
            StoreAddressRepository storeAddressRepository) {
        this.properties = properties;
        this.client = client;
        this.storeAddressRepository = storeAddressRepository;
    }

    @Override
    public boolean supports(String providerCode) {
        return PROVIDER_CODE.equalsIgnoreCase(providerCode);
    }

    @Override
    public ShippingQuote quote(ShippingRequest request) {
        if (!properties.isConfigured()) {
            throw new ShippingIntegrationUnavailableException();
        }
        if (!"BR".equalsIgnoreCase(request.countryCode())) {
            throw new ShippingQuoteException("Correios only supports Brazilian delivery addresses");
        }
        String originPostalCode = storeAddressRepository.findById(request.storeId())
                .map(address -> normalizePostalCode(address.getPostalCode()))
                .orElseThrow(() -> new ShippingQuoteException("Store shipping origin is not configured"));
        String destinationPostalCode = normalizePostalCode(request.postalCode());
        long itemCount = request.items().stream().mapToLong(ShippingItem::quantity).sum();
        if (itemCount <= 0) {
            throw new ShippingQuoteException("Shipping quote requires at least one item");
        }
        int objectWeight;
        try {
            objectWeight = Math.addExact(
                    properties.getPackageWeightGrams(),
                    Math.multiplyExact(properties.getItemWeightGrams(), Math.toIntExact(itemCount)));
        } catch (ArithmeticException exception) {
            throw new ShippingQuoteException("Shipping package weight exceeds supported limits");
        }
        CorreiosClient.PriceAndDeliveryQuote quote = client.quote(
                originPostalCode, destinationPostalCode, objectWeight);
        if (quote.amount().signum() < 0 || quote.deliveryDays() < 0) {
            throw new ShippingQuoteException("Correios returned an invalid shipping quote");
        }
        return new ShippingQuote(
                PROVIDER_CODE,
                properties.getServiceCode(),
                "Correios - " + properties.getServiceCode(),
                quote.amount(),
                "BRL",
                quote.deliveryDays(),
                Instant.now().plusSeconds(600));
    }

    private static String normalizePostalCode(String postalCode) {
        if (postalCode == null) {
            throw new ShippingQuoteException("A valid eight-digit postal code is required");
        }
        String normalized = postalCode.replaceAll("\\D", "");
        if (!POSTAL_CODE.matcher(normalized).matches()) {
            throw new ShippingQuoteException("A valid eight-digit postal code is required");
        }
        return normalized;
    }
}
