import { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { dataSourcesApi } from '../services/api';
import { DataSource, DataSourceType, DataSourceStatus, CreateDataSourceRequest, UpdateDataSourceRequest, PagedResponse } from '../types';

const SOURCE_TYPE_LABELS: { [key in DataSourceType]: string } = {
  FILE: 'Файл',
  DATABASE: 'База данных',
  API: 'API',
  STREAM: 'Поток',
};

const STATUS_LABELS: { [key in DataSourceStatus]: string } = {
  INACTIVE: 'Неактивен',
  ACTIVE: 'Активен',
  ERROR: 'Ошибка',
  PAUSED: 'Приостановлен',
};

const STATUS_COLORS: { [key in DataSourceStatus]: string } = {
  INACTIVE: '#6c757d',
  ACTIVE: '#28a745',
  ERROR: '#dc3545',
  PAUSED: '#ffc107',
};

function DataSourcesPage() {
  const [dataSources, setDataSources] = useState<DataSource[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [page, setPage] = useState(0);
  const [pagination, setPagination] = useState<any>(null);
  const [search, setSearch] = useState('');
  const [showCreateModal, setShowCreateModal] = useState(false);
  const [showEditModal, setShowEditModal] = useState(false);
  const [selectedDataSource, setSelectedDataSource] = useState<DataSource | null>(null);
  const [statusFilter, setStatusFilter] = useState<DataSourceStatus | ''>('');
  const [typeFilter, setTypeFilter] = useState<DataSourceType | ''>('');

  const [formData, setFormData] = useState<CreateDataSourceRequest>({
    name: '',
    description: '',
    sourceType: 'FILE',
    connectionConfig: {},
    metadata: {},
    syncSchedule: '',
  });

  useEffect(() => {
    loadDataSources();
  }, [page, search, statusFilter, typeFilter]);

  const loadDataSources = async () => {
    setLoading(true);
    setError(null);
    try {
      let response: PagedResponse<DataSource>;
      
      if (statusFilter) {
        const sources = await dataSourcesApi.getByStatus(statusFilter);
        response = {
          content: sources,
          page: { number: 0, size: sources.length, totalElements: sources.length, totalPages: 1 },
        };
      } else if (typeFilter) {
        const sources = await dataSourcesApi.getByType(typeFilter);
        response = {
          content: sources,
          page: { number: 0, size: sources.length, totalElements: sources.length, totalPages: 1 },
        };
      } else {
        response = await dataSourcesApi.getAll(page, 20, search || undefined);
      }
      
      setDataSources(response.content);
      setPagination(response.page);
    } catch (err: any) {
      const errorMessage = err.response?.data?.message || 
                          err.response?.data?.error || 
                          'Ошибка при загрузке источников данных';
      setError(errorMessage);
      console.error('Error loading data sources:', err);
    } finally {
      setLoading(false);
    }
  };

  const handleCreate = async () => {
    try {
      await dataSourcesApi.create(formData);
      setShowCreateModal(false);
      setFormData({
        name: '',
        description: '',
        sourceType: 'FILE',
        connectionConfig: {},
        metadata: {},
        syncSchedule: '',
      });
      await loadDataSources();
    } catch (err: any) {
      const errorMessage = err.response?.data?.message || 
                          err.response?.data?.error || 
                          'Ошибка при создании источника данных';
      alert(errorMessage);
      console.error('Error creating data source:', err);
    }
  };

  const handleUpdate = async () => {
    if (!selectedDataSource) return;
    
    try {
      const updateRequest: UpdateDataSourceRequest = {
        name: formData.name,
        description: formData.description,
        sourceType: formData.sourceType,
        connectionConfig: formData.connectionConfig,
        metadata: formData.metadata,
        syncSchedule: formData.syncSchedule,
      };
      
      await dataSourcesApi.update(selectedDataSource.id, updateRequest);
      setShowEditModal(false);
      setSelectedDataSource(null);
      await loadDataSources();
    } catch (err: any) {
      const errorMessage = err.response?.data?.message || 
                          err.response?.data?.error || 
                          'Ошибка при обновлении источника данных';
      alert(errorMessage);
      console.error('Error updating data source:', err);
    }
  };

  const handleDelete = async (id: string) => {
    if (!window.confirm('Вы уверены, что хотите удалить этот источник данных?')) {
      return;
    }

    try {
      await dataSourcesApi.delete(id);
      await loadDataSources();
    } catch (err: any) {
      const errorMessage = err.response?.data?.message || 
                          err.response?.data?.error || 
                          'Ошибка при удалении источника данных';
      alert(errorMessage);
      console.error('Error deleting data source:', err);
    }
  };

  const handleStatusChange = async (id: string, status: DataSourceStatus) => {
    try {
      await dataSourcesApi.updateStatus(id, status);
      await loadDataSources();
    } catch (err: any) {
      const errorMessage = err.response?.data?.message || 
                          err.response?.data?.error || 
                          'Ошибка при изменении статуса';
      alert(errorMessage);
      console.error('Error updating status:', err);
    }
  };

  const openEditModal = (dataSource: DataSource) => {
    setSelectedDataSource(dataSource);
    setFormData({
      name: dataSource.name,
      description: dataSource.description || '',
      sourceType: dataSource.sourceType,
      connectionConfig: dataSource.connectionConfig || {},
      metadata: dataSource.metadata || {},
      syncSchedule: dataSource.syncSchedule || '',
    });
    setShowEditModal(true);
  };

  const formatDate = (dateString?: string) => {
    if (!dateString) return '-';
    return new Date(dateString).toLocaleString('ru-RU');
  };

  if (loading && dataSources.length === 0) {
    return (
      <div style={{ padding: '2rem' }}>
        <div className="loading">Загрузка...</div>
      </div>
    );
  }

  return (
    <div style={{ padding: '2rem' }}>
      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Источники данных</h2>
            <p className="card-subtitle">Управление источниками данных для импорта и синхронизации</p>
          </div>
          <button
            onClick={() => setShowCreateModal(true)}
            className="btn btn-primary"
          >
            + Создать источник
          </button>
        </div>

        {error && (
          <div style={{ padding: '1rem', background: '#f8d7da', color: '#721c24', borderRadius: '4px', margin: '1rem' }}>
            {error}
          </div>
        )}

        {/* Фильтры */}
        <div style={{ padding: '1rem', background: '#f5f5f5', borderRadius: '4px', marginBottom: '1rem' }}>
          <div style={{ display: 'flex', gap: '1rem', flexWrap: 'wrap', alignItems: 'center' }}>
            <div style={{ flex: 1, minWidth: '200px' }}>
              <input
                type="text"
                className="form-input"
                placeholder="Поиск по названию или описанию..."
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                onBlur={() => {
                  setPage(0);
                  loadDataSources();
                }}
                onKeyPress={(e) => {
                  if (e.key === 'Enter') {
                    setPage(0);
                    loadDataSources();
                  }
                }}
              />
            </div>
            <div>
              <select
                className="form-input"
                value={statusFilter}
                onChange={(e) => {
                  setStatusFilter(e.target.value as DataSourceStatus || '');
                  setPage(0);
                }}
              >
                <option value="">Все статусы</option>
                {(Object.keys(STATUS_LABELS) as DataSourceStatus[]).map(status => (
                  <option key={status} value={status}>{STATUS_LABELS[status]}</option>
                ))}
              </select>
            </div>
            <div>
              <select
                className="form-input"
                value={typeFilter}
                onChange={(e) => {
                  setTypeFilter(e.target.value as DataSourceType || '');
                  setPage(0);
                }}
              >
                <option value="">Все типы</option>
                {(Object.keys(SOURCE_TYPE_LABELS) as DataSourceType[]).map(type => (
                  <option key={type} value={type}>{SOURCE_TYPE_LABELS[type]}</option>
                ))}
              </select>
            </div>
          </div>
        </div>

        {/* Таблица */}
        {dataSources.length === 0 ? (
          <div style={{ padding: '2rem', textAlign: 'center' }}>
            <p>Источники данных не найдены</p>
          </div>
        ) : (
          <>
            <div style={{ overflowX: 'auto' }}>
              <table style={{ width: '100%', borderCollapse: 'collapse', background: 'white' }}>
                <thead>
                  <tr style={{ background: '#f8f9fa', borderBottom: '2px solid #dee2e6' }}>
                    <th style={{ padding: '0.75rem', textAlign: 'left' }}>Название</th>
                    <th style={{ padding: '0.75rem', textAlign: 'left' }}>Тип</th>
                    <th style={{ padding: '0.75rem', textAlign: 'left' }}>Статус</th>
                    <th style={{ padding: '0.75rem', textAlign: 'left' }}>Последняя синхронизация</th>
                    <th style={{ padding: '0.75rem', textAlign: 'left' }}>Расписание</th>
                    <th style={{ padding: '0.75rem', textAlign: 'left' }}>Создано</th>
                    <th style={{ padding: '0.75rem', textAlign: 'left' }}>Действия</th>
                  </tr>
                </thead>
                <tbody>
                  {dataSources.map((ds) => (
                    <tr key={ds.id} style={{ borderBottom: '1px solid #dee2e6' }}>
                      <td style={{ padding: '0.75rem' }}>
                        <div>
                          <strong>{ds.name}</strong>
                          {ds.description && (
                            <div style={{ fontSize: '0.875rem', color: '#6c757d', marginTop: '0.25rem' }}>
                              {ds.description}
                            </div>
                          )}
                        </div>
                      </td>
                      <td style={{ padding: '0.75rem' }}>
                        <span style={{ padding: '0.25rem 0.5rem', background: '#e7f3ff', borderRadius: '4px', fontSize: '0.875rem' }}>
                          {SOURCE_TYPE_LABELS[ds.sourceType]}
                        </span>
                      </td>
                      <td style={{ padding: '0.75rem' }}>
                        <select
                          value={ds.status}
                          onChange={(e) => handleStatusChange(ds.id, e.target.value as DataSourceStatus)}
                          style={{
                            padding: '0.25rem 0.5rem',
                            borderRadius: '4px',
                            border: '1px solid #dee2e6',
                            background: STATUS_COLORS[ds.status],
                            color: 'white',
                            fontWeight: 'bold',
                            fontSize: '0.875rem',
                            cursor: 'pointer',
                          }}
                        >
                          {(Object.keys(STATUS_LABELS) as DataSourceStatus[]).map(status => (
                            <option key={status} value={status} style={{ background: 'white', color: 'black' }}>
                              {STATUS_LABELS[status]}
                            </option>
                          ))}
                        </select>
                      </td>
                      <td style={{ padding: '0.75rem' }}>{formatDate(ds.lastSyncAt)}</td>
                      <td style={{ padding: '0.75rem' }}>
                        {ds.syncSchedule ? (
                          <code style={{ fontSize: '0.875rem', background: '#f5f5f5', padding: '0.25rem 0.5rem', borderRadius: '4px' }}>
                            {ds.syncSchedule}
                          </code>
                        ) : (
                          '-'
                        )}
                      </td>
                      <td style={{ padding: '0.75rem' }}>{formatDate(ds.createdAt)}</td>
                      <td style={{ padding: '0.75rem' }}>
                        <div style={{ display: 'flex', gap: '0.5rem', flexWrap: 'wrap' }}>
                          <Link
                            to={`/data-sources/${ds.id}/raw-data`}
                            className="btn btn-sm btn-link"
                          >
                            Необработанные данные
                          </Link>
                          <Link
                            to={`/data-sources/${ds.id}/mappings`}
                            className="btn btn-sm btn-link"
                          >
                            Маппинги
                          </Link>
                          <button
                            onClick={() => openEditModal(ds)}
                            className="btn btn-sm btn-link"
                          >
                            Редактировать
                          </button>
                          <button
                            onClick={() => handleDelete(ds.id)}
                            className="btn btn-sm btn-link"
                            style={{ color: '#dc3545' }}
                          >
                            Удалить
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
              <div style={{ marginTop: '1rem', display: 'flex', justifyContent: 'center', gap: '0.5rem', alignItems: 'center' }}>
                <button
                  onClick={() => setPage(0)}
                  disabled={page === 0}
                  className="btn btn-sm"
                  style={{ opacity: page === 0 ? 0.5 : 1 }}
                >
                  « Первая
                </button>
                <button
                  onClick={() => setPage(page - 1)}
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
                  onClick={() => setPage(page + 1)}
                  disabled={page >= pagination.totalPages - 1}
                  className="btn btn-sm"
                  style={{ opacity: page >= pagination.totalPages - 1 ? 0.5 : 1 }}
                >
                  Следующая ›
                </button>
                <button
                  onClick={() => setPage(pagination.totalPages - 1)}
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

      {/* Модальное окно создания */}
      {showCreateModal && (
        <div className="modal-overlay" onClick={() => setShowCreateModal(false)}>
          <div className="modal-content" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h3>Создать источник данных</h3>
              <button onClick={() => setShowCreateModal(false)} className="btn btn-sm btn-secondary">×</button>
            </div>
            <div className="modal-body">
              <div style={{ marginBottom: '1rem' }}>
                <label style={{ display: 'block', marginBottom: '0.5rem', fontWeight: 'bold' }}>Название *</label>
                <input
                  type="text"
                  className="form-input"
                  value={formData.name}
                  onChange={(e) => setFormData({ ...formData, name: e.target.value })}
                  placeholder="Название источника данных"
                />
              </div>
              <div style={{ marginBottom: '1rem' }}>
                <label style={{ display: 'block', marginBottom: '0.5rem', fontWeight: 'bold' }}>Описание</label>
                <textarea
                  className="form-input"
                  value={formData.description}
                  onChange={(e) => setFormData({ ...formData, description: e.target.value })}
                  placeholder="Описание источника данных"
                  rows={3}
                />
              </div>
              <div style={{ marginBottom: '1rem' }}>
                <label style={{ display: 'block', marginBottom: '0.5rem', fontWeight: 'bold' }}>Тип источника *</label>
                <select
                  className="form-input"
                  value={formData.sourceType}
                  onChange={(e) => setFormData({ ...formData, sourceType: e.target.value as DataSourceType })}
                >
                  {(Object.keys(SOURCE_TYPE_LABELS) as DataSourceType[]).map(type => (
                    <option key={type} value={type}>{SOURCE_TYPE_LABELS[type]}</option>
                  ))}
                </select>
              </div>
              <div style={{ marginBottom: '1rem' }}>
                <label style={{ display: 'block', marginBottom: '0.5rem', fontWeight: 'bold' }}>Расписание (Cron)</label>
                <input
                  type="text"
                  className="form-input"
                  value={formData.syncSchedule}
                  onChange={(e) => setFormData({ ...formData, syncSchedule: e.target.value })}
                  placeholder="0 0 * * * (ежедневно в полночь)"
                />
              </div>
            </div>
            <div className="modal-footer">
              <button onClick={() => setShowCreateModal(false)} className="btn btn-secondary">Отмена</button>
              <button onClick={handleCreate} className="btn btn-primary" disabled={!formData.name || !formData.sourceType}>
                Создать
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Модальное окно редактирования */}
      {showEditModal && selectedDataSource && (
        <div className="modal-overlay" onClick={() => setShowEditModal(false)}>
          <div className="modal-content" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h3>Редактировать источник данных</h3>
              <button onClick={() => setShowEditModal(false)} className="btn btn-sm btn-secondary">×</button>
            </div>
            <div className="modal-body">
              <div style={{ marginBottom: '1rem' }}>
                <label style={{ display: 'block', marginBottom: '0.5rem', fontWeight: 'bold' }}>Название *</label>
                <input
                  type="text"
                  className="form-input"
                  value={formData.name}
                  onChange={(e) => setFormData({ ...formData, name: e.target.value })}
                />
              </div>
              <div style={{ marginBottom: '1rem' }}>
                <label style={{ display: 'block', marginBottom: '0.5rem', fontWeight: 'bold' }}>Описание</label>
                <textarea
                  className="form-input"
                  value={formData.description}
                  onChange={(e) => setFormData({ ...formData, description: e.target.value })}
                  rows={3}
                />
              </div>
              <div style={{ marginBottom: '1rem' }}>
                <label style={{ display: 'block', marginBottom: '0.5rem', fontWeight: 'bold' }}>Тип источника *</label>
                <select
                  className="form-input"
                  value={formData.sourceType}
                  onChange={(e) => setFormData({ ...formData, sourceType: e.target.value as DataSourceType })}
                >
                  {(Object.keys(SOURCE_TYPE_LABELS) as DataSourceType[]).map(type => (
                    <option key={type} value={type}>{SOURCE_TYPE_LABELS[type]}</option>
                  ))}
                </select>
              </div>
              <div style={{ marginBottom: '1rem' }}>
                <label style={{ display: 'block', marginBottom: '0.5rem', fontWeight: 'bold' }}>Расписание (Cron)</label>
                <input
                  type="text"
                  className="form-input"
                  value={formData.syncSchedule}
                  onChange={(e) => setFormData({ ...formData, syncSchedule: e.target.value })}
                />
              </div>
            </div>
            <div className="modal-footer">
              <button onClick={() => setShowEditModal(false)} className="btn btn-secondary">Отмена</button>
              <button onClick={handleUpdate} className="btn btn-primary" disabled={!formData.name || !formData.sourceType}>
                Сохранить
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}

export default DataSourcesPage;
