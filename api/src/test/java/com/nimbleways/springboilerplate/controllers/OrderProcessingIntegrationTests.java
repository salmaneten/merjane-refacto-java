package com.nimbleways.springboilerplate.controllers;

import com.nimbleways.springboilerplate.entities.Order;
import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.repositories.OrderRepository;
import com.nimbleways.springboilerplate.repositories.ProductRepository;
import com.nimbleways.springboilerplate.services.implementations.NotificationService;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.HashSet;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(OrderProcessingIntegrationTests.FixedClockConfiguration.class)
class OrderProcessingIntegrationTests {

    private static final LocalDate TODAY = LocalDate.of(2026, 6, 15);

    @TestConfiguration
    static class FixedClockConfiguration {

        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(TODAY.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private NotificationService notificationService;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ProductRepository productRepository;

    @AfterEach
    void resetState() {
        orderRepository.deleteAll();
        productRepository.deleteAll();
        reset(notificationService);
    }

    @Nested
    class NormalProduct {

        @Test
        void in_stock_is_decremented_without_notification() throws Exception {
            Product cable = normal("USB Cable", 30, 15);

            processOrderOf(cable);

            assertThat(availableOf(cable)).isEqualTo(29);
            verifyNoInteractions(notificationService);
        }

        @Test
        void out_of_stock_notifies_a_delay_of_its_lead_time() throws Exception {
            Product dongle = normal("USB Dongle", 0, 10);

            processOrderOf(dongle);

            assertThat(availableOf(dongle)).isZero();
            verify(notificationService).sendDelayNotification(10, "USB Dongle");
            verifyNoMoreInteractions(notificationService);
        }

        @Test
        void out_of_stock_without_lead_time_does_nothing() throws Exception {
            Product hub = normal("USB Hub", 0, 0);

            processOrderOf(hub);

            assertThat(availableOf(hub)).isZero();
            verifyNoInteractions(notificationService);
        }
    }

    @Nested
    class SeasonalProduct {

        @Test
        void in_season_and_in_stock_is_decremented_without_notification() throws Exception {
            Product watermelon = seasonal("Watermelon", 30, 15, TODAY.minusDays(2), TODAY.plusDays(58));

            processOrderOf(watermelon);

            assertThat(availableOf(watermelon)).isEqualTo(29);
            verifyNoInteractions(notificationService);
        }

        @Test
        void in_season_and_out_of_stock_notifies_a_delay_when_restock_arrives_before_season_end() throws Exception {
            Product watermelon = seasonal("Watermelon", 0, 15, TODAY.minusDays(2), TODAY.plusDays(58));

            processOrderOf(watermelon);

            assertThat(availableOf(watermelon)).isZero();
            verify(notificationService).sendDelayNotification(15, "Watermelon");
            verifyNoMoreInteractions(notificationService);
        }

        @Test
        void out_of_stock_is_notified_unavailable_when_restock_arrives_after_season_end() throws Exception {
            Product watermelon = seasonal("Watermelon", 0, 30, TODAY.minusDays(2), TODAY.plusDays(10));

            processOrderOf(watermelon);

            assertThat(availableOf(watermelon)).isZero();
            verify(notificationService).sendOutOfStockNotification("Watermelon");
            verifyNoMoreInteractions(notificationService);
        }

        @Test
        void before_season_start_is_notified_unavailable_and_keeps_its_stock() throws Exception {
            Product grapes = seasonal("Grapes", 30, 15, TODAY.plusDays(180), TODAY.plusDays(240));

            processOrderOf(grapes);

            assertThat(availableOf(grapes)).isEqualTo(30);
            verify(notificationService).sendOutOfStockNotification("Grapes");
            verifyNoMoreInteractions(notificationService);
        }

        @Test
        void before_season_start_loses_its_stock_when_restock_arrives_after_season_end() throws Exception {
            Product grapes = seasonal("Grapes", 30, 90, TODAY.plusDays(10), TODAY.plusDays(40));

            processOrderOf(grapes);

            assertThat(availableOf(grapes)).isZero();
            verify(notificationService).sendOutOfStockNotification("Grapes");
            verifyNoMoreInteractions(notificationService);
        }

        @Test
        void on_season_start_day_is_not_sold_and_notifies_a_delay() throws Exception {
            Product strawberry = seasonal("Strawberry", 30, 15, TODAY, TODAY.plusDays(60));

            processOrderOf(strawberry);

            assertThat(availableOf(strawberry)).isEqualTo(30);
            verify(notificationService).sendDelayNotification(15, "Strawberry");
            verifyNoMoreInteractions(notificationService);
        }

        @Test
        void on_season_end_day_is_not_sold_and_is_notified_unavailable() throws Exception {
            Product strawberry = seasonal("Strawberry", 30, 15, TODAY.minusDays(60), TODAY);

            processOrderOf(strawberry);

            assertThat(availableOf(strawberry)).isZero();
            verify(notificationService).sendOutOfStockNotification("Strawberry");
            verifyNoMoreInteractions(notificationService);
        }
    }

    @Nested
    class ExpirableProduct {

        @Test
        void not_expired_and_in_stock_is_decremented_without_notification() throws Exception {
            Product butter = expirable("Butter", 30, 15, TODAY.plusDays(26));

            processOrderOf(butter);

            assertThat(availableOf(butter)).isEqualTo(29);
            verifyNoInteractions(notificationService);
        }

        @Test
        void expired_is_notified_and_marked_unavailable() throws Exception {
            LocalDate expiryDate = TODAY.minusDays(2);
            Product milk = expirable("Milk", 6, 90, expiryDate);

            processOrderOf(milk);

            assertThat(availableOf(milk)).isZero();
            verify(notificationService).sendExpirationNotification("Milk", expiryDate);
            verifyNoMoreInteractions(notificationService);
        }

        @Test
        void expiring_today_is_considered_expired() throws Exception {
            Product yogurt = expirable("Yogurt", 6, 90, TODAY);

            processOrderOf(yogurt);

            assertThat(availableOf(yogurt)).isZero();
            verify(notificationService).sendExpirationNotification("Yogurt", TODAY);
            verifyNoMoreInteractions(notificationService);
        }

        @Test
        void out_of_stock_and_not_expired_sends_an_expiration_notification() throws Exception {
            LocalDate expiryDate = TODAY.plusDays(26);
            Product butter = expirable("Butter", 0, 15, expiryDate);

            processOrderOf(butter);

            assertThat(availableOf(butter)).isZero();
            verify(notificationService).sendExpirationNotification("Butter", expiryDate);
            verifyNoMoreInteractions(notificationService);
        }
    }

    @Nested
    class WholeOrder {

        @Test
        void returns_the_processed_order_id() throws Exception {
            Order order = saveOrderOf(normal("USB Cable", 30, 15));

            mockMvc.perform(post("/orders/{orderId}/processOrder", order.getId()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(order.getId()));
        }

        @Test
        void processes_every_product_of_the_order() throws Exception {
            Product cable = normal("USB Cable", 30, 15);
            Product butter = expirable("Butter", 30, 15, TODAY.plusDays(26));
            Product watermelon = seasonal("Watermelon", 30, 15, TODAY.minusDays(2), TODAY.plusDays(58));

            processOrderOf(cable, butter, watermelon);

            assertThat(availableOf(cable)).isEqualTo(29);
            assertThat(availableOf(butter)).isEqualTo(29);
            assertThat(availableOf(watermelon)).isEqualTo(29);
        }

        @Test
        void ignores_products_of_unknown_type() throws Exception {
            Product gadget = productRepository.save(new Product(null, 15, 30, "UNKNOWN", "Gadget", null, null, null));

            processOrderOf(gadget);

            assertThat(availableOf(gadget)).isEqualTo(30);
            verifyNoInteractions(notificationService);
        }

        @Test
        void ignores_products_without_type() throws Exception {
            Product gadget = productRepository.save(new Product(null, 15, 30, null, "Gadget", null, null, null));
            Product cable = normal("USB Cable", 30, 15);

            processOrderOf(gadget, cable);

            assertThat(availableOf(gadget)).isEqualTo(30);
            assertThat(availableOf(cable)).isEqualTo(29);
            verifyNoInteractions(notificationService);
        }

        @Test
        void unknown_order_returns_not_found() throws Exception {
            mockMvc.perform(post("/orders/{orderId}/processOrder", 999_999L))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.message").value("Order 999999 not found"));
        }
    }

    private void processOrderOf(Product... products) throws Exception {
        Order order = saveOrderOf(products);
        mockMvc.perform(post("/orders/{orderId}/processOrder", order.getId()))
                .andExpect(status().isOk());
    }

    private Order saveOrderOf(Product... products) {
        Order order = new Order();
        order.setItems(new HashSet<>(Arrays.asList(products)));
        return orderRepository.save(order);
    }

    private int availableOf(Product product) {
        return productRepository.findById(product.getId()).orElseThrow().getAvailable();
    }

    private Product normal(String name, int available, int leadTime) {
        return productRepository.save(new Product(null, leadTime, available, "NORMAL", name, null, null, null));
    }

    private Product seasonal(String name, int available, int leadTime, LocalDate seasonStart, LocalDate seasonEnd) {
        return productRepository.save(new Product(null, leadTime, available, "SEASONAL", name, null, seasonStart, seasonEnd));
    }

    private Product expirable(String name, int available, int leadTime, LocalDate expiryDate) {
        return productRepository.save(new Product(null, leadTime, available, "EXPIRABLE", name, expiryDate, null, null));
    }
}
