package com.grocery.grocery.infrastructure;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.grocery.grocery.application.ActivateGroceryItem;
import com.grocery.grocery.application.CreateGroceryItem;
import com.grocery.grocery.application.DeactivateGroceryItem;
import com.grocery.grocery.application.GetGroceryItem;
import com.grocery.grocery.application.ListGroceryItems;
import com.grocery.grocery.application.UpdateGroceryItem;

@Configuration
public class GroceryUseCaseConfiguration {

    @Bean
    CreateGroceryItem createGroceryItem(GroceryApplicationService items) {
        return items::create;
    }

    @Bean
    UpdateGroceryItem updateGroceryItem(GroceryApplicationService items) {
        return items::update;
    }

    @Bean
    GetGroceryItem getGroceryItem(GroceryApplicationService items) {
        return items::get;
    }

    @Bean
    ListGroceryItems listGroceryItems(GroceryApplicationService items) {
        return items::list;
    }

    @Bean
    DeactivateGroceryItem deactivateGroceryItem(GroceryApplicationService items) {
        return items::deactivate;
    }

    @Bean
    ActivateGroceryItem activateGroceryItem(GroceryApplicationService items) {
        return items::activate;
    }
}
