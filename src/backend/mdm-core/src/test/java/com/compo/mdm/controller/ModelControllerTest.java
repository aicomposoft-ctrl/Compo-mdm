package com.compo.mdm.controller;

import com.compo.mdm.dto.CreateAttributeRequest;
import com.compo.mdm.dto.CreateModelRequest;
import com.compo.mdm.entity.Attribute;
import com.compo.mdm.entity.Model;
import com.compo.mdm.repository.AttributeRepository;
import com.compo.mdm.repository.ModelRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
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

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureWebMvc
@ActiveProfiles("test")
@Transactional
class ModelControllerTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private ModelRepository modelRepository;

    @Autowired
    private AttributeRepository attributeRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        modelRepository.deleteAll();
        attributeRepository.deleteAll();
    }

    @Test
    void testCreateModel_Success() throws Exception {
        CreateModelRequest request = CreateModelRequest.builder()
                .name("Product")
                .description("Product catalog")
                .attributes(new ArrayList<>())
                .build();

        mockMvc.perform(post("/api/v1/models")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Id", UUID.randomUUID().toString())
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.name").value("Product"))
                .andExpect(jsonPath("$.description").value("Product catalog"))
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.attributes").isArray());
    }

    @Test
    void testCreateModel_WithAttributes() throws Exception {
        List<CreateAttributeRequest> attributes = new ArrayList<>();
        attributes.add(CreateAttributeRequest.builder()
                .name("name")
                .type(Attribute.AttributeType.STRING)
                .required(true)
                .build());
        attributes.add(CreateAttributeRequest.builder()
                .name("price")
                .type(Attribute.AttributeType.FLOAT)
                .required(true)
                .unit("RUB")
                .build());

        CreateModelRequest request = CreateModelRequest.builder()
                .name("Product")
                .description("Product catalog")
                .attributes(attributes)
                .build();

        mockMvc.perform(post("/api/v1/models")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Id", UUID.randomUUID().toString())
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.attributes", hasSize(2)))
                .andExpect(jsonPath("$.attributes[0].name").value("name"))
                .andExpect(jsonPath("$.attributes[0].type").value("STRING"))
                .andExpect(jsonPath("$.attributes[1].name").value("price"))
                .andExpect(jsonPath("$.attributes[1].type").value("FLOAT"))
                .andExpect(jsonPath("$.attributes[1].unit").value("RUB"));
    }

    @Test
    void testCreateModel_ValidationError_EmptyName() throws Exception {
        CreateModelRequest request = CreateModelRequest.builder()
                .name("")
                .build();

        mockMvc.perform(post("/api/v1/models")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Failed"));
    }

    @Test
    void testCreateModel_DuplicateName() throws Exception {
        // Создаем первую модель
        Model existingModel = Model.builder()
                .name("Product")
                .version(1)
                .build();
        modelRepository.save(existingModel);

        // Пытаемся создать модель с тем же именем
        CreateModelRequest request = CreateModelRequest.builder()
                .name("Product")
                .build();

        mockMvc.perform(post("/api/v1/models")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("уже существует")));
    }

    @Test
    void testGetModelById_Success() throws Exception {
        Model model = Model.builder()
                .name("Product")
                .description("Product catalog")
                .version(1)
                .build();
        model = modelRepository.save(model);

        mockMvc.perform(get("/api/v1/models/{id}", model.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(model.getId().toString()))
                .andExpect(jsonPath("$.name").value("Product"))
                .andExpect(jsonPath("$.description").value("Product catalog"));
    }

    @Test
    void testGetModelById_NotFound() throws Exception {
        UUID nonExistentId = UUID.randomUUID();

        mockMvc.perform(get("/api/v1/models/{id}", nonExistentId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Resource Not Found"));
    }

    @Test
    void testGetAllModels() throws Exception {
        Model model1 = Model.builder().name("Product").version(1).build();
        Model model2 = Model.builder().name("Customer").version(1).build();
        modelRepository.save(model1);
        modelRepository.save(model2);

        mockMvc.perform(get("/api/v1/models"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].name").exists())
                .andExpect(jsonPath("$[1].name").exists());
    }
}
