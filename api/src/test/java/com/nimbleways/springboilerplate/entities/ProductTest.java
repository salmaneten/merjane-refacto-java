package com.nimbleways.springboilerplate.entities;

import com.nimbleways.springboilerplate.exceptions.InsufficientStockException;
import java.time.LocalDate;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProductTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 6, 15);

    @Nested
    class Stock {

        @Test
        void decrementing_removes_one_unit() {
            Product product = withStock(3);

            product.decrementStock();

            assertThat(product.getAvailable()).isEqualTo(2);
        }

        @Test
        void decrementing_an_empty_stock_is_refused() {
            Product product = withStock(0);

            assertThatThrownBy(product::decrementStock)
                    .isInstanceOf(InsufficientStockException.class)
                    .hasMessage("Product Cable is out of stock");
        }

        @Test
        void marking_unavailable_empties_the_stock() {
            Product product = withStock(12);

            product.markUnavailable();

            assertThat(product.isInStock()).isFalse();
        }
    }

    @Nested
    class Expiration {

        @Test
        void is_not_expired_before_its_expiry_date() {
            assertThat(expiringOn(TODAY.plusDays(1)).isExpired(TODAY)).isFalse();
        }

        @Test
        void is_expired_on_its_expiry_date() {
            assertThat(expiringOn(TODAY).isExpired(TODAY)).isTrue();
        }

        @Test
        void is_expired_after_its_expiry_date() {
            assertThat(expiringOn(TODAY.minusDays(1)).isExpired(TODAY)).isTrue();
        }
    }

    @Nested
    class Season {

        @Test
        void is_in_season_strictly_between_its_bounds() {
            assertThat(seasonal(TODAY.minusDays(1), TODAY.plusDays(1), 0).isInSeason(TODAY)).isTrue();
        }

        @Test
        void is_not_in_season_on_its_bounds() {
            assertThat(seasonal(TODAY, TODAY.plusDays(10), 0).isInSeason(TODAY)).isFalse();
            assertThat(seasonal(TODAY.minusDays(10), TODAY, 0).isInSeason(TODAY)).isFalse();
        }

        @Test
        void is_before_season_when_the_season_starts_later() {
            assertThat(seasonal(TODAY.plusDays(1), TODAY.plusDays(10), 0).isBeforeSeason(TODAY)).isTrue();
        }

        @Test
        void is_restocked_after_season_end_when_lead_time_exceeds_remaining_season() {
            assertThat(seasonal(TODAY.minusDays(10), TODAY.plusDays(5), 6).isRestockedAfterSeasonEnd(TODAY)).isTrue();
            assertThat(seasonal(TODAY.minusDays(10), TODAY.plusDays(5), 5).isRestockedAfterSeasonEnd(TODAY)).isFalse();
        }
    }

    private static Product withStock(int available) {
        return new Product(null, 10, available, "NORMAL", "Cable", null, null, null);
    }

    private static Product expiringOn(LocalDate expiryDate) {
        return new Product(null, 10, 5, "EXPIRABLE", "Milk", expiryDate, null, null);
    }

    private static Product seasonal(LocalDate seasonStart, LocalDate seasonEnd, int leadTime) {
        return new Product(null, leadTime, 5, "SEASONAL", "Grapes", null, seasonStart, seasonEnd);
    }
}
