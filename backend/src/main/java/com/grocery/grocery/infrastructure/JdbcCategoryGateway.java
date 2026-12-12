package com.grocery.grocery.infrastructure;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.grocery.grocery.application.CategoryGateway;
import com.grocery.grocery.application.CategoryReference;

@Repository
public class JdbcCategoryGateway implements CategoryGateway {

    private final JdbcTemplate jdbcTemplate;

    public JdbcCategoryGateway(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Optional<CategoryReference> findById(long id) {
        List<CategoryReference> rows = jdbcTemplate.query(
                "SELECT id, name, active FROM grocery_categories WHERE id = ?",
                (rs, row) -> new CategoryReference(rs.getLong("id"), rs.getString("name"), rs.getBoolean("active")),
                id);
        return rows.stream().findFirst();
    }
}
