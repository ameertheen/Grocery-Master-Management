package com.grocery.category.application;

import com.grocery.category.domain.Category;

public interface GetCategory {

    Category execute(long categoryId);
}
