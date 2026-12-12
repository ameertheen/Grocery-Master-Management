package com.grocery.grocery.application;

import java.util.Optional;

public interface CategoryGateway {

    Optional<CategoryReference> findById(long id);
}
