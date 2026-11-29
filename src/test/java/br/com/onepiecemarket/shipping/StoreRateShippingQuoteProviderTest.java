package br.com.onepiecemarket.shipping;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static br.com.onepiecemarket.shipping.ShippingExceptions.ShippingQuoteException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StoreRateShippingQuoteProviderTest {

    private final StoreShippingRateRepository repository = mock(StoreShippingRateRepository.class);
    private final StoreRateShippingQuoteProvider provider = new StoreRateShippingQuoteProvider(repository);

    @Test
    void quotesTheStoreRateForTheNormalizedPostalCode() {
        UUID storeId = UUID.randomUUID();
        UUID rateId = UUID.randomUUID();
        StoreShippingRate rate = mock(StoreShippingRate.class);
        when(repository.findActiveForPostalCode(storeId, "01310100")).thenReturn(List.of(rate));
        when(rate.getId()).thenReturn(rateId);
        when(rate.getLabel()).thenReturn("Entrega Sudeste");
        when(rate.getPostalCodeStart()).thenReturn("01000000");
        when(rate.getPostalCodeEnd()).thenReturn("09999999");
        when(rate.getAmount()).thenReturn(new BigDecimal("14.90"));
        when(rate.getEstimatedDeliveryDays()).thenReturn(null);

        ShippingQuoteProvider.ShippingQuote quote = provider.quote(
                new ShippingQuoteProvider.ShippingRequest(storeId, "01310-100", "BR", List.of()));

        assertThat(quote.provider()).isEqualTo("store-rates");
        assertThat(quote.serviceCode()).isEqualTo(rateId.toString());
        assertThat(quote.serviceName()).isEqualTo("Entrega Sudeste (CEP 01000000-09999999)");
        assertThat(quote.amount()).isEqualByComparingTo("14.90");
        assertThat(quote.estimatedDeliveryDays()).isNull();
        assertThat(quote.expiresAt()).isNotNull();
        verify(repository).findActiveForPostalCode(storeId, "01310100");
    }

    @Test
    void rejectsDestinationsWithoutAnActiveRate() {
        UUID storeId = UUID.randomUUID();
        when(repository.findActiveForPostalCode(storeId, "99999999")).thenReturn(List.of());

        assertThatThrownBy(() -> provider.quote(
                new ShippingQuoteProvider.ShippingRequest(storeId, "99999-999", "BR", List.of())))
                .isInstanceOf(ShippingQuoteException.class)
                .hasMessage("This store does not deliver to the destination postal code");
    }

    @Test
    void rejectsCountriesOutsideBrazil() {
        assertThatThrownBy(() -> provider.quote(
                new ShippingQuoteProvider.ShippingRequest(UUID.randomUUID(), "01310-100", "US", List.of())))
                .isInstanceOf(ShippingQuoteException.class)
                .hasMessage("Store shipping rates only support Brazilian addresses");
    }
}
