package com.compo.mdm.controller;

import com.compo.mdm.dto.CreateDataSourceRequest;
import com.compo.mdm.entity.DataSource;
import com.compo.mdm.repository.DataSourceRepository;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureWebMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureWebMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("DataSourceController Integration Tests")
class DataSourceControllerTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private DataSourceRepository dataSourceRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mockMvc;
    private UUID testUserId;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        testUserId = UUID.randomUUID();
        dataSourceRepository.deleteAll();
    }

    @Test
    @DisplayName("POST /api/v1/data-sources - должен создать источник данных")
    void shouldCreateDataSource() throws Exception {
        // Given
        CreateDataSourceRequest request = new CreateDataSourceRequest();
        request.setName("Test Source");
        request.setDescription("Test Description");
        request.setSourceType(DataSource.SourceType.API);
        request.setConnectionConfig(Map.of());

        // When & Then
        mockMvc.perform(post("/api/v1/data-sources")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Id", testUserId.toString())
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.name").value("Test Source"))
                .andExpect(jsonPath("$.sourceType").value("API"));
    }

    @Test
    @DisplayName("GET /api/v1/data-sources - должен вернуть список источников")
    void shouldGetDataSources() throws Exception {
        // When & Then
        mockMvc.perform(get("/api/v1/data-sources")
                        .header("X-User-Id", testUserId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    @DisplayName("GET /api/v1/data-sources/monitoring/summary - должен вернуть сводку мониторинга")
    void shouldGetMonitoringSummary() throws Exception {
        // When & Then
        mockMvc.perform(get("/api/v1/data-sources/monitoring/summary")
                        .header("X-User-Id", testUserId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDataSources").exists())
                .andExpect(jsonPath("$.activeDataSources").exists());
    }
}
