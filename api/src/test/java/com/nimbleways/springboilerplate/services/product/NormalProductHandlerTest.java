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
class NormalProductHandlerTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 6, 15);

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private NormalProductHandler handler;

    @Test
    void sells_a_product_in_stock() {
        Product cable = normal(30, 15);

        handler.handle(cable, TODAY);

        assertThat(cable.getAvailable()).isEqualTo(29);
        verifyNoInteractions(notificationService);
    }

    @Test
    void notifies_a_delay_when_out_of_stock() {
        handler.handle(normal(0, 15), TODAY);

        verify(notificationService).sendDelayNotification(15, "USB Cable");
    }

    @Test
    void does_nothing_when_out_of_stock_without_lead_time() {
        Product cable = normal(0, 0);

        handler.handle(cable, TODAY);

        assertThat(cable.getAvailable()).isZero();
        verifyNoInteractions(notificationService);
    }

    private static Product normal(int available, int leadTime) {
        return new Product(null, leadTime, available, "NORMAL", "USB Cable", null, null, null);
    }
}
