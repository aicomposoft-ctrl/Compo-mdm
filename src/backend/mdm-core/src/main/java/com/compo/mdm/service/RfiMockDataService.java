package com.compo.mdm.service;

import com.compo.mdm.dto.*;
import com.compo.mdm.entity.*;
import com.compo.mdm.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * Сервис загрузки мок-данных для примеров RFI.
 * Доступен только при профиле "local".
 */
@Service
@Profile("local")
@RequiredArgsConstructor
@Slf4j
public class RfiMockDataService {

    private final UserRepository userRepository;
    private final ModelRepository modelRepository;
    private final ModelService modelService;
    private final RecordService recordService;
    private final TaxonomyService taxonomyService;
    private final ModelRelationshipRuleRepository modelRelationshipRuleRepository;
    private final RelationshipTypeRepository relationshipTypeRepository;
    private final RelationshipRepository relationshipRepository;
    private final RecordRepository recordRepository;
    private final DataSourceService dataSourceService;
    private final DataMappingService dataMappingService;
    private final RawDataRecordService rawDataRecordService;
    private final MappingExecutionRepository mappingExecutionRepository;
    private final DataMappingRepository dataMappingRepository;
    private final RawDataRecordRepository rawDataRecordRepository;

    private static final UUID PEER_TO_PEER_TYPE_ID = UUID.fromString("00000000-0000-0000-0000-000000000003");

    /**
     * Загружает демо-данные RFI, если их ещё нет. Использует пользователя admin.
     * @return сообщение о результате (успех / уже загружено / ошибка)
     */
    @Transactional
    public String loadRfiMockDataIfAbsent() {
        if (modelRepository.findByName("Продукт").isPresent()) {
            return "Демо-данные RFI уже загружены (модель «Продукт» уже существует).";
        }
        var adminOpt = userRepository.findByUsername("admin");
        if (adminOpt.isEmpty()) {
            log.warn("RfiMockDataService: admin user not found");
            return "Пользователь admin не найден. Создайте его и повторите попытку.";
        }
        UUID adminId = adminOpt.get().getId();
        try {
            loadAll(adminId);
            return "Демо-данные RFI успешно загружены: модели Продукт, Поставщик, Сотрудник, Валюты, Страны, Клиент; записи; таксономия «Типы отделов»; связь Продукт ↔ Поставщик (N:M); источник данных «Импорт из ERP (демо)», raw-записи, маппинг «ERP → Продукт», пример выполнения для мониторинга.";
        } catch (Exception e) {
            log.error("RfiMockDataService: failed to load RFI mock data", e);
            return "Ошибка загрузки: " + (e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName());
        }
    }

    private void loadAll(UUID adminId) {
        // 1. Валюты
        CreateModelRequest valutyModel = CreateModelRequest.builder()
                .name("Валюты")
                .description("Справочник валют для использования в ERP и отчётах")
                .attributes(Arrays.asList(
                        attr("Код валюты", Attribute.AttributeType.STRING, true, true),
                        attr("Название", Attribute.AttributeType.STRING, true, false),
                        attr("Код ISO", Attribute.AttributeType.STRING, false, true)
                ))
                .build();
        var valutyResp = modelService.createModel(valutyModel, adminId);
        UUID valutyModelId = valutyResp.getId();

        // 2. Страны
        CreateModelRequest stranyModel = CreateModelRequest.builder()
                .name("Страны")
                .description("Справочник стран: Код страны, Название страны, Код ISO")
                .attributes(Arrays.asList(
                        attr("Код страны", Attribute.AttributeType.STRING, true, true),
                        attr("Название страны", Attribute.AttributeType.STRING, true, false),
                        attr("Код ISO", Attribute.AttributeType.STRING, false, true)
                ))
                .build();
        var stranyResp = modelService.createModel(stranyModel, adminId);
        UUID stranyModelId = stranyResp.getId();

        // 3. Поставщик
        CreateModelRequest postavshikModel = CreateModelRequest.builder()
                .name("Поставщик")
                .description("Поставщик для связи с продуктами (N:M)")
                .attributes(Arrays.asList(
                        attr("Наименование", Attribute.AttributeType.STRING, true, false),
                        attr("ИНН", Attribute.AttributeType.STRING, false, true),
                        attr("Контакт", Attribute.AttributeType.STRING, false, false)
                ))
                .build();
        var postavshikResp = modelService.createModel(postavshikModel, adminId);
        UUID postavshikModelId = postavshikResp.getId();

        // 4. Продукт
        CreateModelRequest produktModel = CreateModelRequest.builder()
                .name("Продукт")
                .description("Продукт с атрибутами Наименование, Категория, Цена, Валюта; связь с Поставщиком N:M")
                .attributes(Arrays.asList(
                        attr("Наименование", Attribute.AttributeType.STRING, true, false),
                        attr("Категория", Attribute.AttributeType.STRING, false, false),
                        attr("Цена", Attribute.AttributeType.FLOAT, false, false, "руб."),
                        attr("Валюта", Attribute.AttributeType.STRING, false, false),
                        attr("Вес продукта", Attribute.AttributeType.FLOAT, false, false, "кг")
                ))
                .build();
        var produktResp = modelService.createModel(produktModel, adminId);
        UUID produktModelId = produktResp.getId();

        // 5. Клиент
        CreateModelRequest clientModel = CreateModelRequest.builder()
                .name("Клиент")
                .description("Клиент; при обновлении добавляется атрибут Дата регистрации")
                .attributes(Arrays.asList(
                        attr("Имя", Attribute.AttributeType.STRING, true, false),
                        attr("Дата регистрации", Attribute.AttributeType.DATE, false, false)
                ))
                .build();
        var clientResp = modelService.createModel(clientModel, adminId);
        UUID clientModelId = clientResp.getId();

        // 6. Сотрудник
        CreateModelRequest sotrudnikModel = CreateModelRequest.builder()
                .name("Сотрудник")
                .description("Сотрудник: обязательные Имя/Фамилия/Дата рождения, уникальный ИНН, валидация зарплаты")
                .attributes(Arrays.asList(
                        attr("Имя", Attribute.AttributeType.STRING, true, false),
                        attr("Фамилия", Attribute.AttributeType.STRING, true, false),
                        attr("Дата рождения", Attribute.AttributeType.DATE, true, false),
                        attr("ИНН", Attribute.AttributeType.STRING, false, true),
                        attr("Зарплата", Attribute.AttributeType.INTEGER, false, false, "руб."),
                        attr("E-mail", Attribute.AttributeType.STRING, false, false),
                        attr("Номер телефона", Attribute.AttributeType.STRING, false, false),
                        attr("Адрес", Attribute.AttributeType.STRING, false, false)
                ))
                .build();
        sotrudnikModel.getAttributes().stream()
                .filter(a -> "Зарплата".equals(a.getName()))
                .findFirst()
                .ifPresent(a -> a.setValidationRules("{\"min\":30000,\"max\":200000}"));
        var sotrudnikResp = modelService.createModel(sotrudnikModel, adminId);
        UUID sotrudnikModelId = sotrudnikResp.getId();

        // 7. Правило связи Продукт ↔ Поставщик (N:M)
        Model productModel = modelRepository.findById(produktModelId).orElseThrow();
        Model supplierModel = modelRepository.findById(postavshikModelId).orElseThrow();
        var peerToPeer = relationshipTypeRepository.findById(PEER_TO_PEER_TYPE_ID).orElse(null);
        if (peerToPeer != null && modelRelationshipRuleRepository.findBySourceAndTargetAndType(produktModelId, postavshikModelId, PEER_TO_PEER_TYPE_ID).isEmpty()) {
            modelRelationshipRuleRepository.save(ModelRelationshipRule.builder()
                    .sourceModel(productModel)
                    .targetModel(supplierModel)
                    .relationshipType(peerToPeer)
                    .allowed(true)
                    .build());
        }

        // Записи
        recordService.createRecord(valutyModelId, CreateRecordRequest.builder().data(Map.of("Код валюты", "RUB", "Название", "Российский рубль", "Код ISO", "RUB")).build(), adminId);
        recordService.createRecord(valutyModelId, CreateRecordRequest.builder().data(Map.of("Код валюты", "USD", "Название", "Доллар США", "Код ISO", "USD")).build(), adminId);
        recordService.createRecord(valutyModelId, CreateRecordRequest.builder().data(Map.of("Код валюты", "EUR", "Название", "Евро", "Код ISO", "EUR")).build(), adminId);
        recordService.createRecord(stranyModelId, CreateRecordRequest.builder().data(Map.of("Код страны", "RU", "Название страны", "Россия", "Код ISO", "RU")).build(), adminId);
        recordService.createRecord(stranyModelId, CreateRecordRequest.builder().data(Map.of("Код страны", "KZ", "Название страны", "Казахстан", "Код ISO", "KZ")).build(), adminId);
        var postavka1 = recordService.createRecord(postavshikModelId, CreateRecordRequest.builder().data(Map.of("Наименование", "ООО Поставки Плюс", "ИНН", "7707123456", "Контакт", "+7 (495) 123-45-67")).build(), adminId);
        var postavka2 = recordService.createRecord(postavshikModelId, CreateRecordRequest.builder().data(Map.of("Наименование", "ИП Иванов", "ИНН", "772812345678", "Контакт", "ivanov@mail.ru")).build(), adminId);
        var notebook = recordService.createRecord(produktModelId, CreateRecordRequest.builder().data(Map.of("Наименование", "Ноутбук X1", "Категория", "Электроника", "Цена", 89990.0, "Валюта", "RUB", "Вес продукта", 1.5)).build(), adminId);
        var stol = recordService.createRecord(produktModelId, CreateRecordRequest.builder().data(Map.of("Наименование", "Стол офисный", "Категория", "Мебель", "Цена", 15000.0, "Валюта", "RUB", "Вес продукта", 25.0)).build(), adminId);
        recordService.createRecord(clientModelId, CreateRecordRequest.builder().data(Map.of("Имя", "Алексей", "Дата регистрации", "2024-01-15")).build(), adminId);
        recordService.createRecord(sotrudnikModelId, CreateRecordRequest.builder().data(Map.of(
                "Имя", "Иван", "Фамилия", "Петров", "Дата рождения", "1990-05-20", "ИНН", "770712345678",
                "Зарплата", 120000, "E-mail", "ivan.petrov@company.ru", "Номер телефона", "+7 495 111-22-33", "Адрес", "г. Москва, ул. Примерная, д. 1")).build(), adminId);
        recordService.createRecord(sotrudnikModelId, CreateRecordRequest.builder().data(Map.of(
                "Имя", "Мария", "Фамилия", "Сидорова", "Дата рождения", "1985-10-12", "ИНН", "772876543210",
                "Зарплата", 95000, "E-mail", "maria.s@company.ru", "Номер телефона", "+7 495 222-33-44")).build(), adminId);

        // Связи записей: Ноутбук X1 ↔ ООО Поставки Плюс, Стол офисный ↔ ИП Иванов
        if (peerToPeer != null) {
            com.compo.mdm.entity.Record notebookRec = recordRepository.findById(notebook.getId()).orElse(null);
            com.compo.mdm.entity.Record stolRec = recordRepository.findById(stol.getId()).orElse(null);
            com.compo.mdm.entity.Record postRec1 = recordRepository.findById(postavka1.getId()).orElse(null);
            com.compo.mdm.entity.Record postRec2 = recordRepository.findById(postavka2.getId()).orElse(null);

            if (notebookRec != null && postRec1 != null) {
                relationshipRepository.save(Relationship.builder()
                        .sourceRecord(notebookRec).targetRecord(postRec1)
                        .relationshipType(peerToPeer)
                        .direction(Relationship.Direction.BIDIRECTIONAL)
                        .createdBy(adminId).build());
            }
            if (stolRec != null && postRec2 != null) {
                relationshipRepository.save(Relationship.builder()
                        .sourceRecord(stolRec).targetRecord(postRec2)
                        .relationshipType(peerToPeer)
                        .direction(Relationship.Direction.BIDIRECTIONAL)
                        .createdBy(adminId).build());
            }
            log.info("RfiMockDataService: created relationships Notebook->Supplier1, Desk->Supplier2");
        }

        // Таксономия "Типы отделов"
        var taxResp = taxonomyService.createTaxonomy(CreateTaxonomyRequest.builder()
                .name("Типы отделов")
                .description("Таксономия для классификации отделов: Технический, Маркетинговый, Административный")
                .modelId(sotrudnikModelId)
                .build(), adminId);
        UUID taxonomyId = taxResp.getId();
        var catTechResp = taxonomyService.createCategory(taxonomyId, CreateTaxonomyCategoryRequest.builder().name("Технический").description("Технические подразделения").code("TECH").build(), adminId);
        taxonomyService.createCategory(taxonomyId, CreateTaxonomyCategoryRequest.builder().name("Маркетинговый").code("MKT").build(), adminId);
        taxonomyService.createCategory(taxonomyId, CreateTaxonomyCategoryRequest.builder().name("Административный").code("ADM").build(), adminId);
        taxonomyService.createCategory(taxonomyId, CreateTaxonomyCategoryRequest.builder().name("Разработка").parentId(catTechResp.getId()).code("DEV").build(), adminId);
        taxonomyService.createCategory(taxonomyId, CreateTaxonomyCategoryRequest.builder().name("Поддержка").parentId(catTechResp.getId()).code("SUP").build(), adminId);
        taxonomyService.createCategory(taxonomyId, CreateTaxonomyCategoryRequest.builder().name("ИТ-инфраструктура").parentId(catTechResp.getId()).code("INFRA").build(), adminId);

        // Источники данных, raw records, маппинг и мониторинг (демо)
        var dsReq = new CreateDataSourceRequest();
        dsReq.setName("Импорт из ERP (демо)");
        dsReq.setDescription("Демо-источник для маппинга в модель Продукт и мониторинга");
        dsReq.setSourceType(DataSource.SourceType.API);
        dsReq.setConnectionConfig(Map.of("baseUrl", "https://erp.demo.local/api", "authType", "Bearer"));
        var dsResp = dataSourceService.createDataSource(dsReq, adminId);
        var updReq = new UpdateDataSourceRequest();
        updReq.setStatus(DataSource.Status.ACTIVE);
        dataSourceService.updateDataSource(dsResp.getId(), updReq, adminId);

        var rawReq1 = new CreateRawDataRecordRequest();
        rawReq1.setDataSourceId(dsResp.getId());
        rawReq1.setRawData(Map.of("Наименование", "Монитор 24\"", "Категория", "Электроника", "Цена", 15000.0, "Валюта", "RUB", "Вес продукта", 3.2));
        rawReq1.setMetadata(Map.of("source", "ERP", "batch", "demo-001"));
        var raw1 = rawDataRecordService.createRawDataRecord(rawReq1, adminId);
        var rawReq2 = new CreateRawDataRecordRequest();
        rawReq2.setDataSourceId(dsResp.getId());
        rawReq2.setRawData(Map.of("Наименование", "Клавиатура беспроводная", "Категория", "Электроника", "Цена", 3500.0, "Валюта", "RUB", "Вес продукта", 0.5));
        rawDataRecordService.createRawDataRecord(rawReq2, adminId);
        var rawReq3 = new CreateRawDataRecordRequest();
        rawReq3.setDataSourceId(dsResp.getId());
        rawReq3.setRawData(Map.of("Наименование", "Мышь офисная", "Категория", "Электроника", "Цена", 890.0, "Валюта", "RUB"));
        rawDataRecordService.createRawDataRecord(rawReq3, adminId);

        var mappingRules = List.<Map<String, Object>>of(
                Map.of("sourceField", "Наименование", "targetAttribute", "Наименование"),
                Map.of("sourceField", "Категория", "targetAttribute", "Категория"),
                Map.of("sourceField", "Цена", "targetAttribute", "Цена"),
                Map.of("sourceField", "Валюта", "targetAttribute", "Валюта"),
                Map.of("sourceField", "Вес продукта", "targetAttribute", "Вес продукта")
        );
        var mappingReq = new CreateDataMappingRequest();
        mappingReq.setDataSourceId(dsResp.getId());
        mappingReq.setModelId(produktModelId);
        mappingReq.setName("ERP → Продукт");
        mappingReq.setDescription("Демо-маппинг из ERP в модель Продукт");
        mappingReq.setIsActive(true);
        mappingReq.setMappingRules(mappingRules);
        var mappingResp = dataMappingService.createDataMapping(mappingReq, adminId);

        DataMapping mappingEntity = dataMappingRepository.findById(mappingResp.getId()).orElseThrow();
        RawDataRecord rawEntity1 = rawDataRecordRepository.findById(raw1.getId()).orElseThrow();
        var execution = MappingExecution.builder()
                .mapping(mappingEntity)
                .rawDataRecord(rawEntity1)
                .status(MappingExecution.Status.SUCCESS)
                .sourceData(rawEntity1.getRawData())
                .mappedData(rawEntity1.getRawData())
                .startedAt(java.time.LocalDateTime.now().minusMinutes(5))
                .completedAt(java.time.LocalDateTime.now().minusMinutes(4))
                .build();
        mappingExecutionRepository.save(execution);
        log.info("RfiMockDataService: created data source, raw records, mapping and sample execution for monitoring");
    }

    private static CreateAttributeRequest attr(String name, Attribute.AttributeType type, boolean required, boolean unique) {
        return CreateAttributeRequest.builder().name(name).type(type).required(required).uniqueConstraint(unique).build();
    }

    private static CreateAttributeRequest attr(String name, Attribute.AttributeType type, boolean required, boolean unique, String unit) {
        CreateAttributeRequest a = attr(name, type, required, unique);
        a.setUnit(unit);
        return a;
    }
}
