package com.grocery.grocery.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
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

import com.grocery.exception.CorrelationIdFilter;
import com.grocery.exception.GlobalExceptionHandler;
import com.grocery.grocery.application.ActivateGroceryItem;
import com.grocery.grocery.application.CreateGroceryItem;
import com.grocery.grocery.application.DeactivateGroceryItem;
import com.grocery.grocery.application.GetGroceryItem;
import com.grocery.grocery.application.ListGroceryItems;
import com.grocery.grocery.application.UpdateGroceryItem;
import com.grocery.grocery.domain.DuplicateGroceryItemNameException;
import com.grocery.grocery.domain.GroceryItem;
import com.grocery.grocery.domain.GroceryItemNotFoundException;
import com.grocery.grocery.domain.GroceryItemPage;
import com.grocery.grocery.domain.GroceryItemQuery;
import com.grocery.grocery.domain.GroceryRuleViolationException;
import com.grocery.grocery.domain.ItemClassification;
import com.grocery.grocery.domain.ItemUnit;

@WebMvcTest(GroceryItemController.class)
@Import({GlobalExceptionHandler.class, CorrelationIdFilter.class})
class GroceryItemControllerTest {

    private static final Instant CREATED = Instant.parse("2026-04-01T09:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CreateGroceryItem createGroceryItem;

    @MockitoBean
    private ListGroceryItems listGroceryItems;

    @MockitoBean
    private GetGroceryItem getGroceryItem;

    @MockitoBean
    private UpdateGroceryItem updateGroceryItem;

    @MockitoBean
    private DeactivateGroceryItem deactivateGroceryItem;

    @MockitoBean
    private ActivateGroceryItem activateGroceryItem;

    @Test
    void createsAnItem() throws Exception {
        when(createGroceryItem.execute(3L, "Rice", "ESSENTIAL", new BigDecimal("2"), "kg")).thenReturn(rice(true));

        mockMvc.perform(post("/api/v1/grocery-items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"categoryId":3,"name":"Rice","classification":"ESSENTIAL","defaultQuantity":2,"unit":"kg"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value("Rice"))
                .andExpect(jsonPath("$.data.categoryName").value("Grains"))
                .andExpect(jsonPath("$.data.unit").value("kg"))
                .andExpect(jsonPath("$.data.defaultQuantity").value(2));
    }

    @Test
    void rejectsADuplicateName() throws Exception {
        when(createGroceryItem.execute(anyLong(), any(), any(), any(), any()))
                .thenThrow(new DuplicateGroceryItemNameException());

        mockMvc.perform(post("/api/v1/grocery-items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"categoryId":3,"name":"Rice","classification":"ESSENTIAL","defaultQuantity":2,"unit":"kg"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("DUPLICATE_NAME"));
    }

    @Test
    void rejectsAnInvalidNameQuantityUnitAndClassification() throws Exception {
        mockMvc.perform(post("/api/v1/grocery-items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"categoryId":3,"name":"   ","classification":"FOOD","defaultQuantity":0,"unit":"lb"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.error.fields[?(@.field == 'name')].message").value("must not be blank"))
                .andExpect(jsonPath("$.error.fields[?(@.field == 'defaultQuantity')].message").value("must be greater than 0"))
                .andExpect(jsonPath("$.error.fields[?(@.field == 'unit')].message").value("must be one of pcs, kg, g, l, ml, pack"))
                .andExpect(jsonPath("$.error.fields[?(@.field == 'classification')].message").value("must be ESSENTIAL, OPTIONAL, or CONDITIONAL"));
    }

    @Test
    void rejectsAnInactiveCategory() throws Exception {
        when(createGroceryItem.execute(anyLong(), any(), any(), any(), any()))
                .thenThrow(new GroceryRuleViolationException("The category is inactive."));

        mockMvc.perform(post("/api/v1/grocery-items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"categoryId":4,"name":"Rice","classification":"ESSENTIAL","defaultQuantity":1,"unit":"kg"}
                                """))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.error.code").value("RULE_VIOLATION"))
                .andExpect(jsonPath("$.error.message").value("The category is inactive."));
    }

    @Test
    void listsActiveItemsByDefaultAndCanFilter() throws Exception {
        when(listGroceryItems.execute(any())).thenReturn(new GroceryItemPage(List.of(rice(true)), 0, 20, 1, 1));

        mockMvc.perform(get("/api/v1/grocery-items").param("q", "rice").param("classification", "ESSENTIAL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].name").value("Rice"))
                .andExpect(jsonPath("$.meta.size").value(20));

        ArgumentCaptor<GroceryItemQuery> query = ArgumentCaptor.forClass(GroceryItemQuery.class);
        verify(listGroceryItems).execute(query.capture());
        org.junit.jupiter.api.Assertions.assertEquals(GroceryItemQuery.ActiveFilter.ACTIVE, query.getValue().active());
        org.junit.jupiter.api.Assertions.assertEquals("rice", query.getValue().nameContains());
        org.junit.jupiter.api.Assertions.assertEquals(ItemClassification.ESSENTIAL, query.getValue().classification());
    }

    @Test
    void missingItemIsNotFound() throws Exception {
        when(getGroceryItem.execute(44L)).thenThrow(new GroceryItemNotFoundException());

        mockMvc.perform(get("/api/v1/grocery-items/44"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }

    @Test
    void updatesAndReturnsAnInactiveItem() throws Exception {
        when(getGroceryItem.execute(8L)).thenReturn(rice(false));
        when(updateGroceryItem.execute(8L, null, "Basmati rice", null, null, null)).thenReturn(
                new GroceryItem(8L, 3L, "Grains", "Basmati rice", "basmati rice", ItemClassification.ESSENTIAL,
                        new BigDecimal("2"), ItemUnit.KG, false, CREATED, CREATED));

        mockMvc.perform(get("/api/v1/grocery-items/8"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(false));

        mockMvc.perform(patch("/api/v1/grocery-items/8")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Basmati rice\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Basmati rice"));
    }

    @Test
    void rejectsAnEmptyUpdate() throws Exception {
        mockMvc.perform(patch("/api/v1/grocery-items/8")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
    }

    @Test
    void deactivatesAndActivates() throws Exception {
        when(deactivateGroceryItem.execute(8L)).thenReturn(rice(false));
        when(activateGroceryItem.execute(8L)).thenReturn(rice(true));

        mockMvc.perform(post("/api/v1/grocery-items/8/deactivate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(false));
        mockMvc.perform(post("/api/v1/grocery-items/8/activate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(true));
    }

    private static GroceryItem rice(boolean active) {
        return new GroceryItem(8L, 3L, "Grains", "Rice", "rice", ItemClassification.ESSENTIAL,
                new BigDecimal("2"), ItemUnit.KG, active, CREATED, CREATED);
    }
}
