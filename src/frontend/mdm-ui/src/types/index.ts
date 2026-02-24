export interface Model {
  id: string;
  name: string;
  description?: string;
  version: number;
  tenantId?: string;
  attributes: Attribute[];
  createdAt: string;
  createdBy?: string;
}

export interface Attribute {
  id: string;
  name: string;
  type: AttributeType;
  required: boolean;
  uniqueConstraint: boolean;
  unit?: string;
  referenceModelId?: string;
  enumValues?: string;
  compositeSchema?: string;
  defaultValue?: string;
  validationRules?: string;
  description?: string;
}

export enum AttributeType {
  STRING = 'STRING',
  INTEGER = 'INTEGER',
  FLOAT = 'FLOAT',
  DATE = 'DATE',
  TIME = 'TIME',
  DATETIME = 'DATETIME',
  BOOLEAN = 'BOOLEAN',
  COMPOSITE = 'COMPOSITE',
  REFERENCE = 'REFERENCE',
  REFERENCE_ARRAY = 'REFERENCE_ARRAY',
  ENUM = 'ENUM'
}

export interface CreateModelRequest {
  name: string;
  description?: string;
  attributes: CreateAttributeRequest[];
}

export interface UpdateModelRequest {
  name?: string;
  description?: string;
  attributes?: UpdateAttributeRequest[];
}

export interface UpdateAttributeRequest {
  id?: string; // Для обновления существующего атрибута
  name?: string;
  type?: AttributeType;
  required?: boolean;
  uniqueConstraint?: boolean;
  unit?: string;
  referenceModelId?: string;
  enumValues?: string;
  compositeSchema?: string;
  defaultValue?: string;
  validationRules?: string;
  description?: string;
}

export interface CreateAttributeRequest {
  name: string;
  type: AttributeType;
  required?: boolean;
  uniqueConstraint?: boolean;
  unit?: string;
  referenceModelId?: string;
  enumValues?: string;
  compositeSchema?: string;
  defaultValue?: string;
  validationRules?: string;
  description?: string;
}

export interface Record {
  id: string;
  modelId: string;
  modelName?: string;
  tenantId?: string;
  data: { [key: string]: any };
  version: number;
  status: string;
  createdAt: string;
  updatedAt: string;
  createdBy?: string;
  updatedBy?: string;
}

export interface CreateRecordRequest {
  data: { [key: string]: any };
}

export interface UpdateRecordRequest {
  data: { [key: string]: any };
}

export interface SearchRecordsParams {
  search?: string;
  status?: 'active' | 'deleted' | 'all';
  sort?: string;
  order?: 'asc' | 'desc';
  page?: number;
  size?: number;
  filters?: { [key: string]: { [key: string]: string } };
  categoryId?: string;
  includeChildren?: boolean;
}

export interface SavedFilter {
  id: string;
  modelId: string;
  modelName: string;
  userId: string;
  userName: string;
  name: string;
  description?: string;
  filters: SearchRecordsParams;
  isShared: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface CreateSavedFilterRequest {
  name: string;
  description?: string;
  filters: SearchRecordsParams;
  isShared?: boolean;
}

export interface UpdateSavedFilterRequest {
  name?: string;
  description?: string;
  filters?: SearchRecordsParams;
  isShared?: boolean;
}

// Audit Log types
export type AuditActionType = 'CREATE' | 'UPDATE' | 'DELETE' | 'VIEW' | 'EXPORT' | 'IMPORT' | 'LOGIN' | 'LOGOUT' | 'APPROVE' | 'REJECT' | 'RESTORE' | 'MERGE';
export type AuditEntityType = 'MODEL' | 'RECORD' | 'ATTRIBUTE' | 'TAXONOMY' | 'TAXONOMY_CATEGORY' | 'USER' | 'RECORD_HIERARCHY' | 'RECORD_VERSION' | 'SAVED_FILTER' | 'DATA_SOURCE';

export interface AuditLog {
  id: string;
  userId?: string;
  username?: string;
  actionType: AuditActionType;
  entityType: AuditEntityType;
  entityId?: string;
  entityName?: string;
  modelId?: string;
  changes?: { [key: string]: any };
  ipAddress?: string;
  userAgent?: string;
  createdAt: string;
}

export interface AuditLogResponse {
  id: string;
  userId?: string;
  username?: string; // Changed from userName to match backend
  actionType: string;
  entityType: string;
  entityId?: string;
  entityName?: string;
  modelId?: string;
  changes?: { [key: string]: any } | string; // Can be object or string
  ipAddress?: string;
  userAgent?: string;
  createdAt: string;
}

// Duplicate Detection types
export type DuplicateGroupStatus = 'PENDING' | 'REVIEWED' | 'MERGED' | 'REJECTED';

export interface DuplicateGroup {
  id: string;
  modelId: string;
  modelName: string;
  status: DuplicateGroupStatus;
  similarityScore?: number;
  createdAt: string;
  updatedAt: string;
  reviewedBy?: string;
  reviewedAt?: string;
  records: DuplicateRecord[];
}

export interface DuplicateRecord {
  id: string;
  recordId: string;
  recordData: { [key: string]: any };
  isGolden: boolean;
  similarityDetails?: { [key: string]: any };
  createdAt: string;
}

export type MatchingAlgorithm = 'EXACT' | 'FUZZY' | 'LEVENSHTEIN' | 'JARO_WINKLER' | 'CONTAINS';

export interface DuplicateMatchingRule {
  id: string;
  modelId: string;
  attributeName: string;
  weight: number;
  algorithm: MatchingAlgorithm;
  threshold: number;
  isActive: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface CreateDuplicateMatchingRuleRequest {
  attributeName: string;
  weight?: number;
  algorithm?: MatchingAlgorithm;
  threshold?: number;
  isActive?: boolean;
}

export interface MergeDuplicatesRequest {
  goldenRecordId: string;
  fieldMapping?: { [key: string]: string }; // field name -> record ID
  deleteDuplicates?: boolean;
}

// Data Source types
export type DataSourceType = 'FILE' | 'DATABASE' | 'API' | 'STREAM';
export type DataSourceStatus = 'INACTIVE' | 'ACTIVE' | 'ERROR' | 'PAUSED';

export interface DataSource {
  id: string;
  name: string;
  description?: string;
  sourceType: DataSourceType;
  connectionConfig?: { [key: string]: any };
  metadata?: { [key: string]: any };
  status: DataSourceStatus;
  lastSyncAt?: string;
  syncSchedule?: string;
  tenantId?: string;
  createdBy?: string;
  createdAt: string;
  updatedBy?: string;
  updatedAt: string;
}

export interface CreateDataSourceRequest {
  name: string;
  description?: string;
  sourceType: DataSourceType;
  connectionConfig?: { [key: string]: any };
  metadata?: { [key: string]: any };
  syncSchedule?: string;
  tenantId?: string;
}

export interface UpdateDataSourceRequest {
  name?: string;
  description?: string;
  sourceType?: DataSourceType;
  connectionConfig?: { [key: string]: any };
  metadata?: { [key: string]: any };
  status?: DataSourceStatus;
  syncSchedule?: string;
  tenantId?: string;
}

// Raw Data Record types
export type RawDataRecordStatus = 'PENDING' | 'PROCESSING' | 'PROCESSED' | 'ERROR' | 'SKIPPED';

export interface RawDataRecord {
  id: string;
  dataSourceId: string;
  dataSourceName: string;
  rawData: { [key: string]: any };
  metadata?: { [key: string]: any };
  status: RawDataRecordStatus;
  errorMessage?: string;
  processedAt?: string;
  processedRecordId?: string;
  processingMetadata?: { [key: string]: any };
  tenantId?: string;
  createdAt: string;
  updatedAt: string;
}

export interface CreateRawDataRecordRequest {
  dataSourceId: string;
  rawData: { [key: string]: any };
  metadata?: { [key: string]: any };
  tenantId?: string;
}

// Data Mapping types
export type MappingExecutionStatus = 'PENDING' | 'PROCESSING' | 'SUCCESS' | 'ERROR' | 'SKIPPED';

export interface MappingRule {
  sourceField: string;
  targetAttribute: string;
  transformation?: { [key: string]: any };
}

export interface DataMapping {
  id: string;
  dataSourceId: string;
  dataSourceName: string;
  modelId: string;
  modelName: string;
  name: string;
  description?: string;
  isActive: boolean;
  mappingRules: MappingRule[];
  transformationRules?: { [key: string]: any };
  validationRules?: { [key: string]: any };
  tenantId?: string;
  createdBy?: string;
  createdAt: string;
  updatedBy?: string;
  updatedAt: string;
}

export interface CreateDataMappingRequest {
  dataSourceId: string;
  modelId: string;
  name: string;
  description?: string;
  isActive?: boolean;
  mappingRules: MappingRule[];
  transformationRules?: { [key: string]: any };
  validationRules?: { [key: string]: any };
  tenantId?: string;
}

export interface UpdateDataMappingRequest {
  dataSourceId?: string;
  modelId?: string;
  name?: string;
  description?: string;
  isActive?: boolean;
  mappingRules?: MappingRule[];
  transformationRules?: { [key: string]: any };
  validationRules?: { [key: string]: any };
  tenantId?: string;
}

export interface MappingExecution {
  id: string;
  mappingId: string;
  mappingName: string;
  rawDataRecordId?: string;
  status: MappingExecutionStatus;
  sourceData?: { [key: string]: any };
  mappedData?: { [key: string]: any };
  transformedData?: { [key: string]: any };
  errorMessage?: string;
  executionMetadata?: { [key: string]: any };
  createdRecordId?: string;
  tenantId?: string;
  startedAt?: string;
  completedAt?: string;
  createdAt: string;
}

export interface PagedResponse<T> {
  content: T[];
  page: {
    number: number;
    size: number;
    totalElements: number;
    totalPages: number;
  };
}

export interface RecordVersionResponse {
  version: number;
  data: { [key: string]: any };
  changedFields: string[];
  createdAt: string;
  createdBy?: string;
}

export interface RecordVersionsResponse {
  recordId: string;
  currentVersion: number;
  totalVersions: number;
  versions: RecordVersionResponse[];
}

// Taxonomy types
export interface Taxonomy {
  id: string;
  name: string;
  description?: string;
  modelId: string;
  modelName: string;
  tenantId?: string;
  createdAt: string;
  updatedAt: string;
  createdBy?: string;
}

export interface TaxonomyCategory {
  id: string;
  taxonomyId: string;
  taxonomyName: string;
  parentId?: string;
  parentName?: string;
  name: string;
  description?: string;
  code?: string;
  level: number;
  path?: string;
  createdAt: string;
  updatedAt: string;
  children?: TaxonomyCategory[];
}

export interface CreateTaxonomyRequest {
  name: string;
  description?: string;
  modelId: string;
}

export interface CreateTaxonomyCategoryRequest {
  name: string;
  description?: string;
  code?: string;
  parentId?: string;
}

export interface RecordTaxonomyAssignment {
  id: string;
  recordId: string;
  categoryId: string;
  categoryName: string;
  taxonomyId: string;
  taxonomyName: string;
  createdAt: string;
  createdBy?: string;
}

export interface AssignRecordToCategoryRequest {
  categoryId: string;
}

export interface RecordCategoriesResponse {
  recordId: string;
  categories: RecordTaxonomyAssignment[];
}

// Record Hierarchy types
export interface RecordHierarchy {
  id: string;
  recordId: string;
  parentRecordId?: string;
  hierarchyType?: string;
  level: number;
  path?: string;
  createdAt: string;
  updatedAt: string;
}

export interface CreateRecordHierarchyRequest {
  parentRecordId: string;
  hierarchyType?: string;
}

export interface RecordHierarchyTree {
  recordId: string;
  parentIds: string[];
  childrenIds: string[];
  pathFromRoot: RecordPathItem[];
  hierarchyType?: string;
  level: number;
}

export interface RecordPathItem {
  recordId: string;
  recordName: string;
}

// Import/Export types
export interface ImportResult {
  successCount: number;
  errorCount: number;
  errors: string[];
}

// Auth types
export interface LoginRequest {
  username: string;
  password: string;
}

export interface LoginResponse {
  token: string;
  userId: string;
  username: string;
  role: UserRole;
}

// User types
export enum UserRole {
  ADMIN = 'ADMIN',
  USER = 'USER'
}

export interface User {
  id: string;
  username: string;
  email: string;
  role: UserRole;
  enabled: boolean;
  tenantId?: string;
  createdAt: string;
  updatedAt: string;
  lastLogin?: string;
}

export interface CreateUserRequest {
  username: string;
  password: string;
  email: string;
  role?: UserRole;
}

export interface UpdateUserRequest {
  username?: string;
  password?: string;
  email?: string;
  role?: UserRole;
  enabled?: boolean;
}

// Integration Monitoring types
export interface DataSourceMonitoringResponse {
  dataSourceId: string;
  dataSourceName: string;
  status: DataSourceStatus;
  lastSyncAt?: string;
  syncSchedule?: string;
  totalRawRecords: number;
  pendingRecords: number;
  processingRecords: number;
  processedRecords: number;
  errorRecords: number;
  skippedRecords: number;
  totalMappings: number;
  pendingMappings: number;
  successMappings: number;
  errorMappings: number;
  lastErrorMessage?: string;
  lastErrorAt?: string;
  lastSuccessfulProcessAt?: string;
}

export interface IntegrationMonitoringSummaryResponse {
  totalDataSources: number;
  activeDataSources: number;
  inactiveDataSources: number;
  errorDataSources: number;
  pausedDataSources: number;
  totalRawRecords: number;
  pendingRawRecords: number;
  processedRawRecords: number;
  errorRawRecords: number;
  totalMappings: number;
  successMappings: number;
  errorMappings: number;
  dataSources: DataSourceMonitoringResponse[];
}

export interface DashboardStatsResponse {
  totalModels: number;
  modelsWithRecords: number;
  totalRecords: number;
  draftRecords: number;
  activeRecords: number;
  archivedRecords: number;
  recordsByModel: Record<string, number>;
  totalDataSources: number;
  activeDataSources: number;
  errorDataSources: number;
  totalRawRecords: number;
  pendingRawRecords: number;
  processedRawRecords: number;
  errorRawRecords: number;
  totalMappings: number;
  activeMappings: number;
  successMappings: number;
  errorMappings: number;
  totalTaxonomies: number;
  totalCategories: number;
  totalDuplicateGroups: number;
  pendingDuplicateGroups: number;
  mergedDuplicateGroups: number;
  totalUsers: number;
  activeUsers: number;
  recentActivities: AuditLogResponse[];
  totalRecordVersions: number;
}

// Visual Editor Types
export interface VisualModelStructure {
  model: VisualModelNode;
  relatedModels: VisualModelNode[];
  relationships: VisualRelationshipEdge[];
  layout: LayoutData;
}

export interface VisualModelNode {
  id: string;
  name: string;
  description?: string;
  attributes: VisualAttributeNode[];
  position: Position;
}

export interface VisualAttributeNode {
  id: string;
  name: string;
  dataType: string;
  required: boolean;
  uniqueConstraint: boolean;
  validationRules?: { [key: string]: any };
  unit?: string;
  description?: string;
  position: Position;
  parentModelId: string;
  /** true если атрибут создан в редакторе и ещё не сохранён на backend */
  isNew?: boolean;
}

export interface VisualRelationshipEdge {
  id: string;
  sourceModelId: string;
  targetModelId: string;
  relationshipType: string;
  relationshipTypeName?: string;
  cardinality?: string; // ONE_TO_ONE, ONE_TO_MANY, MANY_TO_MANY
}

export interface Position {
  x: number;
  y: number;
}

export interface LayoutData {
  modelPosition: Position;
  attributePositions: { [key: string]: Position };
}

export interface SaveLayoutRequest {
  modelPosition: Position;
  attributePositions: { [key: string]: Position };
}

export interface ValidateModelRequest {
  name: string;
  description?: string;
  attributes: ValidateAttributeRequest[];
}

export interface ValidateAttributeRequest {
  name: string;
  dataType: string;
  required?: boolean;
  uniqueConstraint?: boolean;
  validationRules?: { [key: string]: any };
  unit?: string;
  description?: string;
}

export interface ValidationResult {
  valid: boolean;
  errors: ValidationError[];
}

export interface ValidationError {
  field: string;
  message: string;
}

export interface AttributeTemplate {
  id: string;
  name: string;
  dataType: string;
  description?: string;
  validationRules?: { [key: string]: any };
  unit?: string;
  createdBy: string;
  usageCount: number;
  createdAt: string;
  updatedAt: string;
}

export interface CreateAttributeTemplateRequest {
  name: string;
  dataType: string;
  description?: string;
  validationRules?: { [key: string]: any };
  unit?: string;
}

// Relationships Types
export interface RelationshipType {
  id: string;
  name: string;
  description?: string;
  directionType: 'UNIDIRECTIONAL' | 'BIDIRECTIONAL';
  cardinality: 'ONE_TO_ONE' | 'ONE_TO_MANY' | 'MANY_TO_MANY';
  validationRules?: { [key: string]: any };
  isActive: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface CreateRelationshipTypeRequest {
  name: string;
  description?: string;
  directionType: 'UNIDIRECTIONAL' | 'BIDIRECTIONAL';
  cardinality: 'ONE_TO_ONE' | 'ONE_TO_MANY' | 'MANY_TO_MANY';
  validationRules?: { [key: string]: any };
}

export interface Relationship {
  id: string;
  sourceRecordId: string;
  sourceRecordName?: string;
  sourceModelId?: string;
  targetRecordId: string;
  targetRecordName?: string;
  targetModelId?: string;
  relationshipType: RelationshipType;
  direction: 'FORWARD' | 'REVERSE' | 'BIDIRECTIONAL';
  metadata?: { [key: string]: any };
  createdAt: string;
  createdBy?: string;
  createdByUsername?: string;
}

export interface CreateRelationshipRequest {
  sourceRecordId: string;
  targetRecordId: string;
  relationshipTypeId: string;
  direction: 'FORWARD' | 'REVERSE' | 'BIDIRECTIONAL';
  metadata?: { [key: string]: any };
}

export interface GraphNode {
  id: string;
  recordId: string;
  recordName: string;
  modelId: string;
  modelName: string;
  level: number;
}

export interface GraphEdge {
  id: string;
  sourceId: string;
  targetId: string;
  relationshipTypeId: string;
  relationshipTypeName: string;
  direction: 'FORWARD' | 'REVERSE' | 'BIDIRECTIONAL';
  metadata?: { [key: string]: any };
}

export interface RelationshipGraph {
  nodes: GraphNode[];
  edges: GraphEdge[];
  centerNodeId: string;
  filteredNodeCount?: number;
  totalNodeCount?: number;
}

export interface ModelRelationshipRule {
  id: string;
  sourceModelId: string;
  sourceModelName?: string;
  targetModelId: string;
  targetModelName?: string;
  relationshipTypeId: string;
  relationshipTypeName?: string;
  allowed: boolean;
  maxConnections?: number;
  validationRules?: { [key: string]: any };
  createdAt: string;
  updatedAt: string;
}

export interface CreateModelRelationshipRuleRequest {
  sourceModelId: string;
  targetModelId: string;
  relationshipTypeId: string;
  allowed: boolean;
  maxConnections?: number;
  validationRules?: { [key: string]: any };
}
