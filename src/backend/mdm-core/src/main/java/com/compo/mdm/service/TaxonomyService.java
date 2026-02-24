package com.compo.mdm.service;

import com.compo.mdm.dto.*;
import com.compo.mdm.entity.Model;
import com.compo.mdm.entity.Taxonomy;
import com.compo.mdm.entity.TaxonomyCategory;
import com.compo.mdm.entity.RecordTaxonomyAssignment;
import com.compo.mdm.entity.Record;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class TaxonomyService {

    private final TaxonomyRepository taxonomyRepository;
    private final TaxonomyCategoryRepository taxonomyCategoryRepository;
    private final RecordTaxonomyAssignmentRepository recordTaxonomyAssignmentRepository;
    private final ModelRepository modelRepository;
    private final RecordRepository recordRepository;

    @Transactional
    public TaxonomyResponse createTaxonomy(CreateTaxonomyRequest request, UUID userId) {
        log.debug("Creating taxonomy: {}", request.getName());

        // Валидация
        if (request.getName() == null || request.getName().trim().isEmpty()) {
            throw new ValidationException("Название таксономии обязательно");
        }

        if (taxonomyRepository.existsByNameAndTenantId(request.getName().trim(), null)) {
            throw new ValidationException("Таксономия с названием '" + request.getName() + "' уже существует");
        }

        Model model = modelRepository.findById(request.getModelId())
                .orElseThrow(() -> new ResourceNotFoundException("Модель с ID " + request.getModelId() + " не найдена"));

        Taxonomy taxonomy = Taxonomy.builder()
                .name(request.getName().trim())
                .description(request.getDescription() != null ? request.getDescription().trim() : null)
                .model(model)
                .tenantId(null) // TODO: Получать из security context
                .createdBy(userId)
                .build();

        taxonomy = taxonomyRepository.save(taxonomy);
        log.info("Taxonomy created successfully: {} (id: {})", taxonomy.getName(), taxonomy.getId());
        return TaxonomyResponse.fromEntity(taxonomy);
    }

    @Transactional(readOnly = true)
    public TaxonomyResponse getTaxonomyById(UUID id) {
        Taxonomy taxonomy = taxonomyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Таксономия с ID " + id + " не найдена"));
        return TaxonomyResponse.fromEntity(taxonomy);
    }

    @Transactional(readOnly = true)
    public List<TaxonomyResponse> getTaxonomiesByModelId(UUID modelId) {
        List<Taxonomy> taxonomies = taxonomyRepository.findByModelId(modelId);
        return taxonomies.stream()
                .map(TaxonomyResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional
    public TaxonomyCategoryResponse createCategory(UUID taxonomyId, CreateTaxonomyCategoryRequest request, UUID userId) {
        log.debug("Creating category: {} in taxonomy: {}", request.getName(), taxonomyId);

        Taxonomy taxonomy = taxonomyRepository.findById(taxonomyId)
                .orElseThrow(() -> new ResourceNotFoundException("Таксономия с ID " + taxonomyId + " не найдена"));

        // Проверка уникальности названия
        if (taxonomyCategoryRepository.existsByTaxonomyIdAndName(taxonomyId, request.getName().trim())) {
            throw new ValidationException("Категория с названием '" + request.getName() + "' уже существует в таксономии");
        }

        TaxonomyCategory parent = null;
        Integer level = 0;
        String path = null;

        if (request.getParentId() != null) {
            parent = taxonomyCategoryRepository.findById(request.getParentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Родительская категория с ID " + request.getParentId() + " не найдена"));

            // Проверка, что родитель принадлежит той же таксономии
            if (!parent.getTaxonomy().getId().equals(taxonomyId)) {
                throw new ValidationException("Родительская категория принадлежит другой таксономии");
            }

            // Проверка на цикл не нужна при создании новой категории,
            // так как мы создаем новую категорию и устанавливаем ей родителя.
            // Цикл может возникнуть только если мы пытаемся изменить родителя существующей категории.
            // При создании новой категории цикл невозможен, так как категория еще не существует.

            level = parent.getLevel() + 1;
            path = (parent.getPath() != null ? parent.getPath() + "/" : "") + request.getParentId();
        }

        TaxonomyCategory category = TaxonomyCategory.builder()
                .taxonomy(taxonomy)
                .parent(parent)
                .name(request.getName().trim())
                .description(request.getDescription() != null ? request.getDescription().trim() : null)
                .code(request.getCode() != null ? request.getCode().trim() : null)
                .level(level)
                .path(path)
                .build();

        category = taxonomyCategoryRepository.save(category);

        // Обновляем path после сохранения (чтобы включить ID категории)
        if (category.getPath() == null) {
            category.setPath(category.getId().toString());
        } else {
            category.setPath(category.getPath() + "/" + category.getId());
        }
        category = taxonomyCategoryRepository.save(category);

        // Добавляем в коллекцию таксономии
        taxonomy.getCategories().add(category);
        if (parent != null) {
            parent.getChildren().add(category);
        }

        log.info("Category created successfully: {} (id: {})", category.getName(), category.getId());
        return TaxonomyCategoryResponse.fromEntity(category);
    }

    private boolean isCircularReference(TaxonomyCategory category, UUID targetId) {
        if (category.getId().equals(targetId)) {
            return true;
        }
        if (category.getParent() == null) {
            return false;
        }
        return isCircularReference(category.getParent(), targetId);
    }

    @Transactional(readOnly = true)
    public List<TaxonomyCategoryResponse> getCategoriesByTaxonomyId(UUID taxonomyId, boolean includeChildren) {
        List<TaxonomyCategory> rootCategories = taxonomyCategoryRepository.findByTaxonomyIdAndParentIdIsNull(taxonomyId);
        return rootCategories.stream()
                .map(category -> TaxonomyCategoryResponse.fromEntity(category, includeChildren))
                .collect(Collectors.toList());
    }

    @Transactional
    public RecordTaxonomyAssignmentResponse assignRecordToCategory(UUID recordId, UUID categoryId, UUID userId) {
        log.debug("Assigning record {} to category {}", recordId, categoryId);

        Record record = recordRepository.findById(recordId)
                .orElseThrow(() -> new ResourceNotFoundException("Запись с ID " + recordId + " не найдена"));

        TaxonomyCategory category = taxonomyCategoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Категория с ID " + categoryId + " не найдена"));

        // Проверка, что категория принадлежит той же модели, что и запись
        if (!category.getTaxonomy().getModel().getId().equals(record.getModel().getId())) {
            throw new ValidationException("Категория принадлежит другой модели данных");
        }

        // Проверка на дубликат
        if (recordTaxonomyAssignmentRepository.existsByRecordIdAndCategoryId(recordId, categoryId)) {
            throw new ValidationException("Запись уже привязана к этой категории");
        }

        RecordTaxonomyAssignment assignment = RecordTaxonomyAssignment.builder()
                .record(record)
                .category(category)
                .createdBy(userId)
                .build();

        assignment = recordTaxonomyAssignmentRepository.save(assignment);
        log.info("Record {} assigned to category {} successfully", recordId, categoryId);
        return RecordTaxonomyAssignmentResponse.fromEntity(assignment);
    }

    @Transactional(readOnly = true)
    public RecordCategoriesResponse getRecordCategories(UUID recordId) {
        List<RecordTaxonomyAssignment> assignments = recordTaxonomyAssignmentRepository.findByRecordId(recordId);
        List<RecordTaxonomyAssignmentResponse> categories = assignments.stream()
                .map(RecordTaxonomyAssignmentResponse::fromEntity)
                .collect(Collectors.toList());

        return RecordCategoriesResponse.builder()
                .recordId(recordId)
                .categories(categories)
                .build();
    }

    @Transactional
    public void removeRecordFromCategory(UUID recordId, UUID categoryId) {
        log.debug("Removing record {} from category {}", recordId, categoryId);

        RecordTaxonomyAssignment assignment = recordTaxonomyAssignmentRepository
                .findByRecordIdAndCategoryId(recordId, categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Привязка записи к категории не найдена"));

        recordTaxonomyAssignmentRepository.delete(assignment);
        log.info("Record {} removed from category {} successfully", recordId, categoryId);
    }

    @Transactional(readOnly = true)
    public List<UUID> getRecordIdsByCategory(UUID categoryId, boolean includeChildren) {
        List<UUID> recordIds = new ArrayList<>();

        if (includeChildren) {
            // Получаем все категории, которые являются потомками данной
            TaxonomyCategory category = taxonomyCategoryRepository.findById(categoryId)
                    .orElseThrow(() -> new ResourceNotFoundException("Категория с ID " + categoryId + " не найдена"));

            String pathPrefix = category.getPath() != null ? category.getPath() + "/" + categoryId : categoryId.toString();
            List<TaxonomyCategory> descendantCategories = taxonomyCategoryRepository.findByPathStartingWith(pathPrefix + "/");
            descendantCategories.add(category);

            for (TaxonomyCategory cat : descendantCategories) {
                List<RecordTaxonomyAssignment> assignments = recordTaxonomyAssignmentRepository.findByCategoryId(cat.getId());
                recordIds.addAll(assignments.stream()
                        .map(a -> a.getRecord().getId())
                        .collect(Collectors.toList()));
            }
        } else {
            List<RecordTaxonomyAssignment> assignments = recordTaxonomyAssignmentRepository.findByCategoryId(categoryId);
            recordIds = assignments.stream()
                    .map(a -> a.getRecord().getId())
                    .collect(Collectors.toList());
        }

        return recordIds.stream().distinct().collect(Collectors.toList());
    }
}
