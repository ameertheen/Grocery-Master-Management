package com.grocery.grocery;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@EnabledIfEnvironmentVariable(named = "SPRING_DATASOURCE_PASSWORD", matches = ".+")
class GroceryMasterIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private String nameKeyPrefix;

    @AfterEach
    void deleteRowsCreatedByThisTest() {
        if (nameKeyPrefix == null) {
            return;
        }
        jdbcTemplate.update("DELETE FROM grocery_items WHERE name_key LIKE ?", nameKeyPrefix + "%");
        jdbcTemplate.update("DELETE FROM grocery_categories WHERE name_key LIKE ?", nameKeyPrefix + "%");
    }

    @Test
    void groceryItemLifecycleAgainstMysql() throws Exception {
        nameKeyPrefix = "gtest " + System.nanoTime() + " ";
        String grains = nameKeyPrefix + "Grains";
        String snacks = nameKeyPrefix + "Snacks";
        String rice = nameKeyPrefix + "Rice";
        int grainsId = createCategory(grains);
        int snacksId = createCategory(snacks);

        MvcResult created = mockMvc.perform(post("/api/v1/grocery-items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(itemJson(grainsId, rice, "ESSENTIAL", "2.5", "kg")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.categoryName").value(grains))
                .andExpect(jsonPath("$.data.defaultQuantity").value(2.5))
                .andReturn();
        int itemId = JsonPath.read(created.getResponse().getContentAsString(), "$.data.id");

        mockMvc.perform(post("/api/v1/grocery-items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(itemJson(grainsId, "  " + rice.toUpperCase() + "  ", "OPTIONAL", "1", "kg")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("DUPLICATE_NAME"));

        mockMvc.perform(post("/api/v1/grocery-items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(itemJson(snacksId, rice, "CONDITIONAL", "1", "pack")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.categoryId").value(snacksId));

        mockMvc.perform(post("/api/v1/grocery-items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(itemJson(999999999, rice + " missing", "ESSENTIAL", "1", "kg")))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.error.code").value("RULE_VIOLATION"));

        mockMvc.perform(get("/api/v1/grocery-items").param("q", rice).param("categoryId", String.valueOf(grainsId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(itemId));

        mockMvc.perform(get("/api/v1/grocery-items/" + itemId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value(rice));

        mockMvc.perform(patch("/api/v1/grocery-items/" + itemId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"defaultQuantity\":1.25,\"unit\":\"g\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.defaultQuantity").value(1.25))
                .andExpect(jsonPath("$.data.unit").value("g"));

        mockMvc.perform(post("/api/v1/grocery-items/" + itemId + "/deactivate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(false));

        mockMvc.perform(get("/api/v1/grocery-items").param("q", rice).param("categoryId", String.valueOf(grainsId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isEmpty());

        mockMvc.perform(get("/api/v1/grocery-items")
                        .param("q", rice)
                        .param("categoryId", String.valueOf(grainsId))
                        .param("active", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(itemId));

        mockMvc.perform(get("/api/v1/grocery-items/" + itemId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(false));

        mockMvc.perform(post("/api/v1/grocery-items/" + itemId + "/activate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(true));
    }

    @Test
    void activeItemsBlockCategoryDeactivation() throws Exception {
        nameKeyPrefix = "gtest " + System.nanoTime() + " ";
        String category = nameKeyPrefix + "Dairy";
        int categoryId = createCategory(category);
        mockMvc.perform(post("/api/v1/grocery-items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(itemJson(categoryId, nameKeyPrefix + "Milk", "ESSENTIAL", "1", "l")))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/categories/" + categoryId + "/deactivate"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CATEGORY_IN_USE"));

        Integer itemId = jdbcTemplate.queryForObject(
                "SELECT id FROM grocery_items WHERE name_key = ?",
                Integer.class,
                (nameKeyPrefix + "Milk").toLowerCase());
        mockMvc.perform(post("/api/v1/grocery-items/" + itemId + "/deactivate"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/categories/" + categoryId + "/deactivate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(false));
    }

    private int createCategory(String name) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.id");
    }

    private static String itemJson(int categoryId, String name, String classification, String quantity, String unit) {
        return "{\"categoryId\":" + categoryId
                + ",\"name\":\"" + name
                + "\",\"classification\":\"" + classification
                + "\",\"defaultQuantity\":" + quantity
                + ",\"unit\":\"" + unit + "\"}";
    }
}
