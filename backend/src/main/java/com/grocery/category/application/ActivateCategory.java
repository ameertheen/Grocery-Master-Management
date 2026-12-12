package com.grocery.category.application;

import com.grocery.category.domain.Category;

public interface ActivateCategory {

    Category execute(long categoryId);
}
