package com.nimbleways.springboilerplate.entities;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ProductTypeTest {

    @Test
    void resolves_a_known_type_from_its_name() {
        assertThat(ProductType.fromName("SEASONAL")).contains(ProductType.SEASONAL);
    }

    @Test
    void resolves_nothing_for_an_unknown_name() {
        assertThat(ProductType.fromName("UNKNOWN")).isEmpty();
    }
}
