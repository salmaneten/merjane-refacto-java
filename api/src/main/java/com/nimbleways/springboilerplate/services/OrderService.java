package com.nimbleways.springboilerplate.services;

import com.nimbleways.springboilerplate.entities.Order;
import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.entities.ProductType;
import com.nimbleways.springboilerplate.exceptions.OrderNotFoundException;
import com.nimbleways.springboilerplate.repositories.OrderRepository;
import com.nimbleways.springboilerplate.services.product.ProductHandler;
import java.time.Clock;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final Clock clock;
    private final Map<ProductType, ProductHandler> handlersByType = new EnumMap<>(ProductType.class);

    public OrderService(OrderRepository orderRepository, Clock clock, List<ProductHandler> handlers) {
        this.orderRepository = orderRepository;
        this.clock = clock;
        handlers.forEach(handler -> handlersByType.put(handler.supportedType(), handler));
    }

    @Transactional
    public Long processOrder(Long orderId) {
        log.info("Processing order {}", orderId);
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));
        LocalDate today = LocalDate.now(clock);
        order.getItems().forEach(product -> handle(product, today));
        log.info("Order {} processed ({} products)", orderId, order.getItems().size());
        return order.getId();
    }

    private void handle(Product product, LocalDate today) {
        Optional<ProductHandler> handler = ProductType.fromName(product.getType()).map(handlersByType::get);
        if (handler.isPresent()) {
            handler.get().handle(product, today);
        } else {
            log.warn("Product {} has unknown type {}, ignored", product.getId(), product.getType());
        }
    }
}
