package com.grocery.category.infrastructure;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.grocery.category.application.ActivateCategory;
import com.grocery.category.application.BulkCreateCategories;
import com.grocery.category.application.CreateCategory;
import com.grocery.category.application.DeactivateCategory;
import com.grocery.category.application.GetCategory;
import com.grocery.category.application.ListCategories;
import com.grocery.category.application.UpdateCategory;

@Configuration
public class CategoryUseCaseConfiguration {

    @Bean
    Clock categoryClock() {
        return Clock.systemUTC();
    }

    @Bean
    CreateCategory createCategory(CategoryApplicationService categories) {
        return categories::create;
    }

    @Bean
    BulkCreateCategories bulkCreateCategories(CategoryApplicationService categories) {
        return categories::createBulk;
    }

    @Bean
    UpdateCategory updateCategory(CategoryApplicationService categories) {
        return categories::update;
    }

    @Bean
    GetCategory getCategory(CategoryApplicationService categories) {
        return categories::get;
    }

    @Bean
    ListCategories listCategories(CategoryApplicationService categories) {
        return categories::list;
    }

    @Bean
    DeactivateCategory deactivateCategory(CategoryApplicationService categories) {
        return categories::deactivate;
    }

    @Bean
    ActivateCategory activateCategory(CategoryApplicationService categories) {
        return categories::activate;
    }
}
