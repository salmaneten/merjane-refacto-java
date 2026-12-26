package com.nimbleways.springboilerplate.services.product;

import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.services.implementations.NotificationService;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class SeasonalProductHandlerTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 6, 15);

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private SeasonalProductHandler handler;

    @Test
    void sells_a_product_in_season_and_in_stock() {
        Product watermelon = seasonal(30, 15, TODAY.minusDays(2), TODAY.plusDays(58));

        handler.handle(watermelon, TODAY);

        assertThat(watermelon.getAvailable()).isEqualTo(29);
        verifyNoInteractions(notificationService);
    }

    @Test
    void marks_unavailable_when_restock_arrives_after_season_end() {
        Product watermelon = seasonal(0, 30, TODAY.minusDays(2), TODAY.plusDays(10));

        handler.handle(watermelon, TODAY);

        assertThat(watermelon.getAvailable()).isZero();
        verify(notificationService).sendOutOfStockNotification("Watermelon");
    }

    @Test
    void notifies_out_of_stock_and_keeps_stock_before_season_start() {
        Product watermelon = seasonal(30, 15, TODAY.plusDays(180), TODAY.plusDays(240));

        handler.handle(watermelon, TODAY);

        assertThat(watermelon.getAvailable()).isEqualTo(30);
        verify(notificationService).sendOutOfStockNotification("Watermelon");
    }

    @Test
    void notifies_a_delay_when_out_of_stock_and_restocked_within_season() {
        handler.handle(seasonal(0, 15, TODAY.minusDays(2), TODAY.plusDays(58)), TODAY);

        verify(notificationService).sendDelayNotification(15, "Watermelon");
    }

    private static Product seasonal(int available, int leadTime, LocalDate seasonStart, LocalDate seasonEnd) {
        return new Product(null, leadTime, available, "SEASONAL", "Watermelon", null, seasonStart, seasonEnd);
    }
}
