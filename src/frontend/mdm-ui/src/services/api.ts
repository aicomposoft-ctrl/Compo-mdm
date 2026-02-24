import axios from 'axios';
import { Model, CreateModelRequest, UpdateModelRequest, Record, CreateRecordRequest, UpdateRecordRequest, SearchRecordsParams, PagedResponse, RecordVersionResponse, RecordVersionsResponse, Taxonomy, CreateTaxonomyRequest, TaxonomyCategory, CreateTaxonomyCategoryRequest, RecordTaxonomyAssignment, AssignRecordToCategoryRequest, RecordCategoriesResponse, RecordHierarchy, CreateRecordHierarchyRequest, RecordHierarchyTree, ImportResult, LoginRequest, LoginResponse, User, CreateUserRequest, UpdateUserRequest, SavedFilter, CreateSavedFilterRequest, UpdateSavedFilterRequest, AuditLog, AuditActionType, AuditEntityType, DuplicateGroup, DuplicateGroupStatus, DuplicateMatchingRule, CreateDuplicateMatchingRuleRequest, MergeDuplicatesRequest, DataSource, CreateDataSourceRequest, UpdateDataSourceRequest, DataSourceStatus, DataSourceType, RawDataRecord, CreateRawDataRecordRequest, RawDataRecordStatus, DataMapping, CreateDataMappingRequest, UpdateDataMappingRequest, MappingExecution, MappingExecutionStatus, DataSourceMonitoringResponse, IntegrationMonitoringSummaryResponse, DashboardStatsResponse, VisualModelStructure, SaveLayoutRequest, ValidateModelRequest, ValidationResult, AttributeTemplate, CreateAttributeTemplateRequest, RelationshipType, CreateRelationshipTypeRequest, Relationship, CreateRelationshipRequest, RelationshipGraph, ModelRelationshipRule, CreateModelRelationshipRuleRequest } from '../types';

// Используем относительный путь через Vite proxy
const API_BASE_URL = '/api/v1';

const api = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
});

// Добавляем interceptor для подстановки JWT токена
api.interceptors.request.use((config) => {
  const token = localStorage.getItem('auth_token');
  if (token) {
    config.headers = config.headers || {};
    (config.headers as any)['Authorization'] = `Bearer ${token}`;
  }
  return config;
});

export const authApi = {
  login: async (request: LoginRequest): Promise<LoginResponse> => {
    const response = await api.post<LoginResponse>('/auth/login', request);
    return response.data;
  },
};

export const modelsApi = {
  getAll: async (): Promise<Model[]> => {
    const response = await api.get<Model[]>('/models');
    return response.data;
  },

  getById: async (id: string): Promise<Model> => {
    const response = await api.get<Model>(`/models/${id}`);
    return response.data;
  },

  create: async (model: CreateModelRequest): Promise<Model> => {
    // Генерируем валидный UUID для заголовка
    const userId = crypto.randomUUID();
    const response = await api.post<Model>('/models', model, {
      headers: {
        'X-User-Id': userId, // TODO: получить из контекста аутентификации
      },
    });
    return response.data;
  },

  update: async (id: string, model: UpdateModelRequest): Promise<Model> => {
    const userId = crypto.randomUUID();
    const response = await api.put<Model>(`/models/${id}`, model, {
      headers: {
        'X-User-Id': userId,
      },
    });
    return response.data;
  },
};

export const recordsApi = {
  getByModelId: async (modelId: string, params?: SearchRecordsParams): Promise<Record[] | PagedResponse<Record>> => {
    const response = await api.get<Record[] | PagedResponse<Record>>(`/models/${modelId}/records`, {
      params: params,
    });
    return response.data;
  },

  search: async (modelId: string, params: SearchRecordsParams): Promise<PagedResponse<Record>> => {
    // Удаляем undefined значения из params
    const cleanParams: { [key: string]: any } = {};
    if (params.search) cleanParams.search = params.search;
    if (params.status) cleanParams.status = params.status;
    if (params.sort) cleanParams.sort = params.sort;
    if (params.order) cleanParams.order = params.order;
    if (params.page !== undefined) cleanParams.page = params.page;
    if (params.size !== undefined) cleanParams.size = params.size;
    
    // Добавляем фильтры в формате filter[attributeName][operator]=value
    if (params.filters) {
      for (const [attributeName, operators] of Object.entries(params.filters)) {
        for (const [operator, value] of Object.entries(operators)) {
          cleanParams[`filter[${attributeName}][${operator}]`] = value;
        }
      }
    }
    
    const response = await api.get<PagedResponse<Record>>(`/models/${modelId}/records`, {
      params: cleanParams,
    });
    return response.data;
  },

  getById: async (modelId: string, id: string): Promise<Record> => {
    const response = await api.get<Record>(`/models/${modelId}/records/${id}`);
    return response.data;
  },

  create: async (modelId: string, record: CreateRecordRequest): Promise<Record> => {
    const userId = crypto.randomUUID();
    const response = await api.post<Record>(`/models/${modelId}/records`, record, {
      headers: {
        'X-User-Id': userId,
      },
    });
    return response.data;
  },

  update: async (modelId: string, id: string, record: UpdateRecordRequest): Promise<Record> => {
    const userId = crypto.randomUUID();
    const response = await api.put<Record>(`/models/${modelId}/records/${id}`, record, {
      headers: {
        'X-User-Id': userId,
      },
    });
    return response.data;
  },

  patch: async (modelId: string, id: string, record: UpdateRecordRequest): Promise<Record> => {
    const userId = crypto.randomUUID();
    const response = await api.patch<Record>(`/models/${modelId}/records/${id}`, record, {
      headers: {
        'X-User-Id': userId,
      },
    });
    return response.data;
  },

  delete: async (modelId: string, id: string): Promise<void> => {
    const userId = crypto.randomUUID();
    await api.delete(`/models/${modelId}/records/${id}`, {
      headers: {
        'X-User-Id': userId,
      },
    });
  },

  getVersions: async (modelId: string, id: string): Promise<RecordVersionsResponse> => {
    const response = await api.get<RecordVersionsResponse>(`/models/${modelId}/records/${id}/versions`);
    return response.data;
  },

  getVersion: async (modelId: string, id: string, version: number): Promise<RecordVersionResponse> => {
    const response = await api.get<RecordVersionResponse>(`/models/${modelId}/records/${id}/versions/${version}`);
    return response.data;
  },

  restoreVersion: async (modelId: string, id: string, version: number): Promise<Record> => {
    const userId = crypto.randomUUID();
    const response = await api.post<Record>(`/models/${modelId}/records/${id}/versions/${version}/restore`, {}, {
      headers: {
        'X-User-Id': userId,
      },
    });
    return response.data;
  },

  exportRecords: async (modelId: string, format: 'csv' | 'json' = 'csv'): Promise<Blob> => {
    const response = await api.get(`/models/${modelId}/records/export`, {
      params: { format },
      responseType: 'blob',
    });
    return response.data;
  },

  importRecords: async (modelId: string, file: File, format: 'csv' | 'json' = 'csv'): Promise<ImportResult> => {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('format', format);

    const userId = crypto.randomUUID();
    const response = await api.post<ImportResult>(`/models/${modelId}/records/import`, formData, {
      headers: {
        'Content-Type': 'multipart/form-data',
        'X-User-Id': userId,
      },
    });
    return response.data;
  },
};

export const taxonomiesApi = {
  create: async (request: CreateTaxonomyRequest): Promise<Taxonomy> => {
    const userId = crypto.randomUUID();
    const response = await api.post<Taxonomy>('/taxonomies', request, {
      headers: {
        'X-User-Id': userId,
      },
    });
    return response.data;
  },

  getById: async (id: string): Promise<Taxonomy> => {
    const response = await api.get<Taxonomy>(`/taxonomies/${id}`);
    return response.data;
  },

  getByModelId: async (modelId: string): Promise<Taxonomy[]> => {
    const response = await api.get<Taxonomy[]>(`/taxonomies/model/${modelId}`);
    return response.data;
  },

  createCategory: async (taxonomyId: string, request: CreateTaxonomyCategoryRequest): Promise<TaxonomyCategory> => {
    const userId = crypto.randomUUID();
    const response = await api.post<TaxonomyCategory>(`/taxonomies/${taxonomyId}/categories`, request, {
      headers: {
        'X-User-Id': userId,
      },
    });
    return response.data;
  },

  getCategories: async (taxonomyId: string, includeChildren: boolean = true): Promise<TaxonomyCategory[]> => {
    const response = await api.get<TaxonomyCategory[]>(`/taxonomies/${taxonomyId}/categories`, {
      params: { includeChildren },
    });
    return response.data;
  },

  assignRecordToCategory: async (recordId: string, request: AssignRecordToCategoryRequest): Promise<RecordTaxonomyAssignment> => {
    const userId = crypto.randomUUID();
    const response = await api.post<RecordTaxonomyAssignment>(`/taxonomies/records/${recordId}/assign`, request, {
      headers: {
        'X-User-Id': userId,
      },
    });
    return response.data;
  },

  getRecordCategories: async (recordId: string): Promise<RecordCategoriesResponse> => {
    const response = await api.get<RecordCategoriesResponse>(`/taxonomies/records/${recordId}/categories`);
    return response.data;
  },

  removeRecordFromCategory: async (recordId: string, categoryId: string): Promise<void> => {
    await api.delete(`/taxonomies/records/${recordId}/categories/${categoryId}`);
  },
};

export const recordHierarchyApi = {
  setParent: async (modelId: string, recordId: string, request: CreateRecordHierarchyRequest, hierarchyType: string = 'default'): Promise<RecordHierarchy> => {
    const response = await api.post<RecordHierarchy>(`/models/${modelId}/records/${recordId}/hierarchy`, request, {
      params: { hierarchyType },
    });
    return response.data;
  },

  removeParent: async (modelId: string, recordId: string, hierarchyType: string = 'default'): Promise<void> => {
    await api.delete(`/models/${modelId}/records/${recordId}/hierarchy`, {
      params: { hierarchyType },
    });
  },

  getHierarchyTree: async (modelId: string, recordId: string, hierarchyType: string = 'default'): Promise<RecordHierarchyTree> => {
    const response = await api.get<RecordHierarchyTree>(`/models/${modelId}/records/${recordId}/hierarchy`, {
      params: { hierarchyType },
    });
    return response.data;
  },

  getChildren: async (modelId: string, recordId: string, hierarchyType: string = 'default'): Promise<RecordHierarchy[]> => {
    const response = await api.get<RecordHierarchy[]>(`/models/${modelId}/records/${recordId}/hierarchy/children`, {
      params: { hierarchyType },
    });
    return response.data;
  },

  getParents: async (modelId: string, recordId: string, hierarchyType: string = 'default'): Promise<RecordHierarchy[]> => {
    const response = await api.get<RecordHierarchy[]>(`/models/${modelId}/records/${recordId}/hierarchy/parents`, {
      params: { hierarchyType },
    });
    return response.data;
  },
};

export const usersApi = {
  getAll: async (): Promise<User[]> => {
    const response = await api.get<User[]>('/users');
    return response.data;
  },

  getById: async (id: string): Promise<User> => {
    const response = await api.get<User>(`/users/${id}`);
    return response.data;
  },

  create: async (request: CreateUserRequest): Promise<User> => {
    const response = await api.post<User>('/users', request);
    return response.data;
  },

  update: async (id: string, request: UpdateUserRequest): Promise<User> => {
    const response = await api.put<User>(`/users/${id}`, request);
    return response.data;
  },

  delete: async (id: string): Promise<void> => {
    await api.delete(`/users/${id}`);
  },
};

export const savedFiltersApi = {
  getAll: async (modelId: string): Promise<SavedFilter[]> => {
    const response = await api.get<SavedFilter[]>(`/models/${modelId}/saved-filters`);
    return response.data;
  },

  getById: async (modelId: string, id: string): Promise<SavedFilter> => {
    const response = await api.get<SavedFilter>(`/models/${modelId}/saved-filters/${id}`);
    return response.data;
  },

  create: async (modelId: string, request: CreateSavedFilterRequest): Promise<SavedFilter> => {
    const response = await api.post<SavedFilter>(`/models/${modelId}/saved-filters`, request);
    return response.data;
  },

  update: async (modelId: string, id: string, request: UpdateSavedFilterRequest): Promise<SavedFilter> => {
    const response = await api.put<SavedFilter>(`/models/${modelId}/saved-filters/${id}`, request);
    return response.data;
  },

  delete: async (modelId: string, id: string): Promise<void> => {
    await api.delete(`/models/${modelId}/saved-filters/${id}`);
  },
};

export const auditApi = {
  getAuditLogs: async (params?: {
    entityType?: AuditEntityType;
    entityId?: string;
    userId?: string;
    modelId?: string;
    actionType?: AuditActionType;
    startDate?: string;
    endDate?: string;
    page?: number;
    size?: number;
  }): Promise<PagedResponse<AuditLog>> => {
    const response = await api.get<PagedResponse<AuditLog>>('/audit', { params });
    return response.data;
  },

  getEntityHistory: async (entityType: AuditEntityType, entityId: string): Promise<AuditLog[]> => {
    const response = await api.get<AuditLog[]>(`/audit/entity/${entityType}/${entityId}`);
    return response.data;
  },

  getUserAuditLogs: async (userId: string, page: number = 0, size: number = 20): Promise<PagedResponse<AuditLog>> => {
    const response = await api.get<PagedResponse<AuditLog>>(`/audit/user/${userId}`, {
      params: { page, size },
    });
    return response.data;
  },

  getModelAuditLogs: async (modelId: string, page: number = 0, size: number = 20): Promise<PagedResponse<AuditLog>> => {
    const response = await api.get<PagedResponse<AuditLog>>(`/audit/model/${modelId}`, {
      params: { page, size },
    });
    return response.data;
  },
};

export const duplicatesApi = {
  detectDuplicates: async (modelId: string): Promise<{ groupsCreated: number }> => {
    const response = await api.post<{ groupsCreated: number }>(`/models/${modelId}/duplicates/detect`);
    return response.data;
  },

  getDuplicateGroups: async (
    modelId: string,
    status?: DuplicateGroupStatus,
    page: number = 0,
    size: number = 20
  ): Promise<PagedResponse<DuplicateGroup>> => {
    const params: any = { page, size };
    if (status) params.status = status;
    const response = await api.get<PagedResponse<DuplicateGroup>>(`/models/${modelId}/duplicates/groups`, { params });
    return response.data;
  },

  getDuplicateGroup: async (modelId: string, groupId: string): Promise<DuplicateGroup> => {
    const response = await api.get<DuplicateGroup>(`/models/${modelId}/duplicates/groups/${groupId}`);
    return response.data;
  },

  getMatchingRules: async (modelId: string): Promise<DuplicateMatchingRule[]> => {
    const response = await api.get<DuplicateMatchingRule[]>(`/models/${modelId}/duplicates/rules`);
    return response.data;
  },

  createMatchingRule: async (modelId: string, request: CreateDuplicateMatchingRuleRequest): Promise<DuplicateMatchingRule> => {
    const response = await api.post<DuplicateMatchingRule>(`/models/${modelId}/duplicates/rules`, request);
    return response.data;
  },

  setGoldenRecord: async (modelId: string, groupId: string, recordId: string): Promise<void> => {
    await api.put(`/models/${modelId}/duplicates/groups/${groupId}/golden`, null, {
      params: { recordId },
    });
  },

  mergeDuplicates: async (modelId: string, groupId: string, request: MergeDuplicatesRequest): Promise<Record> => {
    const response = await api.post<Record>(`/models/${modelId}/duplicates/groups/${groupId}/merge`, request);
    return response.data;
  },
};

// Data Sources API
export const dataSourcesApi = {
  getAll: async (page: number = 0, size: number = 20, search?: string): Promise<PagedResponse<DataSource>> => {
    const params: any = { page, size };
    if (search) params.search = search;
    const response = await api.get<PagedResponse<DataSource>>('/data-sources', { params });
    return response.data;
  },

  getById: async (id: string): Promise<DataSource> => {
    const response = await api.get<DataSource>(`/data-sources/${id}`);
    return response.data;
  },

  getByStatus: async (status: DataSourceStatus): Promise<DataSource[]> => {
    const response = await api.get<DataSource[]>(`/data-sources/status/${status}`);
    return response.data;
  },

  getByType: async (sourceType: DataSourceType): Promise<DataSource[]> => {
    const response = await api.get<DataSource[]>(`/data-sources/type/${sourceType}`);
    return response.data;
  },

  create: async (request: CreateDataSourceRequest): Promise<DataSource> => {
    const response = await api.post<DataSource>('/data-sources', request);
    return response.data;
  },

  update: async (id: string, request: UpdateDataSourceRequest): Promise<DataSource> => {
    const response = await api.put<DataSource>(`/data-sources/${id}`, request);
    return response.data;
  },

  updateStatus: async (id: string, status: DataSourceStatus): Promise<DataSource> => {
    const response = await api.patch<DataSource>(`/data-sources/${id}/status`, null, {
      params: { status },
    });
    return response.data;
  },

  delete: async (id: string): Promise<void> => {
    await api.delete(`/data-sources/${id}`);
  },

  getMonitoring: async (id: string): Promise<DataSourceMonitoringResponse> => {
    const response = await api.get<DataSourceMonitoringResponse>(`/data-sources/${id}/monitoring`);
    return response.data;
  },

  getMonitoringSummary: async (): Promise<IntegrationMonitoringSummaryResponse> => {
    const response = await api.get<IntegrationMonitoringSummaryResponse>('/data-sources/monitoring/summary');
    return response.data;
  },
};

// Dashboard API
export const dashboardApi = {
  getStats: async (): Promise<DashboardStatsResponse> => {
    const response = await api.get<DashboardStatsResponse>('/dashboard/stats');
    return response.data;
  },
};

/** Загрузка демо-данных RFI (модели, записи, таксономии). Доступно при профиле local. */
export const demoApi = {
  loadRfiMockData: async (): Promise<{ message: string }> => {
    const response = await api.post<{ message: string }>('/demo/load-rfi');
    return response.data;
  },
  /** Проверка наличия пользователя admin (для отладки логина). */
  checkAdmin: async (): Promise<{ adminExists: boolean; message: string }> => {
    const response = await api.get<{ adminExists: boolean; message: string }>('/demo/check-admin');
    return response.data;
  },
};

// Raw Data Records API
export const rawDataApi = {
  getAll: async (
    page: number = 0,
    size: number = 20,
    dataSourceId?: string,
    status?: RawDataRecordStatus,
    search?: string
  ): Promise<PagedResponse<RawDataRecord>> => {
    const params: any = { page, size };
    if (dataSourceId) params.dataSourceId = dataSourceId;
    if (status) params.status = status;
    if (search) params.search = search;
    const response = await api.get<PagedResponse<RawDataRecord>>('/raw-data', { params });
    return response.data;
  },

  getById: async (id: string): Promise<RawDataRecord> => {
    const response = await api.get<RawDataRecord>(`/raw-data/${id}`);
    return response.data;
  },

  getByDataSource: async (dataSourceId: string): Promise<RawDataRecord[]> => {
    const response = await api.get<RawDataRecord[]>(`/raw-data/data-source/${dataSourceId}`);
    return response.data;
  },

  create: async (request: CreateRawDataRecordRequest): Promise<RawDataRecord> => {
    const response = await api.post<RawDataRecord>('/raw-data', request);
    return response.data;
  },

  updateStatus: async (
    id: string,
    status: RawDataRecordStatus,
    errorMessage?: string,
    processedRecordId?: string
  ): Promise<RawDataRecord> => {
    const params: any = { status };
    if (errorMessage) params.errorMessage = errorMessage;
    if (processedRecordId) params.processedRecordId = processedRecordId;
    const response = await api.patch<RawDataRecord>(`/raw-data/${id}/status`, null, { params });
    return response.data;
  },

  delete: async (id: string): Promise<void> => {
    await api.delete(`/raw-data/${id}`);
  },

  getPendingCount: async (dataSourceId?: string): Promise<number> => {
    const params: any = {};
    if (dataSourceId) params.dataSourceId = dataSourceId;
    const response = await api.get<number>('/raw-data/pending/count', { params });
    return response.data;
  },
};

// Data Mappings API
export const dataMappingsApi = {
  getAll: async (page: number = 0, size: number = 20, search?: string): Promise<PagedResponse<DataMapping>> => {
    const params: any = { page, size };
    if (search) params.search = search;
    const response = await api.get<PagedResponse<DataMapping>>('/data-mappings', { params });
    return response.data;
  },

  getById: async (id: string): Promise<DataMapping> => {
    const response = await api.get<DataMapping>(`/data-mappings/${id}`);
    return response.data;
  },

  getByDataSource: async (dataSourceId: string): Promise<DataMapping[]> => {
    const response = await api.get<DataMapping[]>(`/data-mappings/data-source/${dataSourceId}`);
    return response.data;
  },

  getByModel: async (modelId: string): Promise<DataMapping[]> => {
    const response = await api.get<DataMapping[]>(`/data-mappings/model/${modelId}`);
    return response.data;
  },

  getActive: async (): Promise<DataMapping[]> => {
    const response = await api.get<DataMapping[]>('/data-mappings/active');
    return response.data;
  },

  create: async (request: CreateDataMappingRequest): Promise<DataMapping> => {
    const response = await api.post<DataMapping>('/data-mappings', request);
    return response.data;
  },

  update: async (id: string, request: UpdateDataMappingRequest): Promise<DataMapping> => {
    const response = await api.put<DataMapping>(`/data-mappings/${id}`, request);
    return response.data;
  },

  delete: async (id: string): Promise<void> => {
    await api.delete(`/data-mappings/${id}`);
  },
};

// Mapping Executions API
export const mappingExecutionsApi = {
  getAll: async (
    page: number = 0,
    size: number = 20,
    mappingId?: string,
    status?: MappingExecutionStatus
  ): Promise<PagedResponse<MappingExecution>> => {
    const params: any = { page, size };
    if (mappingId) params.mappingId = mappingId;
    if (status) params.status = status;
    const response = await api.get<PagedResponse<MappingExecution>>('/mapping-executions', { params });
    return response.data;
  },

  getById: async (id: string): Promise<MappingExecution> => {
    const response = await api.get<MappingExecution>(`/mapping-executions/${id}`);
    return response.data;
  },

  getByStatus: async (mappingId: string, status: MappingExecutionStatus): Promise<MappingExecution[]> => {
    const response = await api.get<MappingExecution[]>(`/mapping-executions/mapping/${mappingId}/status/${status}`);
    return response.data;
  },

  getByRawDataRecord: async (rawDataRecordId: string): Promise<MappingExecution[]> => {
    const response = await api.get<MappingExecution[]>(`/mapping-executions/raw-data/${rawDataRecordId}`);
    return response.data;
  },

  getCountByStatus: async (mappingId: string, status: MappingExecutionStatus): Promise<number> => {
    const response = await api.get<number>(`/mapping-executions/mapping/${mappingId}/count`, {
      params: { status },
    });
    return response.data;
  },
};

export const visualEditorApi = {
  getVisualStructure: async (
    modelId: string,
    includeRelationships: boolean = false,
  ): Promise<VisualModelStructure> => {
    try {
      // Используем backend endpoint для получения визуальной структуры
      const response = await api.get<any>(
        `/models/${modelId}/visual-structure`,
        {
          params: { includeRelationships },
        }
      );
      
      console.log('Raw API response:', response.data);
      
      // Преобразуем UUID в строки для frontend
      const data = response.data;
      
      if (!data || !data.model) {
        throw new Error('Invalid response structure: missing model data');
      }
      
      const result: VisualModelStructure = {
        model: {
          ...data.model,
          id: String(data.model.id),
          attributes: (data.model.attributes || []).map((attr: any) => ({
            ...attr,
            id: String(attr.id),
            parentModelId: String(attr.parentModelId || data.model.id),
            position: attr.position || { x: 960, y: 540 },
          })),
          position: data.model.position || { x: 960, y: 540 },
        },
        relatedModels: (data.relatedModels || []).map((model: any) => ({
          ...model,
          id: String(model.id),
          attributes: (model.attributes || []).map((attr: any) => ({
            ...attr,
            id: String(attr.id),
            parentModelId: String(attr.parentModelId || model.id),
            position: attr.position || { x: 960, y: 540 },
          })),
          position: model.position || { x: 960, y: 540 },
        })),
        relationships: (data.relationships || []).map((rel: any) => ({
          ...rel,
          id: String(rel.id),
          sourceModelId: String(rel.sourceModelId),
          targetModelId: String(rel.targetModelId),
        })),
        layout: data.layout || {
          modelPosition: { x: 960, y: 540 },
          attributePositions: {},
        },
      };
      
      console.log('Processed visual structure:', result);
      return result;
    } catch (error: any) {
      console.error('Error in getVisualStructure:', error);
      throw error;
    }
  },

  saveLayout: async (modelId: string, layout: SaveLayoutRequest): Promise<void> => {
    // Пока layout храним только на клиенте — backend-эндпоинт будет подключён позже.
    console.debug('saveLayout (client-only stub)', { modelId, layout });
  },

  validateModel: async (
    request: ValidateModelRequest,
  ): Promise<ValidationResult> => {
    // Клиентская валидация: минимальный набор правил,
    // чтобы редактор мог подсветить ошибки без обращения к серверу.
    const errors: ValidationResult['errors'] = [];

    if (!request.name || request.name.trim().length < 2) {
      errors.push({
        field: 'name',
        message: 'Название модели должно содержать минимум 2 символа',
      });
    }

    if (!request.attributes || request.attributes.length === 0) {
      errors.push({
        field: 'attributes',
        message: 'Модель должна содержать хотя бы один атрибут',
      });
    }

    const seenNames = new Set<string>();
    request.attributes?.forEach((attr, index) => {
      const prefix = `attributes[${index}].name`;
      if (!attr.name || attr.name.trim().length === 0) {
        errors.push({
          field: prefix,
          message: 'Название атрибута обязательно',
        });
      } else if (seenNames.has(attr.name)) {
        errors.push({
          field: prefix,
          message: 'Название атрибута должно быть уникальным',
        });
      } else {
        seenNames.add(attr.name);
      }
    });

    return {
      valid: errors.length === 0,
      errors,
    };
  },
};

export const attributeTemplateApi = {
  getAll: async (search?: string): Promise<AttributeTemplate[]> => {
    const response = await api.get<AttributeTemplate[]>('/attribute-templates', {
      params: search ? { search } : {},
    });
    return response.data;
  },

  getById: async (id: string): Promise<AttributeTemplate> => {
    const response = await api.get<AttributeTemplate>(`/attribute-templates/${id}`);
    return response.data;
  },

  create: async (template: CreateAttributeTemplateRequest): Promise<AttributeTemplate> => {
    const response = await api.post<AttributeTemplate>('/attribute-templates', template);
    return response.data;
  },

  incrementUsage: async (id: string): Promise<void> => {
    await api.post(`/attribute-templates/${id}/increment-usage`);
  },

  delete: async (id: string): Promise<void> => {
    await api.delete(`/attribute-templates/${id}`);
  },
};

export const relationshipsApi = {
  // Типы связей
  getRelationshipTypes: async (activeOnly?: boolean): Promise<RelationshipType[]> => {
    const response = await api.get<RelationshipType[]>('/relationships/types', {
      params: activeOnly !== undefined ? { activeOnly } : {},
    });
    return response.data;
  },

  getRelationshipTypeById: async (id: string): Promise<RelationshipType> => {
    const response = await api.get<RelationshipType>(`/relationships/types/${id}`);
    return response.data;
  },

  createRelationshipType: async (request: CreateRelationshipTypeRequest): Promise<RelationshipType> => {
    const response = await api.post<RelationshipType>('/relationships/types', request);
    return response.data;
  },

  // Связи между записями
  createRelationship: async (request: CreateRelationshipRequest): Promise<Relationship> => {
    const response = await api.post<Relationship>('/relationships', request);
    return response.data;
  },

  getRelationshipById: async (id: string): Promise<Relationship> => {
    const response = await api.get<Relationship>(`/relationships/${id}`);
    return response.data;
  },

  deleteRelationship: async (id: string): Promise<void> => {
    await api.delete(`/relationships/${id}`);
  },

  getRelationshipsByRecord: async (recordId: string): Promise<Relationship[]> => {
    const response = await api.get<Relationship[]>(`/relationships/records/${recordId}`);
    return response.data;
  },

  getRelationshipGraph: async (recordId: string, maxDepth?: number): Promise<RelationshipGraph> => {
    const response = await api.get<RelationshipGraph>(`/relationships/graph/${recordId}`, {
      params: maxDepth !== undefined ? { maxDepth } : {},
    });
    return response.data;
  },

  // Правила моделей
  getModelRelationshipRules: async (modelId: string): Promise<ModelRelationshipRule[]> => {
    const response = await api.get<ModelRelationshipRule[]>(`/relationships/rules/models/${modelId}`);
    return response.data;
  },

  createModelRelationshipRule: async (request: CreateModelRelationshipRuleRequest): Promise<ModelRelationshipRule> => {
    const response = await api.post<ModelRelationshipRule>('/relationships/rules', request);
    return response.data;
  },

  deleteModelRelationshipRule: async (id: string): Promise<void> => {
    await api.delete(`/relationships/rules/${id}`);
  },
};

export default api;
