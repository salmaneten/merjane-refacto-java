package com.nimbleways.springboilerplate.services.product;

import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.entities.ProductType;
import java.time.LocalDate;

public interface ProductHandler {

    ProductType supportedType();

    void handle(Product product, LocalDate today);
}
