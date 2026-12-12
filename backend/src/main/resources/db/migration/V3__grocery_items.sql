-- Grocery master rows are deactivated, never deleted.
CREATE TABLE grocery_items (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    category_id BIGINT UNSIGNED NOT NULL,
    name VARCHAR(120) NOT NULL,
    name_key VARCHAR(120) NOT NULL,
    classification VARCHAR(16) NOT NULL,
    default_quantity DECIMAL(10, 3) NOT NULL,
    unit VARCHAR(8) NOT NULL,
    active TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_grocery_items_category FOREIGN KEY (category_id) REFERENCES grocery_categories (id) ON DELETE RESTRICT,
    CONSTRAINT uk_grocery_items_category_name UNIQUE (category_id, name_key),
    CONSTRAINT ck_grocery_items_classification CHECK (classification IN ('ESSENTIAL', 'OPTIONAL', 'CONDITIONAL')),
    CONSTRAINT ck_grocery_items_quantity CHECK (default_quantity > 0),
    CONSTRAINT ck_grocery_items_unit CHECK (unit IN ('pcs', 'kg', 'g', 'l', 'ml', 'pack')),
    INDEX ix_grocery_items_active_classification (active, classification),
    INDEX ix_grocery_items_name_key (name_key),
    INDEX ix_grocery_items_category_id (category_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
