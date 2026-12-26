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
class ExpirableProductHandlerTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 6, 15);

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private ExpirableProductHandler handler;

    @Test
    void sells_a_product_in_stock_and_not_expired() {
        Product butter = expirable(30, TODAY.plusDays(26));

        handler.handle(butter, TODAY);

        assertThat(butter.getAvailable()).isEqualTo(29);
        verifyNoInteractions(notificationService);
    }

    @Test
    void marks_an_expired_product_unavailable() {
        LocalDate expiryDate = TODAY.minusDays(2);
        Product butter = expirable(30, expiryDate);

        handler.handle(butter, TODAY);

        assertThat(butter.getAvailable()).isZero();
        verify(notificationService).sendExpirationNotification("Butter", expiryDate);
    }

    @Test
    void sends_an_expiration_notification_when_out_of_stock_even_if_not_expired() {
        LocalDate expiryDate = TODAY.plusDays(26);

        handler.handle(expirable(0, expiryDate), TODAY);

        verify(notificationService).sendExpirationNotification("Butter", expiryDate);
    }

    private static Product expirable(int available, LocalDate expiryDate) {
        return new Product(null, 15, available, "EXPIRABLE", "Butter", expiryDate, null, null);
    }
}
