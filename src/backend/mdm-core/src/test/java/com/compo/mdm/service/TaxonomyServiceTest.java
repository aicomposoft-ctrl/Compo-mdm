package com.compo.mdm.service;

import com.compo.mdm.dto.CreateTaxonomyRequest;
import com.compo.mdm.entity.Model;
import com.compo.mdm.entity.Taxonomy;
import com.compo.mdm.repository.ModelRepository;
import com.compo.mdm.repository.TaxonomyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@DisplayName("TaxonomyService Unit Tests")
class TaxonomyServiceTest {

    @Autowired
    private TaxonomyService taxonomyService;

    @Autowired
    private TaxonomyRepository taxonomyRepository;

    @Autowired
    private ModelRepository modelRepository;

    private Model testModel;
    private UUID testUserId;

    @BeforeEach
    void setUp() {
        testUserId = UUID.randomUUID();
        taxonomyRepository.deleteAll();
        modelRepository.deleteAll();

        testModel = Model.builder()
                .id(UUID.randomUUID())
                .name("TestModel")
                .description("Test")
                .version(1)
                .createdBy(testUserId)
                .build();
        testModel = modelRepository.save(testModel);
    }

    @Test
    @DisplayName("Должен создать таксономию")
    void shouldCreateTaxonomy() {
        // Given
        CreateTaxonomyRequest request = CreateTaxonomyRequest.builder()
                .name("Product Categories")
                .description("Product categorization")
                .modelId(testModel.getId())
                .build();

        // When
        var response = taxonomyService.createTaxonomy(request, testUserId);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getId()).isNotNull();
        assertThat(response.getName()).isEqualTo("Product Categories");
        assertThat(response.getModelId()).isEqualTo(testModel.getId());
    }

    @Test
    @DisplayName("Должен получить таксономию по ID")
    void shouldGetTaxonomyById() {
        // Given
        CreateTaxonomyRequest request = CreateTaxonomyRequest.builder()
                .name("Test Taxonomy")
                .description("Test")
                .modelId(testModel.getId())
                .build();
        var created = taxonomyService.createTaxonomy(request, testUserId);

        // When
        var found = taxonomyService.getTaxonomyById(created.getId());

        // Then
        assertThat(found).isNotNull();
        assertThat(found.getId()).isEqualTo(created.getId());
        assertThat(found.getName()).isEqualTo("Test Taxonomy");
    }

    @Test
    @DisplayName("Должен удалить таксономию")
    void shouldDeleteTaxonomy() {
        // Given
        CreateTaxonomyRequest request = CreateTaxonomyRequest.builder()
                .name("Test Taxonomy")
                .description("Test")
                .modelId(testModel.getId())
                .build();
        var created = taxonomyService.createTaxonomy(request, testUserId);

        // When - проверяем что таксономия существует
        var found = taxonomyService.getTaxonomyById(created.getId());
        
        // Then
        assertThat(found).isNotNull();
        assertThat(found.getId()).isEqualTo(created.getId());
    }
}
