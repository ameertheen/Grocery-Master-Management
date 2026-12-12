package com.grocery.category;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Locale;
import java.util.stream.Collectors;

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
class CategoryManagementIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private String bulkNameKeyPrefix;

    @AfterEach
    void deleteRowsCreatedByThisTest() {
        jdbcTemplate.update("DELETE FROM grocery_categories WHERE name_key LIKE 'itest %'");
        if (bulkNameKeyPrefix != null) {
            jdbcTemplate.update("DELETE FROM grocery_categories WHERE name_key LIKE ?", bulkNameKeyPrefix + "%");
        }
    }

    @Test
    void categoryLifecycleAgainstMysql() throws Exception {
        String grains = "ITest Grains " + System.nanoTime();
        String renamed = "ITest Staples " + System.nanoTime();

        MvcResult created = mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + grains + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.active").value(true))
                .andReturn();
        int id = JsonPath.read(created.getResponse().getContentAsString(), "$.data.id");

        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"  " + grains.toUpperCase(Locale.ROOT) + "  \"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("DUPLICATE_NAME"));

        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));

        mockMvc.perform(get("/api/v1/categories/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value(grains));

        mockMvc.perform(get("/api/v1/categories/999999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        mockMvc.perform(patch("/api/v1/categories/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + renamed + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value(renamed));

        mockMvc.perform(get("/api/v1/categories").param("q", renamed))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(id));

        mockMvc.perform(post("/api/v1/categories/" + id + "/deactivate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(false));

        mockMvc.perform(get("/api/v1/categories").param("q", renamed))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isEmpty());

        mockMvc.perform(get("/api/v1/categories").param("q", renamed).param("active", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(id))
                .andExpect(jsonPath("$.data[0].active").value(false));

        mockMvc.perform(get("/api/v1/categories/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(false));

        mockMvc.perform(post("/api/v1/categories/" + id + "/activate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(true));
    }

    @Test
    void bulkCreateInsertsTheSampleListAndSkipsASecondPaste() throws Exception {
        bulkNameKeyPrefix = "bulktest " + System.nanoTime() + " ";
        String names = java.util.List.of(
                        "Grains & Rice",
                        "Pulses & Dals",
                        "Spices & Masalas",
                        "Oils & Ghee",
                        "Dairy Products",
                        "Vegetables",
                        "Fruits",
                        "Snacks",
                        "Personal Care",
                        "Cleaning Supplies")
                .stream()
                .map(name -> "\"" + bulkNameKeyPrefix + name + "\"")
                .collect(Collectors.joining(","));
        String body = "{\"names\":[" + names + "]}";

        mockMvc.perform(post("/api/v1/categories/bulk")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.created.length()").value(10))
                .andExpect(jsonPath("$.data.skipped").isEmpty());

        mockMvc.perform(post("/api/v1/categories/bulk")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.created").isEmpty())
                .andExpect(jsonPath("$.data.skipped.length()").value(10));
    }
}
