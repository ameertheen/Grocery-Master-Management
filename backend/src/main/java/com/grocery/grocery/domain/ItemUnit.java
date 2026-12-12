package com.grocery.grocery.domain;

public enum ItemUnit {
    PCS("pcs"),
    KG("kg"),
    G("g"),
    L("l"),
    ML("ml"),
    PACK("pack");

    private final String code;

    ItemUnit(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    public static ItemUnit parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new InvalidGroceryItemException("unit", "must not be blank");
        }
        for (ItemUnit unit : values()) {
            if (unit.code.equals(raw)) {
                return unit;
            }
        }
        throw new InvalidGroceryItemException("unit", "must be one of pcs, kg, g, l, ml, pack");
    }
}
