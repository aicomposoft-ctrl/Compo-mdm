import { useState, useEffect, useCallback, useRef } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { recordsApi, modelsApi, savedFiltersApi } from '../services/api';
import { Record, Model, PagedResponse, SearchRecordsParams, ImportResult, Attribute, SavedFilter, CreateSavedFilterRequest } from '../types';
import '../styles/RecordsList.css';

interface Filter {
  id: string;
  attributeName: string;
  operator: string;
  value: string;
}

const FILTER_OPERATORS = [
  { value: 'equals', label: 'Равно' },
  { value: 'not_equals', label: 'Не равно' },
  { value: 'contains', label: 'Содержит' },
  { value: 'gte', label: 'Больше или равно' },
  { value: 'lte', label: 'Меньше или равно' },
  { value: 'gt', label: 'Больше' },
  { value: 'lt', label: 'Меньше' },
  { value: 'in', label: 'В списке' },
  { value: 'not_in', label: 'Не в списке' },
];

function RecordsList() {
  const { modelId } = useParams<{ modelId: string }>();
  const navigate = useNavigate();
  const [records, setRecords] = useState<Record[]>([]);
  const [model, setModel] = useState<Model | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  
  // Параметры поиска
  const [search, setSearch] = useState('');
  const [debouncedSearch, setDebouncedSearch] = useState('');
  const [status, setStatus] = useState<'active' | 'deleted' | 'all'>('active');
  const [sort, setSort] = useState('createdAt');
  const [order, setOrder] = useState<'asc' | 'desc'>('desc');
  const [page, setPage] = useState(0);
  const [size] = useState(20);
  const [pagination, setPagination] = useState<{ totalElements: number; totalPages: number; number: number } | null>(null);
  const [filters, setFilters] = useState<Filter[]>([]);
  const [showFilters, setShowFilters] = useState(false);
  const [savedFilters, setSavedFilters] = useState<SavedFilter[]>([]);
  const [showSaveFilterModal, setShowSaveFilterModal] = useState(false);
  const [saveFilterName, setSaveFilterName] = useState('');
  const [saveFilterDescription, setSaveFilterDescription] = useState('');
  const [saveFilterIsShared, setSaveFilterIsShared] = useState(false);
  const [showImportModal, setShowImportModal] = useState(false);
  const [importFormat, setImportFormat] = useState<'csv' | 'json'>('csv');
  const [importing, setImporting] = useState(false);
  const [importResult, setImportResult] = useState<ImportResult | null>(null);
  const fileInputRef = useRef<HTMLInputElement>(null);

  // Debounce для поиска - обновляем debouncedSearch с задержкой
  useEffect(() => {
    const timer = setTimeout(() => {
      setDebouncedSearch(search);
      setPage(0); // Сбрасываем на первую страницу при новом поиске
    }, 300);

    return () => clearTimeout(timer);
  }, [search]);

  const loadData = useCallback(async () => {
    if (!modelId) return;

    try {
      setLoading(true);
      setError(null);

      const modelData = await modelsApi.getById(modelId);
      setModel(modelData);

      // Всегда используем поиск для единообразия и поддержки пагинации
      const filtersMap: { [key: string]: { [key: string]: string } } = {};
      filters.forEach(filter => {
        if (filter.attributeName && filter.operator && filter.value) {
          if (!filtersMap[filter.attributeName]) {
            filtersMap[filter.attributeName] = {};
          }
          filtersMap[filter.attributeName][filter.operator] = filter.value;
        }
      });

      const params: SearchRecordsParams = {
        search: debouncedSearch && debouncedSearch.trim() ? debouncedSearch.trim() : undefined,
        status: status || 'active',
        sort: sort || 'createdAt',
        order: order || 'desc',
        page: page || 0,
        size: size || 20,
        filters: Object.keys(filtersMap).length > 0 ? filtersMap : undefined,
      };
      
      const response = await recordsApi.search(modelId, params);
      setRecords(response.content);
      setPagination({
        totalElements: response.page.totalElements,
        totalPages: response.page.totalPages,
        number: response.page.number,
      });
    } catch (err: any) {
      setError(
        err.response?.data?.message ||
        err.response?.data?.error ||
        'Ошибка при загрузке записей'
      );
      console.error('Error loading records:', err);
    } finally {
      setLoading(false);
    }
  }, [modelId, debouncedSearch, status, sort, order, page, size, filters]);

  useEffect(() => {
    if (modelId) {
      loadData();
      loadSavedFilters();
    }
  }, [modelId, loadData]);

  const loadSavedFilters = async () => {
    if (!modelId) return;
    try {
      const filters = await savedFiltersApi.getAll(modelId);
      setSavedFilters(filters);
    } catch (err) {
      console.error('Error loading saved filters:', err);
    }
  };

  const handleSearchChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    setSearch(e.target.value);
  };

  const handleStatusChange = (e: React.ChangeEvent<HTMLSelectElement>) => {
    setStatus(e.target.value as 'active' | 'deleted' | 'all');
    setPage(0);
  };

  const handleSortChange = (e: React.ChangeEvent<HTMLSelectElement>) => {
    setSort(e.target.value);
    setPage(0);
  };

  const handleOrderChange = (e: React.ChangeEvent<HTMLSelectElement>) => {
    setOrder(e.target.value as 'asc' | 'desc');
    setPage(0);
  };

  const handleAddFilter = () => {
    const newFilter: Filter = {
      id: crypto.randomUUID(),
      attributeName: '',
      operator: 'equals',
      value: '',
    };
    setFilters([...filters, newFilter]);
    setShowFilters(true);
  };

  const handleRemoveFilter = (filterId: string) => {
    setFilters(filters.filter(f => f.id !== filterId));
    setPage(0);
  };

  const handleFilterChange = (filterId: string, field: keyof Filter, value: string) => {
    setFilters(prevFilters => prevFilters.map(f => 
      f.id === filterId ? { ...f, [field]: value } : f
    ));
    // Не сбрасываем страницу при изменении значения фильтра (только при изменении атрибута или оператора)
    if (field !== 'value') {
      setPage(0);
    }
  };

  const handleClearFilters = () => {
    setFilters([]);
    setPage(0);
  };

  const handleSaveFilter = async () => {
    if (!modelId || !saveFilterName.trim()) {
      alert('Введите название фильтра');
      return;
    }

    try {
      const filtersMap: { [key: string]: { [key: string]: string } } = {};
      filters.forEach(filter => {
        if (filter.attributeName && filter.operator && filter.value) {
          if (!filtersMap[filter.attributeName]) {
            filtersMap[filter.attributeName] = {};
          }
          filtersMap[filter.attributeName][filter.operator] = filter.value;
        }
      });

      const params: SearchRecordsParams = {
        search: debouncedSearch && debouncedSearch.trim() ? debouncedSearch.trim() : undefined,
        status: status || 'active',
        sort: sort || 'createdAt',
        order: order || 'desc',
        page: 0, // Сохраняем без пагинации
        size: size || 20,
        filters: Object.keys(filtersMap).length > 0 ? filtersMap : undefined,
      };

      const request: CreateSavedFilterRequest = {
        name: saveFilterName.trim(),
        description: saveFilterDescription.trim() || undefined,
        filters: params,
        isShared: saveFilterIsShared,
      };

      await savedFiltersApi.create(modelId, request);
      await loadSavedFilters();
      setShowSaveFilterModal(false);
      setSaveFilterName('');
      setSaveFilterDescription('');
      setSaveFilterIsShared(false);
    } catch (err: any) {
      const errorMessage = err.response?.data?.message || 
                          err.response?.data?.error || 
                          'Ошибка при сохранении фильтра';
      alert(errorMessage);
      console.error('Error saving filter:', err);
    }
  };

  const handleLoadSavedFilter = (savedFilter: SavedFilter) => {
    const params = savedFilter.filters;
    
    if (params.search) {
      setSearch(params.search);
      setDebouncedSearch(params.search);
    } else {
      setSearch('');
      setDebouncedSearch('');
    }
    
    if (params.status) {
      setStatus(params.status as 'active' | 'deleted' | 'all');
    }
    
    if (params.sort) {
      setSort(params.sort);
    }
    
    if (params.order) {
      setOrder(params.order as 'asc' | 'desc');
    }

    // Загружаем фильтры по атрибутам
    if (params.filters) {
      const loadedFilters: Filter[] = [];
      Object.entries(params.filters).forEach(([attributeName, operators]) => {
        Object.entries(operators).forEach(([operator, value]) => {
          loadedFilters.push({
            id: crypto.randomUUID(),
            attributeName,
            operator,
            value,
          });
        });
      });
      setFilters(loadedFilters);
      setShowFilters(true);
    } else {
      setFilters([]);
    }

    setPage(0);
  };

  const handleDeleteSavedFilter = async (filterId: string, e: React.MouseEvent) => {
    e.stopPropagation();
    if (!modelId) return;
    
    if (!window.confirm('Вы уверены, что хотите удалить этот сохраненный фильтр?')) {
      return;
    }

    try {
      await savedFiltersApi.delete(modelId, filterId);
      await loadSavedFilters();
    } catch (err: any) {
      const errorMessage = err.response?.data?.message || 
                          err.response?.data?.error || 
                          'Ошибка при удалении фильтра';
      alert(errorMessage);
      console.error('Error deleting saved filter:', err);
    }
  };

  const getOperatorsForAttribute = (attribute: Attribute | undefined) => {
    if (!attribute) return FILTER_OPERATORS;
    
    // Для строковых типов
    if (['STRING', 'ENUM'].includes(attribute.type)) {
      return FILTER_OPERATORS.filter(op => 
        ['equals', 'not_equals', 'contains', 'in', 'not_in'].includes(op.value)
      );
    }
    
    // Для числовых типов
    if (['INTEGER', 'FLOAT'].includes(attribute.type)) {
      return FILTER_OPERATORS.filter(op => 
        ['equals', 'not_equals', 'gte', 'lte', 'gt', 'lt', 'in', 'not_in'].includes(op.value)
      );
    }
    
    // Для булевых
    if (attribute.type === 'BOOLEAN') {
      return FILTER_OPERATORS.filter(op => 
        ['equals', 'not_equals'].includes(op.value)
      );
    }
    
    // Для дат
    if (['DATE', 'TIME', 'DATETIME'].includes(attribute.type)) {
      return FILTER_OPERATORS.filter(op => 
        ['equals', 'not_equals', 'gte', 'lte', 'gt', 'lt'].includes(op.value)
      );
    }
    
    return FILTER_OPERATORS;
  };

  const handlePageChange = (newPage: number) => {
    setPage(newPage);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const handleCreateRecord = () => {
    navigate(`/models/${modelId}/records/create`);
  };

  const handleExport = async (format: 'csv' | 'json') => {
    if (!modelId) return;
    try {
      const blob = await recordsApi.exportRecords(modelId, format);
      const url = window.URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `records_export_${model?.name || 'data'}.${format}`;
      document.body.appendChild(a);
      a.click();
      window.URL.revokeObjectURL(url);
      document.body.removeChild(a);
    } catch (err: any) {
      alert('Ошибка при экспорте данных: ' + (err.response?.data?.message || err.message));
      console.error('Error exporting records:', err);
    }
  };

  const handleImportClick = () => {
    setShowImportModal(true);
    setImportResult(null);
  };

  const handleFileSelect = async (event: React.ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0];
    if (!file || !modelId) return;

    try {
      setImporting(true);
      setError(null);
      const result = await recordsApi.importRecords(modelId, file, importFormat);
      setImportResult(result);
      if (result.errorCount === 0) {
        // Перезагружаем данные после успешного импорта
        setTimeout(() => {
          loadData();
          setShowImportModal(false);
        }, 2000);
      }
    } catch (err: any) {
      setError('Ошибка при импорте данных: ' + (err.response?.data?.message || err.message));
      console.error('Error importing records:', err);
    } finally {
      setImporting(false);
      if (fileInputRef.current) {
        fileInputRef.current.value = '';
      }
    }
  };

  const handleDownloadTemplate = () => {
    if (!model) return;
    
    // Формируем заголовки CSV
    const headers = [
      'ID (опционально)',
      'Статус (опционально)',
      ...attributes.map((attr) => attr.name),
    ];
    
    // Создаём пример строки с пустыми значениями
    const exampleRow = [
      '', // ID - пустое, будет сгенерирован
      'active', // Статус по умолчанию
      ...attributes.map((attr) => {
        // Примеры значений в зависимости от типа
        switch (attr.type) {
          case 'INTEGER':
            return '0';
          case 'FLOAT':
            return '0.0';
          case 'BOOLEAN':
            return 'true';
          case 'DATE':
            return '2024-01-01';
          case 'TIME':
            return '12:00:00';
          case 'DATETIME':
            return '2024-01-01T12:00:00';
          default:
            return `Пример_${attr.name}`;
        }
      }),
    ];
    
    // Формируем CSV содержимое
    const csvContent = [
      headers.join(','),
      exampleRow.join(','),
      // Добавляем ещё одну пустую строку для удобства редактирования
      exampleRow.map(() => '').join(','),
    ].join('\n');
    
    // Создаём и скачиваем файл
    const blob = new Blob(['\ufeff' + csvContent], { type: 'text/csv;charset=utf-8;' }); // BOM для правильной кодировки в Excel
    const url = window.URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `import_template_${model.name || 'records'}.csv`;
    document.body.appendChild(a);
    a.click();
    window.URL.revokeObjectURL(url);
    document.body.removeChild(a);
  };

  const handleViewRecord = (recordId: string) => {
    navigate(`/models/${modelId}/records/${recordId}`);
  };

  const handleDeleteRecord = async (recordId: string, recordName?: string) => {
    if (!modelId) return;
    
    const confirmMessage = recordName 
      ? `Вы уверены, что хотите удалить запись "${recordName}"?`
      : 'Вы уверены, что хотите удалить эту запись?';
    
    if (!window.confirm(confirmMessage)) {
      return;
    }

    try {
      await recordsApi.delete(modelId, recordId);
      // Перезагружаем список записей
      loadData();
    } catch (err: any) {
      const errorMessage = err.response?.data?.message || 
                          err.response?.data?.error || 
                          'Ошибка при удалении записи';
      alert(errorMessage);
      console.error('Error deleting record:', err);
    }
  };

  if (loading) {
    return (
      <div className="records-list">
        <div className="loading">Загрузка...</div>
      </div>
    );
  }

  if (error) {
    return (
      <div className="records-list">
        <div className="error-banner">{error}</div>
        <button onClick={() => navigate('/')} className="btn btn-secondary">
          ← Назад к моделям
        </button>
      </div>
    );
  }

  if (!model) {
    return (
      <div className="records-list">
        <div className="error-banner">Модель не найдена</div>
        <button onClick={() => navigate('/')} className="btn btn-secondary">
          ← Назад к моделям
        </button>
      </div>
    );
  }

  // Получаем атрибуты модели для отображения колонок
  const attributes = model.attributes || [];
  const csvExampleHeader = [
    // служебные колонки можно не указывать, поэтому показываем их как пример в скобках
    'ID (опционально)',
    'Статус (опционально)',
    ...attributes.slice(0, 5).map((attr) => attr.name),
  ].join(',');

  return (
    <div className="records-list">
      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Записи модели: {model.name}</h2>
            {model.description && (
              <p className="card-subtitle">{model.description}</p>
            )}
          </div>
          <div className="header-actions">
            <div style={{ display: 'flex', gap: '0.5rem', flexWrap: 'wrap' }}>
              <button
                onClick={() => handleExport('csv')}
                className="btn btn-info"
                title="Экспорт в CSV"
              >
                📥 CSV
              </button>
              <button
                onClick={() => handleExport('json')}
                className="btn btn-info"
                title="Экспорт в JSON"
              >
                📥 JSON
              </button>
              <button
                onClick={handleImportClick}
                className="btn btn-success"
                title="Импорт данных"
              >
                📤 Импорт
              </button>
              <button
                onClick={() => navigate(`/models/${modelId}/duplicates`)}
                className="btn btn-warning"
                title="Просмотр дубликатов"
              >
                🔍 Дубликаты
              </button>
            </div>
            <div style={{ display: 'flex', gap: '0.5rem' }}>
              <button
                onClick={() => navigate(`/models/${modelId}`)}
                className="btn btn-secondary"
              >
                ← К модели
              </button>
              <button
                onClick={handleCreateRecord}
                className="btn btn-primary"
              >
                + Создать запись
              </button>
            </div>
          </div>
        </div>

        {/* Панель поиска и фильтров */}
        <div className="search-panel" style={{ marginBottom: '1rem', padding: '1rem', background: '#f5f5f5', borderRadius: '4px' }}>
          {/* Сохраненные фильтры */}
          <div style={{ marginBottom: '1rem', paddingBottom: '1rem', borderBottom: '1px solid #ddd' }}>
            <div style={{ display: 'flex', gap: '0.5rem', alignItems: 'center', flexWrap: 'wrap' }}>
              <label style={{ fontWeight: 'bold', marginRight: '0.5rem' }}>Сохраненные фильтры:</label>
              <select
                className="form-input"
                style={{ minWidth: '200px' }}
                value=""
                onChange={(e) => {
                  const filterId = e.target.value;
                  if (filterId) {
                    const filter = savedFilters.find(f => f.id === filterId);
                    if (filter) {
                      handleLoadSavedFilter(filter);
                    }
                    e.target.value = ''; // Сброс выбора
                  }
                }}
              >
                <option value="">-- Выберите сохраненный фильтр --</option>
                {savedFilters.map((sf) => (
                  <option key={sf.id} value={sf.id}>
                    {sf.name} {sf.isShared && '(Общий)'}
                  </option>
                ))}
              </select>
              <button
                onClick={() => setShowSaveFilterModal(true)}
                className="btn btn-sm btn-primary"
                disabled={filters.length === 0 && !debouncedSearch && status === 'active'}
                title="Сохранить текущие фильтры"
              >
                💾 Сохранить фильтр
              </button>
            </div>
          </div>

          <div style={{ display: 'flex', gap: '1rem', flexWrap: 'wrap', alignItems: 'center' }}>
            <div style={{ flex: '1', minWidth: '200px' }}>
              <label style={{ display: 'block', marginBottom: '0.5rem', fontWeight: 'bold' }}>Поиск:</label>
              <input
                type="text"
                value={search}
                onChange={handleSearchChange}
                placeholder="Введите текст для поиска..."
                className="form-input"
                style={{ width: '100%' }}
              />
            </div>
            <div>
              <label style={{ display: 'block', marginBottom: '0.5rem', fontWeight: 'bold' }}>Статус:</label>
              <select
                value={status}
                onChange={handleStatusChange}
                className="form-input"
              >
                <option value="active">Активные</option>
                <option value="deleted">Удаленные</option>
                <option value="all">Все</option>
              </select>
            </div>
            <div>
              <label style={{ display: 'block', marginBottom: '0.5rem', fontWeight: 'bold' }}>Сортировка:</label>
              <select
                value={sort}
                onChange={handleSortChange}
                className="form-input"
              >
                <option value="createdAt">Дата создания</option>
                <option value="updatedAt">Дата обновления</option>
                <option value="version">Версия</option>
              </select>
            </div>
            <div>
              <label style={{ display: 'block', marginBottom: '0.5rem', fontWeight: 'bold' }}>Порядок:</label>
              <select
                value={order}
                onChange={handleOrderChange}
                className="form-input"
              >
                <option value="desc">По убыванию</option>
                <option value="asc">По возрастанию</option>
              </select>
            </div>
          </div>

          {/* Визуализация активных фильтров */}
          {(debouncedSearch || status !== 'active' || filters.length > 0) && (
            <div style={{ 
              marginTop: '1rem', 
              padding: '0.75rem', 
              background: '#e3f2fd', 
              borderRadius: '4px',
              border: '1px solid #90caf9'
            }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', flexWrap: 'wrap' }}>
                <strong style={{ color: '#1976d2', marginRight: '0.5rem' }}>Активные фильтры:</strong>
                
                {debouncedSearch && (
                  <span className="filter-chip">
                    Поиск: "{debouncedSearch}"
                    <button
                      onClick={() => {
                        setSearch('');
                        setDebouncedSearch('');
                        setPage(0);
                      }}
                      className="filter-chip-remove"
                      title="Удалить поиск"
                    >
                      ×
                    </button>
                  </span>
                )}
                
                {status !== 'active' && (
                  <span className="filter-chip">
                    Статус: {status === 'deleted' ? 'Удаленные' : 'Все'}
                    <button
                      onClick={() => {
                        setStatus('active');
                        setPage(0);
                      }}
                      className="filter-chip-remove"
                      title="Сбросить статус"
                    >
                      ×
                    </button>
                  </span>
                )}
                
                {filters.map((filter) => {
                  const attribute = attributes.find(a => a.name === filter.attributeName);
                  const operatorLabel = FILTER_OPERATORS.find(op => op.value === filter.operator)?.label || filter.operator;
                  
                  return (
                    <span key={filter.id} className="filter-chip">
                      {filter.attributeName} {operatorLabel} "{filter.value}"
                      <button
                        onClick={() => handleRemoveFilter(filter.id)}
                        className="filter-chip-remove"
                        title="Удалить фильтр"
                      >
                        ×
                      </button>
                    </span>
                  );
                })}
                
                {(debouncedSearch || status !== 'active' || filters.length > 0) && (
                  <button
                    onClick={() => {
                      setSearch('');
                      setDebouncedSearch('');
                      setStatus('active');
                      setFilters([]);
                      setPage(0);
                    }}
                    className="btn btn-sm"
                    style={{ background: '#dc3545', color: 'white', marginLeft: 'auto' }}
                  >
                    Очистить все
                  </button>
                )}
              </div>
            </div>
          )}

          {/* Панель фильтров по атрибутам */}
          <div style={{ marginTop: '1rem', borderTop: '1px solid #ddd', paddingTop: '1rem' }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '0.5rem' }}>
              <div style={{ display: 'flex', gap: '0.5rem', alignItems: 'center' }}>
                <button
                  onClick={() => setShowFilters(!showFilters)}
                  className="btn btn-sm"
                  style={{ background: '#6c757d', color: 'white' }}
                >
                  {showFilters ? '▼' : '▶'} Фильтры {filters.length > 0 && `(${filters.length})`}
                </button>
                {filters.length > 0 && (
                  <button
                    onClick={handleClearFilters}
                    className="btn btn-sm"
                    style={{ background: '#dc3545', color: 'white' }}
                  >
                    Очистить все
                  </button>
                )}
                <button
                  onClick={handleAddFilter}
                  className="btn btn-sm btn-primary"
                >
                  + Добавить фильтр
                </button>
              </div>
            </div>

            {showFilters && filters.length > 0 && (
              <div style={{ display: 'flex', flexDirection: 'column', gap: '0.5rem' }}>
                {filters.map((filter) => {
                  const attribute = attributes.find(a => a.name === filter.attributeName);
                  const availableOperators = getOperatorsForAttribute(attribute);
                  
                  return (
                    <div key={filter.id} style={{ 
                      display: 'flex', 
                      gap: '0.5rem', 
                      alignItems: 'center',
                      padding: '0.5rem',
                      background: 'white',
                      borderRadius: '4px',
                      border: '1px solid #ddd'
                    }}>
                      <select
                        key={`${filter.id}-attr`}
                        value={filter.attributeName}
                        onChange={(e) => handleFilterChange(filter.id, 'attributeName', e.target.value)}
                        className="form-input"
                        style={{ minWidth: '150px' }}
                      >
                        <option value="">Выберите атрибут</option>
                        {attributes.map(attr => (
                          <option key={attr.id} value={attr.name}>{attr.name}</option>
                        ))}
                      </select>
                      <select
                        key={`${filter.id}-op`}
                        value={filter.operator}
                        onChange={(e) => handleFilterChange(filter.id, 'operator', e.target.value)}
                        className="form-input"
                        style={{ minWidth: '150px' }}
                      >
                        {availableOperators.map(op => (
                          <option key={op.value} value={op.value}>{op.label}</option>
                        ))}
                      </select>
                      <input
                        key={`${filter.id}-value`}
                        type="text"
                        value={filter.value}
                        onChange={(e) => handleFilterChange(filter.id, 'value', e.target.value)}
                        onBlur={() => setPage(0)} // Сбрасываем страницу только при потере фокуса
                        placeholder="Значение"
                        className="form-input"
                        style={{ flex: '1', minWidth: '150px' }}
                        autoComplete="off"
                      />
                      <button
                        onClick={() => handleRemoveFilter(filter.id)}
                        className="btn btn-sm"
                        style={{ background: '#dc3545', color: 'white' }}
                        title="Удалить фильтр"
                        type="button"
                      >
                        ✕
                      </button>
                    </div>
                  );
                })}
              </div>
            )}

            {filters.length === 0 && showFilters && (
              <div style={{ padding: '1rem', textAlign: 'center', color: '#666' }}>
                Нет активных фильтров. Нажмите "Добавить фильтр" для создания.
              </div>
            )}
          </div>

          {pagination && (
            <div style={{ marginTop: '1rem', color: '#666' }}>
              Показано {records.length} из {pagination.totalElements} записей (страница {pagination.number + 1} из {pagination.totalPages})
            </div>
          )}
        </div>

        {records.length === 0 ? (
          <div className="empty-state">
            <p>{search || status !== 'active' ? 'Записи не найдены' : 'В этой модели пока нет записей'}</p>
            {!search && status === 'active' && (
              <button
                onClick={handleCreateRecord}
                className="btn btn-primary"
              >
                Создать первую запись
              </button>
            )}
          </div>
        ) : (
          <>
          <div className="records-table-container">
            <table className="records-table">
              <thead>
                <tr>
                  <th>ID</th>
                  {attributes.slice(0, 5).map((attr) => (
                    <th key={attr.id}>{attr.name}</th>
                  ))}
                  <th>Версия</th>
                  <th>Статус</th>
                  <th>Создано</th>
                  <th>Действия</th>
                </tr>
              </thead>
              <tbody>
                {records.map((record) => (
                  <tr key={record.id}>
                    <td className="record-id">{record.id.substring(0, 8)}...</td>
                    {attributes.slice(0, 5).map((attr) => (
                      <td key={attr.id}>
                        {record.data[attr.name] !== undefined
                          ? String(record.data[attr.name])
                          : '-'}
                      </td>
                    ))}
                    <td>{record.version}</td>
                    <td>
                      <span className={`status-badge status-${record.status}`}>
                        {record.status}
                      </span>
                    </td>
                    <td>
                      {new Date(record.createdAt).toLocaleDateString('ru-RU')}
                    </td>
                    <td>
                      <div className="record-actions">
                        <button
                          onClick={() => handleViewRecord(record.id)}
                          className="btn btn-sm btn-link"
                        >
                          Просмотр
                        </button>
                        <button
                          onClick={() => handleDeleteRecord(record.id)}
                          className="btn btn-sm btn-danger"
                          title="Удалить запись"
                        >
                          🗑️
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          
          {/* Пагинация */}
          {pagination && pagination.totalPages > 1 && (
            <div className="pagination" style={{ marginTop: '1rem', display: 'flex', justifyContent: 'center', gap: '0.5rem', alignItems: 'center' }}>
              <button
                onClick={() => handlePageChange(0)}
                disabled={page === 0}
                className="btn btn-sm"
                style={{ opacity: page === 0 ? 0.5 : 1 }}
              >
                « Первая
              </button>
              <button
                onClick={() => handlePageChange(page - 1)}
                disabled={page === 0}
                className="btn btn-sm"
                style={{ opacity: page === 0 ? 0.5 : 1 }}
              >
                ‹ Предыдущая
              </button>
              <span style={{ padding: '0 1rem' }}>
                Страница {page + 1} из {pagination.totalPages}
              </span>
              <button
                onClick={() => handlePageChange(page + 1)}
                disabled={page >= pagination.totalPages - 1}
                className="btn btn-sm"
                style={{ opacity: page >= pagination.totalPages - 1 ? 0.5 : 1 }}
              >
                Следующая ›
              </button>
              <button
                onClick={() => handlePageChange(pagination.totalPages - 1)}
                disabled={page >= pagination.totalPages - 1}
                className="btn btn-sm"
                style={{ opacity: page >= pagination.totalPages - 1 ? 0.5 : 1 }}
              >
                Последняя »
              </button>
            </div>
          )}
          </>
        )}
      </div>

      {/* Модальное окно импорта */}
      {showImportModal && (
        <div className="modal-overlay" onClick={() => !importing && setShowImportModal(false)}>
          <div className="modal-content" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h3>Импорт записей</h3>
              <button
                onClick={() => setShowImportModal(false)}
                className="btn btn-sm btn-secondary"
                disabled={importing}
              >
                ×
              </button>
            </div>
            <div className="modal-body">
              <div className="form-group">
                <label className="form-label">Формат файла:</label>
                <select
                  className="form-input"
                  value={importFormat}
                  onChange={(e) => setImportFormat(e.target.value as 'csv' | 'json')}
                  disabled={importing}
                >
                  <option value="csv">CSV</option>
                  <option value="json">JSON</option>
                </select>
              </div>
              <div className="form-group">
                <label className="form-label">Выберите файл:</label>
                <div style={{ display: 'flex', gap: '0.5rem', alignItems: 'center' }}>
                  <input
                    ref={fileInputRef}
                    type="file"
                    accept={importFormat === 'csv' ? '.csv' : '.json'}
                    onChange={handleFileSelect}
                    disabled={importing}
                    className="form-input"
                    style={{ flex: 1 }}
                  />
                  {importFormat === 'csv' && (
                    <button
                      type="button"
                      onClick={handleDownloadTemplate}
                      className="btn btn-info"
                      disabled={importing}
                      title="Скачать образец CSV файла"
                    >
                      📥 Образец CSV
                    </button>
                  )}
                </div>
              </div>
              <div className="form-group">
                <label className="form-label">Подсказка по формату CSV:</label>
                <div style={{ fontSize: '0.85rem', color: '#555' }}>
                  <p style={{ marginBottom: '0.25rem' }}>
                    - Первая строка должна содержать заголовки колонок.
                  </p>
                  <p style={{ marginBottom: '0.25rem' }}>
                    - Служебные колонки <code>ID</code> и <code>Статус</code> теперь <b>необязательны</b> — если их нет, будут созданы новые записи
                    с автоматически сгенерированными идентификаторами и статусом по умолчанию.
                  </p>
                  <p style={{ marginBottom: '0.25rem' }}>
                    - Остальные колонки должны совпадать с названиями атрибутов модели.
                  </p>
                  <p style={{ marginBottom: '0.25rem' }}>Пример строки заголовка для этой модели:</p>
                  <pre
                    style={{
                      backgroundColor: '#f5f5f5',
                      padding: '0.5rem',
                      borderRadius: '4px',
                      overflowX: 'auto',
                    }}
                  >
                    {csvExampleHeader}
                  </pre>
                  <p style={{ marginTop: '0.25rem' }}>
                    Удобно использовать экспорт в CSV как образец: можно выгрузить одну-две записи, изменить значения и затем импортировать файл обратно.
                  </p>
                </div>
              </div>
              {importing && (
                <div style={{ textAlign: 'center', padding: '1rem' }}>
                  <div className="loading">Импорт данных...</div>
                </div>
              )}
              {importResult && (
                <div style={{ marginTop: '1rem', padding: '1rem', backgroundColor: importResult.errorCount === 0 ? '#d4edda' : '#f8d7da', borderRadius: '4px' }}>
                  <h4>Результат импорта:</h4>
                  <p>Успешно импортировано: <strong>{importResult.successCount}</strong></p>
                  <p>Ошибок: <strong>{importResult.errorCount}</strong></p>
                  {importResult.errors && importResult.errors.length > 0 && (
                    <div style={{ marginTop: '0.5rem' }}>
                      <strong>Ошибки:</strong>
                      <ul style={{ marginTop: '0.5rem', paddingLeft: '1.5rem' }}>
                        {importResult.errors.slice(0, 10).map((error, index) => (
                          <li key={index} style={{ fontSize: '0.9rem' }}>{error}</li>
                        ))}
                        {importResult.errors.length > 10 && (
                          <li style={{ fontSize: '0.9rem', color: '#666' }}>
                            ... и еще {importResult.errors.length - 10} ошибок
                          </li>
                        )}
                      </ul>
                    </div>
                  )}
                </div>
              )}
            </div>
            <div className="modal-footer">
              <button
                onClick={() => {
                  setShowImportModal(false);
                  setImportResult(null);
                  if (fileInputRef.current) {
                    fileInputRef.current.value = '';
                  }
                }}
                className="btn btn-secondary"
                disabled={importing}
              >
                Закрыть
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Модальное окно сохранения фильтра */}
      {showSaveFilterModal && (
        <div className="modal-overlay" onClick={() => setShowSaveFilterModal(false)}>
          <div className="modal-content" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h3>Сохранить фильтр</h3>
              <button
                onClick={() => setShowSaveFilterModal(false)}
                className="btn btn-sm btn-secondary"
              >
                ×
              </button>
            </div>
            <div className="modal-body">
              <div className="form-group">
                <label className="form-label">Название фильтра *:</label>
                <input
                  type="text"
                  className="form-input"
                  value={saveFilterName}
                  onChange={(e) => setSaveFilterName(e.target.value)}
                  placeholder="Например: Активные клиенты из Москвы"
                />
              </div>
              <div className="form-group">
                <label className="form-label">Описание:</label>
                <textarea
                  className="form-input"
                  value={saveFilterDescription}
                  onChange={(e) => setSaveFilterDescription(e.target.value)}
                  placeholder="Описание фильтра (необязательно)"
                  rows={3}
                />
              </div>
              <div className="form-group">
                <label style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', cursor: 'pointer' }}>
                  <input
                    type="checkbox"
                    checked={saveFilterIsShared}
                    onChange={(e) => setSaveFilterIsShared(e.target.checked)}
                  />
                  <span>Сделать фильтр общим (доступен всем пользователям)</span>
                </label>
              </div>
              <div style={{ marginTop: '1rem', padding: '0.75rem', backgroundColor: '#f0f0f0', borderRadius: '4px', fontSize: '0.9rem' }}>
                <strong>Текущие параметры фильтра:</strong>
                <ul style={{ marginTop: '0.5rem', paddingLeft: '1.5rem' }}>
                  {debouncedSearch && <li>Поиск: "{debouncedSearch}"</li>}
                  {status !== 'active' && <li>Статус: {status === 'deleted' ? 'Удаленные' : 'Все'}</li>}
                  {filters.length > 0 && <li>Фильтры по атрибутам: {filters.length}</li>}
                  {sort !== 'createdAt' && <li>Сортировка: {sort}</li>}
                  {order !== 'desc' && <li>Порядок: {order === 'asc' ? 'По возрастанию' : 'По убыванию'}</li>}
                  {!debouncedSearch && status === 'active' && filters.length === 0 && sort === 'createdAt' && order === 'desc' && (
                    <li style={{ color: '#666' }}>Нет активных фильтров</li>
                  )}
                </ul>
              </div>
            </div>
            <div className="modal-footer">
              <button
                onClick={() => {
                  setShowSaveFilterModal(false);
                  setSaveFilterName('');
                  setSaveFilterDescription('');
                  setSaveFilterIsShared(false);
                }}
                className="btn btn-secondary"
              >
                Отмена
              </button>
              <button
                onClick={handleSaveFilter}
                className="btn btn-primary"
                disabled={!saveFilterName.trim()}
              >
                Сохранить
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}

export default RecordsList;
