package com.grocery.category.application;

import com.grocery.category.domain.Category;

public interface DeactivateCategory {

    Category execute(long categoryId);
}
