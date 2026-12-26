package com.nimbleways.springboilerplate.services.product;

import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.entities.ProductType;
import com.nimbleways.springboilerplate.services.implementations.NotificationService;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ExpirableProductHandler implements ProductHandler {

    private final NotificationService notificationService;

    @Override
    public ProductType supportedType() {
        return ProductType.EXPIRABLE;
    }

    @Override
    public void handle(Product product, LocalDate today) {
        if (product.isInStock() && !product.isExpired(today)) {
            product.decrementStock();
            log.debug("Product {} sold, {} left", product.getId(), product.getAvailable());
        } else {
            notificationService.sendExpirationNotification(product.getName(), product.getExpiryDate());
            product.markUnavailable();
            log.warn("Product {} expired or out of stock, marked unavailable", product.getId());
        }
    }
}
