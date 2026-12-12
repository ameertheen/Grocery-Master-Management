package com.grocery.common.health;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SystemHealthService {

    private final DatabaseConnectivity databaseConnectivity;

    /**
     * Not transactional. A failed database connection must be reported as
     * {@code DOWN} rather than rolling back a request transaction.
     */
    public SystemHealth current() {
        boolean databaseUp = databaseConnectivity.isAvailable();
        return new SystemHealth(databaseUp ? "UP" : "DEGRADED", databaseUp ? "UP" : "DOWN");
    }
}
