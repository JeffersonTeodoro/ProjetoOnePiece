package br.com.onepiecemarket.shipping;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.regex.Pattern;

import static br.com.onepiecemarket.shipping.ShippingExceptions.ShippingQuoteException;

@Component
public class StoreRateShippingQuoteProvider implements ShippingQuoteProvider {

    private static final String PROVIDER_CODE = "store-rates";
    private static final Pattern POSTAL_CODE = Pattern.compile("\\d{5}-?\\d{3}");
    private final StoreShippingRateRepository rateRepository;

    public StoreRateShippingQuoteProvider(StoreShippingRateRepository rateRepository) {
        this.rateRepository = rateRepository;
    }

    @Override
    public boolean supports(String providerCode) {
        return PROVIDER_CODE.equalsIgnoreCase(providerCode);
    }

    @Override
    public ShippingQuote quote(ShippingRequest request) {
        if (!"BR".equalsIgnoreCase(request.countryCode())) {
            throw new ShippingQuoteException("Store shipping rates only support Brazilian addresses");
        }
        String postalCode = normalizePostalCode(request.postalCode());
        List<StoreShippingRate> matchingRates = rateRepository.findActiveForPostalCode(
                request.storeId(), postalCode);
        if (matchingRates.isEmpty()) {
            throw new ShippingQuoteException("This store does not deliver to the destination postal code");
        }
        if (matchingRates.size() != 1) {
            throw new ShippingQuoteException("Store shipping rates have overlapping postal-code ranges");
        }
        StoreShippingRate rate = matchingRates.getFirst();
        return new ShippingQuote(
                PROVIDER_CODE,
                rate.getId().toString(),
                rate.getLabel() + " (CEP " + rate.getPostalCodeStart() + "-" + rate.getPostalCodeEnd() + ")",
                rate.getAmount(),
                "BRL",
                rate.getEstimatedDeliveryDays(),
                Instant.now().plusSeconds(600));
    }

    private static String normalizePostalCode(String postalCode) {
        if (postalCode == null) {
            throw new ShippingQuoteException("A valid eight-digit postal code is required");
        }
        if (!POSTAL_CODE.matcher(postalCode).matches()) {
            throw new ShippingQuoteException("A valid eight-digit postal code is required");
        }
        return postalCode.replace("-", "");
    }
}
