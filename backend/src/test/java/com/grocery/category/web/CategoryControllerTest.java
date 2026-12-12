package com.grocery.category.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.grocery.category.application.ActivateCategory;
import com.grocery.category.application.BulkCreateCategories;
import com.grocery.category.application.CreateCategory;
import com.grocery.category.application.DeactivateCategory;
import com.grocery.category.application.GetCategory;
import com.grocery.category.application.ListCategories;
import com.grocery.category.application.UpdateCategory;
import com.grocery.category.domain.BulkCategoryCreate;
import com.grocery.category.domain.Category;
import com.grocery.category.domain.CategoryNotFoundException;
import com.grocery.category.domain.CategoryPage;
import com.grocery.category.domain.CategoryQuery;
import com.grocery.category.domain.DuplicateCategoryNameException;
import com.grocery.category.domain.InvalidCategoryNamesException;
import com.grocery.category.domain.InvalidCategoryNamesException.Violation;
import com.grocery.category.domain.SkippedCategoryName;
import com.grocery.exception.CorrelationIdFilter;
import com.grocery.exception.GlobalExceptionHandler;

@WebMvcTest(CategoryController.class)
@Import({GlobalExceptionHandler.class, CorrelationIdFilter.class})
class CategoryControllerTest {

    private static final Instant CREATED = Instant.parse("2026-04-01T09:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CreateCategory createCategory;

    @MockitoBean
    private BulkCreateCategories bulkCreateCategories;

    @MockitoBean
    private ListCategories listCategories;

    @MockitoBean
    private GetCategory getCategory;

    @MockitoBean
    private UpdateCategory updateCategory;

    @MockitoBean
    private DeactivateCategory deactivateCategory;

    @MockitoBean
    private ActivateCategory activateCategory;

    @Test
    void createsACategory() throws Exception {
        when(createCategory.execute("Grains")).thenReturn(category(1L, "Grains", true));

        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Grains\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.name").value("Grains"))
                .andExpect(jsonPath("$.data.active").value(true))
                .andExpect(jsonPath("$.data.createdAt").value("2026-04-01T09:00:00Z"));
    }

    @Test
    void createsCategoriesInBulkAndReportsSkippedNames() throws Exception {
        when(bulkCreateCategories.execute(List.of("Grains & Rice", "Pulses & Dals")))
                .thenReturn(new BulkCategoryCreate(
                        List.of(category(1L, "Grains & Rice", true)),
                        List.of(new SkippedCategoryName("Pulses & Dals", "DUPLICATE_NAME"))));

        mockMvc.perform(post("/api/v1/categories/bulk")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"names\":[\"Grains & Rice\",\"Pulses & Dals\"]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.created[0].name").value("Grains & Rice"))
                .andExpect(jsonPath("$.data.skipped[0].name").value("Pulses & Dals"))
                .andExpect(jsonPath("$.data.skipped[0].reason").value("DUPLICATE_NAME"));
    }

    @Test
    void rejectsAnInvalidBulkName() throws Exception {
        when(bulkCreateCategories.execute(any())).thenThrow(new InvalidCategoryNamesException(
                List.of(new Violation("names[1]", "must be at most 80 characters"))));

        mockMvc.perform(post("/api/v1/categories/bulk")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"names\":[\"Vegetables\",\"too-long\"]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.error.fields[0].field").value("names[1]"));
    }

    @Test
    void rejectsADuplicateName() throws Exception {
        when(createCategory.execute("Grains")).thenThrow(new DuplicateCategoryNameException());

        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Grains\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("DUPLICATE_NAME"))
                .andExpect(jsonPath("$.error.fields").doesNotExist());
    }

    @Test
    void rejectsABlankName() throws Exception {
        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.error.fields[0].field").value("name"))
                .andExpect(jsonPath("$.error.fields[0].message").value("must not be blank"));
    }

    @Test
    void rejectsAnUnknownProperty() throws Exception {
        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Grains\",\"active\":true}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.error.fields").doesNotExist());
    }

    @Test
    void listsActiveCategoriesByDefault() throws Exception {
        when(listCategories.execute(any())).thenReturn(new CategoryPage(List.of(category(1L, "Grains", true)), 0, 20, 1, 1));

        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].name").value("Grains"))
                .andExpect(jsonPath("$.meta.page").value(0))
                .andExpect(jsonPath("$.meta.size").value(20))
                .andExpect(jsonPath("$.meta.totalElements").value(1));

        ArgumentCaptor<CategoryQuery> query = ArgumentCaptor.forClass(CategoryQuery.class);
        verify(listCategories).execute(query.capture());
        org.junit.jupiter.api.Assertions.assertEquals(CategoryQuery.ActiveFilter.ACTIVE, query.getValue().active());
    }

    @Test
    void listsInactiveCategoriesWhenRequested() throws Exception {
        when(listCategories.execute(any())).thenReturn(new CategoryPage(List.of(category(2L, "Soap", false)), 0, 20, 1, 1));

        mockMvc.perform(get("/api/v1/categories").param("active", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].active").value(false));

        ArgumentCaptor<CategoryQuery> query = ArgumentCaptor.forClass(CategoryQuery.class);
        verify(listCategories).execute(query.capture());
        org.junit.jupiter.api.Assertions.assertEquals(CategoryQuery.ActiveFilter.INACTIVE, query.getValue().active());
    }

    @Test
    void missingCategoryIsNotFound() throws Exception {
        when(getCategory.execute(44L)).thenThrow(new CategoryNotFoundException());

        mockMvc.perform(get("/api/v1/categories/44"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }

    @Test
    void returnsAnInactiveCategoryById() throws Exception {
        when(getCategory.execute(2L)).thenReturn(category(2L, "Soap", false));

        mockMvc.perform(get("/api/v1/categories/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(false))
                .andExpect(jsonPath("$.data.name").value("Soap"));
    }

    @Test
    void updatesACategory() throws Exception {
        when(updateCategory.execute(1L, "Rice and grains")).thenReturn(category(1L, "Rice and grains", true));

        mockMvc.perform(patch("/api/v1/categories/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Rice and grains\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Rice and grains"));
    }

    @Test
    void deactivatesACategory() throws Exception {
        when(deactivateCategory.execute(1L)).thenReturn(category(1L, "Grains", false));

        mockMvc.perform(post("/api/v1/categories/1/deactivate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(false))
                .andExpect(jsonPath("$.data.name").value("Grains"));
    }

    @Test
    void activatesACategory() throws Exception {
        when(activateCategory.execute(2L)).thenReturn(category(2L, "Soap", true));

        mockMvc.perform(post("/api/v1/categories/2/activate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(true));
    }

    private static Category category(long id, String name, boolean active) {
        return new Category(id, name, name.toLowerCase(), active, CREATED, CREATED);
    }
}
