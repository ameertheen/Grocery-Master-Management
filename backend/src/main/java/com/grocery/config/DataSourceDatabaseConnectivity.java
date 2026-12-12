package com.grocery.config;

import java.sql.Connection;

import javax.sql.DataSource;

import org.springframework.stereotype.Component;

import com.grocery.common.health.DatabaseConnectivity;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class DataSourceDatabaseConnectivity implements DatabaseConnectivity {

    private final DataSource dataSource;

    @Override
    public boolean isAvailable() {
        try (Connection connection = dataSource.getConnection()) {
            return connection.isValid(2);
        } catch (Exception exception) {
            return false;
        }
    }
}
