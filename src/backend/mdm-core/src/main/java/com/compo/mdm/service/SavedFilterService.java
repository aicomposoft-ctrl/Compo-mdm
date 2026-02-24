package com.compo.mdm.service;

import com.compo.mdm.dto.*;
import com.compo.mdm.entity.Model;
import com.compo.mdm.entity.SavedFilter;
import com.compo.mdm.entity.User;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.repository.ModelRepository;
import com.compo.mdm.repository.SavedFilterRepository;
import com.compo.mdm.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class SavedFilterService {

    private final SavedFilterRepository savedFilterRepository;
    private final ModelRepository modelRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public SavedFilterResponse createSavedFilter(UUID modelId, CreateSavedFilterRequest request, UUID userId) {
        log.debug("Creating saved filter for model: {}, user: {}", modelId, userId);

        // Проверка существования модели
        Model model = modelRepository.findById(modelId)
                .orElseThrow(() -> new ResourceNotFoundException("Модель с ID " + modelId + " не найдена"));

        // Проверка существования пользователя
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Пользователь с ID " + userId + " не найден"));

        // Проверка уникальности имени фильтра для пользователя и модели
        savedFilterRepository.findByModelIdAndUserId(modelId, userId).stream()
                .filter(f -> f.getName().equals(request.getName()))
                .findAny()
                .ifPresent(f -> {
                    throw new ValidationException("Фильтр с таким именем уже существует");
                });

        // Валидация параметров фильтра
        if (request.getFilters() != null) {
            request.getFilters().validate();
        }

        // Сохранение фильтров как JSON
        String filtersJson;
        try {
            filtersJson = objectMapper.writeValueAsString(request.getFilters());
        } catch (Exception e) {
            throw new ValidationException("Ошибка при сериализации параметров фильтра: " + e.getMessage());
        }

        // Создание и сохранение
        SavedFilter savedFilter = SavedFilter.builder()
                .model(model)
                .user(user)
                .name(request.getName())
                .description(request.getDescription())
                .filters(filtersJson)
                .isShared(request.getIsShared() != null ? request.getIsShared() : false)
                .build();

        savedFilter = savedFilterRepository.save(savedFilter);

        return SavedFilterResponse.fromEntity(savedFilter, objectMapper);
    }

    @Transactional(readOnly = true)
    public List<SavedFilterResponse> getSavedFilters(UUID modelId, UUID userId) {
        log.debug("Getting saved filters for model: {}, user: {}", modelId, userId);

        // Получаем пользовательские фильтры
        List<SavedFilter> userFilters = savedFilterRepository.findByModelIdAndUserId(modelId, userId);
        
        // Получаем общие фильтры
        List<SavedFilter> sharedFilters = savedFilterRepository.findByModelIdAndIsSharedTrue(modelId);

        // Объединяем и убираем дубликаты
        List<SavedFilter> allFilters = userFilters.stream()
                .collect(Collectors.toList());
        allFilters.addAll(sharedFilters.stream()
                .filter(sf -> !userFilters.contains(sf))
                .collect(Collectors.toList()));

        return allFilters.stream()
                .map(sf -> SavedFilterResponse.fromEntity(sf, objectMapper))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public SavedFilterResponse getSavedFilterById(UUID id, UUID userId) {
        log.debug("Getting saved filter: {}, user: {}", id, userId);

        SavedFilter savedFilter = savedFilterRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Сохраненный фильтр с ID " + id + " не найден"));

        return SavedFilterResponse.fromEntity(savedFilter, objectMapper);
    }

    @Transactional
    public SavedFilterResponse updateSavedFilter(UUID id, UpdateSavedFilterRequest request, UUID userId) {
        log.debug("Updating saved filter: {}, user: {}", id, userId);

        SavedFilter savedFilter = savedFilterRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Сохраненный фильтр с ID " + id + " не найден"));

        // Обновление полей
        if (request.getName() != null) {
            // Проверка уникальности нового имени
            savedFilterRepository.findByModelIdAndUserId(savedFilter.getModel().getId(), userId).stream()
                    .filter(f -> !f.getId().equals(id) && f.getName().equals(request.getName()))
                    .findAny()
                    .ifPresent(f -> {
                        throw new ValidationException("Фильтр с таким именем уже существует");
                    });
            savedFilter.setName(request.getName());
        }

        if (request.getDescription() != null) {
            savedFilter.setDescription(request.getDescription());
        }

        if (request.getFilters() != null) {
            request.getFilters().validate();
            try {
                savedFilter.setFilters(objectMapper.writeValueAsString(request.getFilters()));
            } catch (Exception e) {
                throw new ValidationException("Ошибка при сериализации параметров фильтра: " + e.getMessage());
            }
        }

        if (request.getIsShared() != null) {
            savedFilter.setIsShared(request.getIsShared());
        }

        savedFilter = savedFilterRepository.save(savedFilter);

        return SavedFilterResponse.fromEntity(savedFilter, objectMapper);
    }

    @Transactional
    public void deleteSavedFilter(UUID id, UUID userId) {
        log.debug("Deleting saved filter: {}, user: {}", id, userId);

        SavedFilter savedFilter = savedFilterRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Сохраненный фильтр с ID " + id + " не найден"));

        savedFilterRepository.delete(savedFilter);
    }
}
