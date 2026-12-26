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
public class SeasonalProductHandler implements ProductHandler {

    private final NotificationService notificationService;

    @Override
    public ProductType supportedType() {
        return ProductType.SEASONAL;
    }

    @Override
    public void handle(Product product, LocalDate today) {
        if (product.isInSeason(today) && product.isInStock()) {
            product.decrementStock();
            log.debug("Product {} sold, {} left", product.getId(), product.getAvailable());
        } else if (product.isRestockedAfterSeasonEnd(today)) {
            notificationService.sendOutOfStockNotification(product.getName());
            product.markUnavailable();
            log.warn("Product {} cannot be restocked before season end, marked unavailable", product.getId());
        } else if (product.isBeforeSeason(today)) {
            notificationService.sendOutOfStockNotification(product.getName());
            log.info("Product {} season has not started, out of stock notified", product.getId());
        } else {
            notificationService.sendDelayNotification(product.getLeadTime(), product.getName());
            log.info("Product {} out of stock, delay of {} days notified", product.getId(), product.getLeadTime());
        }
    }
}
