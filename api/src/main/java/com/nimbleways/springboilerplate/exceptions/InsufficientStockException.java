package com.nimbleways.springboilerplate.exceptions;

public class InsufficientStockException extends RuntimeException {

    public InsufficientStockException(String productName) {
        super("Product " + productName + " is out of stock");
    }
}
