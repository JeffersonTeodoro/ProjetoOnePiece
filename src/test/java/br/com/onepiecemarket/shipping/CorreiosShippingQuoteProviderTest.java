package br.com.onepiecemarket.shipping;

import br.com.onepiecemarket.store.StoreAddress;
import br.com.onepiecemarket.store.StoreAddressRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static br.com.onepiecemarket.shipping.ShippingExceptions.ShippingIntegrationUnavailableException;
import static br.com.onepiecemarket.shipping.ShippingExceptions.ShippingQuoteException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CorreiosShippingQuoteProviderTest {

    @Mock private CorreiosClient client;
    @Mock private StoreAddressRepository storeAddressRepository;
    @Mock private StoreAddress storeAddress;

    private CorreiosProperties properties;
    private CorreiosShippingQuoteProvider provider;

    @BeforeEach
    void setUp() {
        properties = new CorreiosProperties();
        properties.setEnvironment("homologation");
        properties.setUsername("account");
        properties.setAccessCode("access-code");
        properties.setPostingCardNumber("1234567890");
        properties.setServiceCode("03220");
        properties.setItemWeightGrams(10);
        properties.setPackageWeightGrams(200);
        properties.setPackageLengthCm(20);
        properties.setPackageWidthCm(15);
        properties.setPackageHeightCm(5);
        provider = new CorreiosShippingQuoteProvider(properties, client, storeAddressRepository);
    }

    @Test
    void quotesUsingStoreOriginConfiguredPackageAndDestination() {
        UUID storeId = UUID.randomUUID();
        when(storeAddressRepository.findById(storeId)).thenReturn(Optional.of(storeAddress));
        when(storeAddress.getPostalCode()).thenReturn("01001-001");
        when(client.quote("01001001", "01310100", 220))
                .thenReturn(new CorreiosClient.PriceAndDeliveryQuote(new BigDecimal("11.64"), 3));

        ShippingQuoteProvider.ShippingQuote quote = provider.quote(new ShippingQuoteProvider.ShippingRequest(
                storeId,
                "01310-100",
                "BR",
                List.of(new ShippingQuoteProvider.ShippingItem(
                        UUID.randomUUID(), 2, "Card", BigDecimal.TEN))));

        assertThat(quote.provider()).isEqualTo("correios");
        assertThat(quote.serviceCode()).isEqualTo("03220");
        assertThat(quote.amount()).isEqualByComparingTo("11.64");
        assertThat(quote.estimatedDeliveryDays()).isEqualTo(3);
        assertThat(quote.expiresAt()).isAfter(java.time.Instant.now());
    }

    @Test
    void refusesToQuoteUntilTheCentralContractAndPackageAreConfigured() {
        properties.setServiceCode("");

        assertThatThrownBy(() -> provider.quote(new ShippingQuoteProvider.ShippingRequest(
                UUID.randomUUID(), "01310100", "BR", List.of())))
                .isInstanceOf(ShippingIntegrationUnavailableException.class);
    }

    @Test
    void refusesInternationalAddressesAndInvalidPostalCodes() {
        assertThatThrownBy(() -> provider.quote(new ShippingQuoteProvider.ShippingRequest(
                UUID.randomUUID(), "12345678", "US", List.of())))
                .isInstanceOf(ShippingQuoteException.class)
                .hasMessage("Correios only supports Brazilian delivery addresses");

        UUID storeId = UUID.randomUUID();
        when(storeAddressRepository.findById(storeId)).thenReturn(Optional.of(storeAddress));
        when(storeAddress.getPostalCode()).thenReturn("01001001");
        assertThatThrownBy(() -> provider.quote(new ShippingQuoteProvider.ShippingRequest(
                storeId, "not-a-postal-code", "BR", List.of())))
                .isInstanceOf(ShippingQuoteException.class)
                .hasMessage("A valid eight-digit postal code is required");
    }
}
