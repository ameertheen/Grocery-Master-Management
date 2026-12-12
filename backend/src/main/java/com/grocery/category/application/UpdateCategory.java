package com.grocery.category.application;

import com.grocery.category.domain.Category;

public interface UpdateCategory {

    Category execute(long categoryId, String rawName);
}
