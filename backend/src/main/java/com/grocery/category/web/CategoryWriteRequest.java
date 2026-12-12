package com.grocery.category.web;

public record CategoryWriteRequest(@ValidCategoryName String name) {
}
