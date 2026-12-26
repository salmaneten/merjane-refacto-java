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
public class NormalProductHandler implements ProductHandler {

    private final NotificationService notificationService;

    @Override
    public ProductType supportedType() {
        return ProductType.NORMAL;
    }

    @Override
    public void handle(Product product, LocalDate today) {
        if (product.isInStock()) {
            product.decrementStock();
            log.debug("Product {} sold, {} left", product.getId(), product.getAvailable());
        } else if (product.hasLeadTime()) {
            notificationService.sendDelayNotification(product.getLeadTime(), product.getName());
            log.info("Product {} out of stock, delay of {} days notified", product.getId(), product.getLeadTime());
        }
    }
}
