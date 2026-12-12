package com.grocery.grocery.web;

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

import com.grocery.grocery.application.ActivateGroceryItem;
import com.grocery.grocery.application.CreateGroceryItem;
import com.grocery.grocery.application.DeactivateGroceryItem;
import com.grocery.grocery.application.GetGroceryItem;
import com.grocery.grocery.application.ListGroceryItems;
import com.grocery.grocery.application.UpdateGroceryItem;
import com.grocery.grocery.domain.GroceryItemPage;
import com.grocery.response.ApiPage;
import com.grocery.response.ApiResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/grocery-items")
public class GroceryItemController {

    private final CreateGroceryItem createGroceryItem;
    private final ListGroceryItems listGroceryItems;
    private final GetGroceryItem getGroceryItem;
    private final UpdateGroceryItem updateGroceryItem;
    private final DeactivateGroceryItem deactivateGroceryItem;
    private final ActivateGroceryItem activateGroceryItem;

    public GroceryItemController(CreateGroceryItem createGroceryItem,
                                 ListGroceryItems listGroceryItems,
                                 GetGroceryItem getGroceryItem,
                                 UpdateGroceryItem updateGroceryItem,
                                 DeactivateGroceryItem deactivateGroceryItem,
                                 ActivateGroceryItem activateGroceryItem) {
        this.createGroceryItem = createGroceryItem;
        this.listGroceryItems = listGroceryItems;
        this.getGroceryItem = getGroceryItem;
        this.updateGroceryItem = updateGroceryItem;
        this.deactivateGroceryItem = deactivateGroceryItem;
        this.activateGroceryItem = activateGroceryItem;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<GroceryItemResponse>> create(@Valid @RequestBody CreateGroceryItemRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(GroceryItemResponse.from(
                createGroceryItem.execute(
                        request.categoryId(),
                        request.name(),
                        request.classification(),
                        request.defaultQuantity(),
                        request.unit()))));
    }

    @GetMapping
    public ApiPage<GroceryItemResponse> list(@RequestParam(required = false) String q,
                                             @RequestParam(required = false) Long categoryId,
                                             @RequestParam(required = false) String classification,
                                             @RequestParam(required = false) String active,
                                             @RequestParam(required = false) Integer page,
                                             @RequestParam(required = false) Integer size,
                                             @RequestParam(required = false) String sort,
                                             @RequestParam(required = false) String direction) {
        GroceryItemPage result = listGroceryItems.execute(GroceryItemQueryParser.parse(
                q, categoryId, classification, active, page, size, sort, direction));
        List<GroceryItemResponse> items = result.items().stream().map(GroceryItemResponse::from).toList();
        return new ApiPage<>(items, new ApiPage.PageMeta(result.page(), result.size(), result.totalElements(), result.totalPages()));
    }

    @GetMapping("/{itemId}")
    public ApiResponse<GroceryItemResponse> get(@PathVariable long itemId) {
        return new ApiResponse<>(GroceryItemResponse.from(getGroceryItem.execute(itemId)));
    }

    @PatchMapping("/{itemId}")
    public ApiResponse<GroceryItemResponse> update(@PathVariable long itemId,
                                                   @Valid @RequestBody UpdateGroceryItemRequest request) {
        return new ApiResponse<>(GroceryItemResponse.from(updateGroceryItem.execute(
                itemId,
                request.categoryId(),
                request.name(),
                request.classification(),
                request.defaultQuantity(),
                request.unit())));
    }

    @PostMapping("/{itemId}/deactivate")
    public ApiResponse<GroceryItemResponse> deactivate(@PathVariable long itemId) {
        return new ApiResponse<>(GroceryItemResponse.from(deactivateGroceryItem.execute(itemId)));
    }

    @PostMapping("/{itemId}/activate")
    public ApiResponse<GroceryItemResponse> activate(@PathVariable long itemId) {
        return new ApiResponse<>(GroceryItemResponse.from(activateGroceryItem.execute(itemId)));
    }
}
