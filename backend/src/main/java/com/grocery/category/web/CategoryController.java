package com.grocery.category.web;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.grocery.category.application.ActivateCategory;
import com.grocery.category.application.BulkCreateCategories;
import com.grocery.category.application.CreateCategory;
import com.grocery.category.application.DeactivateCategory;
import com.grocery.category.application.GetCategory;
import com.grocery.category.application.ListCategories;
import com.grocery.category.application.UpdateCategory;
import com.grocery.category.domain.BulkCategoryCreate;
import com.grocery.category.domain.CategoryPage;
import com.grocery.response.ApiPage;
import com.grocery.response.ApiResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/categories")
public class CategoryController {

    private final CreateCategory createCategory;
    private final BulkCreateCategories bulkCreateCategories;
    private final ListCategories listCategories;
    private final GetCategory getCategory;
    private final UpdateCategory updateCategory;
    private final DeactivateCategory deactivateCategory;
    private final ActivateCategory activateCategory;

    public CategoryController(CreateCategory createCategory,
                              BulkCreateCategories bulkCreateCategories,
                              ListCategories listCategories,
                              GetCategory getCategory,
                              UpdateCategory updateCategory,
                              DeactivateCategory deactivateCategory,
                              ActivateCategory activateCategory) {
        this.createCategory = createCategory;
        this.bulkCreateCategories = bulkCreateCategories;
        this.listCategories = listCategories;
        this.getCategory = getCategory;
        this.updateCategory = updateCategory;
        this.deactivateCategory = deactivateCategory;
        this.activateCategory = activateCategory;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CategoryResponse>> create(@Valid @RequestBody CategoryWriteRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse<>(CategoryResponse.from(createCategory.execute(request.name()))));
    }

    @PostMapping("/bulk")
    public ResponseEntity<ApiResponse<BulkCategoryResponse>> createBulk(
            @Valid @RequestBody BulkCreateCategoriesRequest request) {
        BulkCategoryCreate result = bulkCreateCategories.execute(request.names());
        BulkCategoryResponse body = new BulkCategoryResponse(
                result.created().stream().map(CategoryResponse::from).toList(),
                result.skipped().stream()
                        .map(skipped -> new SkippedCategoryResponse(skipped.name(), skipped.reason()))
                        .toList());
        HttpStatus status = result.created().isEmpty() ? HttpStatus.OK : HttpStatus.CREATED;
        return ResponseEntity.status(status).body(new ApiResponse<>(body));
    }

    @GetMapping
    public ApiPage<CategoryResponse> list(@RequestParam(required = false) String q,
                                          @RequestParam(required = false) String active,
                                          @RequestParam(required = false) Integer page,
                                          @RequestParam(required = false) Integer size,
                                          @RequestParam(required = false) String sort,
                                          @RequestParam(required = false) String direction) {
        CategoryPage result = listCategories.execute(CategoryQueryParser.parse(q, active, page, size, sort, direction));
        List<CategoryResponse> items = result.items().stream().map(CategoryResponse::from).toList();
        return new ApiPage<>(items, new ApiPage.PageMeta(result.page(), result.size(), result.totalElements(), result.totalPages()));
    }

    @GetMapping("/{categoryId}")
    public ApiResponse<CategoryResponse> get(@PathVariable long categoryId) {
        return new ApiResponse<>(CategoryResponse.from(getCategory.execute(categoryId)));
    }

    @PatchMapping("/{categoryId}")
    public ApiResponse<CategoryResponse> update(@PathVariable long categoryId,
                                                @Valid @RequestBody CategoryWriteRequest request) {
        return new ApiResponse<>(CategoryResponse.from(updateCategory.execute(categoryId, request.name())));
    }

    @PostMapping("/{categoryId}/deactivate")
    public ApiResponse<CategoryResponse> deactivate(@PathVariable long categoryId) {
        return new ApiResponse<>(CategoryResponse.from(deactivateCategory.execute(categoryId)));
    }

    @PostMapping("/{categoryId}/activate")
    public ApiResponse<CategoryResponse> activate(@PathVariable long categoryId) {
        return new ApiResponse<>(CategoryResponse.from(activateCategory.execute(categoryId)));
    }
}
