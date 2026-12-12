package com.grocery.common.health;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SystemHealthServiceTest {

    @Test
    void reportsUpWhenTheDatabaseAcceptsAConnection() {
        SystemHealth health = new SystemHealthService(() -> true).current();

        assertThat(health.status()).isEqualTo("UP");
        assertThat(health.database()).isEqualTo("UP");
    }

    @Test
    void reportsDegradedWhenTheDatabaseIsUnavailable() {
        SystemHealth health = new SystemHealthService(() -> false).current();

        assertThat(health.status()).isEqualTo("DEGRADED");
        assertThat(health.database()).isEqualTo("DOWN");
    }
}
