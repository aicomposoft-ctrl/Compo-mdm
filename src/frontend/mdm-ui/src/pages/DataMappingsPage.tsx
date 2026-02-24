import { useState, useEffect } from 'react';
import { Link, useParams } from 'react-router-dom';
import { dataMappingsApi, dataSourcesApi, modelsApi } from '../services/api';
import { DataMapping, CreateDataMappingRequest, UpdateDataMappingRequest, MappingRule, PagedResponse, DataSource, Model } from '../types';

function DataMappingsPage() {
  const { dataSourceId, modelId } = useParams<{ dataSourceId?: string; modelId?: string }>();
  const [mappings, setMappings] = useState<DataMapping[]>([]);
  const [dataSources, setDataSources] = useState<DataSource[]>([]);
  const [models, setModels] = useState<Model[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [page, setPage] = useState(0);
  const [pagination, setPagination] = useState<any>(null);
  const [search, setSearch] = useState('');
  const [showCreateModal, setShowCreateModal] = useState(false);
  const [showEditModal, setShowEditModal] = useState(false);
  const [selectedMapping, setSelectedMapping] = useState<DataMapping | null>(null);
  const [showExecutionsModal, setShowExecutionsModal] = useState(false);

  const [formData, setFormData] = useState<CreateDataMappingRequest>({
    dataSourceId: dataSourceId || '',
    modelId: modelId || '',
    name: '',
    description: '',
    isActive: true,
    mappingRules: [],
  });

  useEffect(() => {
    loadDataSources();
    loadModels();
    loadMappings();
  }, [page, search, dataSourceId, modelId]);

  const loadDataSources = async () => {
    try {
      const response = await dataSourcesApi.getAll(0, 100);
      setDataSources(response.content);
    } catch (err) {
      console.error('Error loading data sources:', err);
    }
  };

  const loadModels = async () => {
    try {
      const modelsList = await modelsApi.getAll();
      setModels(modelsList);
    } catch (err) {
      console.error('Error loading models:', err);
    }
  };

  const loadMappings = async () => {
    setLoading(true);
    setError(null);
    try {
      let response: PagedResponse<DataMapping>;
      
      if (dataSourceId) {
        const mappingsList = await dataMappingsApi.getByDataSource(dataSourceId);
        response = {
          content: mappingsList,
          page: { number: 0, size: mappingsList.length, totalElements: mappingsList.length, totalPages: 1 },
        };
      } else if (modelId) {
        const mappingsList = await dataMappingsApi.getByModel(modelId);
        response = {
          content: mappingsList,
          page: { number: 0, size: mappingsList.length, totalElements: mappingsList.length, totalPages: 1 },
        };
      } else {
        response = await dataMappingsApi.getAll(page, 20, search || undefined);
      }
      
      setMappings(response.content);
      setPagination(response.page);
    } catch (err: any) {
      const errorMessage = err.response?.data?.message || 
                          err.response?.data?.error || 
                          'Ошибка при загрузке маппингов';
      setError(errorMessage);
      console.error('Error loading mappings:', err);
    } finally {
      setLoading(false);
    }
  };

  const handleCreate = async () => {
    if (!formData.dataSourceId || !formData.modelId || !formData.name || formData.mappingRules.length === 0) {
      alert('Заполните все обязательные поля и добавьте хотя бы одно правило маппинга');
      return;
    }

    try {
      await dataMappingsApi.create(formData);
      setShowCreateModal(false);
      setFormData({
        dataSourceId: dataSourceId || '',
        modelId: modelId || '',
        name: '',
        description: '',
        isActive: true,
        mappingRules: [],
      });
      await loadMappings();
    } catch (err: any) {
      const errorMessage = err.response?.data?.message || 
                          err.response?.data?.error || 
                          'Ошибка при создании маппинга';
      alert(errorMessage);
      console.error('Error creating mapping:', err);
    }
  };

  const handleUpdate = async () => {
    if (!selectedMapping) return;
    
    try {
      const updateRequest: UpdateDataMappingRequest = {
        name: formData.name,
        description: formData.description,
        isActive: formData.isActive,
        mappingRules: formData.mappingRules,
      };
      
      await dataMappingsApi.update(selectedMapping.id, updateRequest);
      setShowEditModal(false);
      setSelectedMapping(null);
      await loadMappings();
    } catch (err: any) {
      const errorMessage = err.response?.data?.message || 
                          err.response?.data?.error || 
                          'Ошибка при обновлении маппинга';
      alert(errorMessage);
      console.error('Error updating mapping:', err);
    }
  };

  const handleDelete = async (id: string) => {
    if (!window.confirm('Вы уверены, что хотите удалить этот маппинг?')) {
      return;
    }

    try {
      await dataMappingsApi.delete(id);
      await loadMappings();
    } catch (err: any) {
      const errorMessage = err.response?.data?.message || 
                          err.response?.data?.error || 
                          'Ошибка при удалении маппинга';
      alert(errorMessage);
      console.error('Error deleting mapping:', err);
    }
  };

  const openEditModal = (mapping: DataMapping) => {
    setSelectedMapping(mapping);
    setFormData({
      dataSourceId: mapping.dataSourceId,
      modelId: mapping.modelId,
      name: mapping.name,
      description: mapping.description || '',
      isActive: mapping.isActive,
      mappingRules: mapping.mappingRules || [],
    });
    setShowEditModal(true);
  };

  const addMappingRule = () => {
    setFormData({
      ...formData,
      mappingRules: [
        ...formData.mappingRules,
        { sourceField: '', targetAttribute: '' }
      ],
    });
  };

  const removeMappingRule = (index: number) => {
    setFormData({
      ...formData,
      mappingRules: formData.mappingRules.filter((_, i) => i !== index),
    });
  };

  const updateMappingRule = (index: number, field: keyof MappingRule, value: string) => {
    const updatedRules = [...formData.mappingRules];
    updatedRules[index] = { ...updatedRules[index], [field]: value };
    setFormData({ ...formData, mappingRules: updatedRules });
  };

  if (loading && mappings.length === 0) {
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
            <h2 className="card-title">Маппинг и трансформация данных</h2>
            <p className="card-subtitle">Правила преобразования данных из источников в модели</p>
          </div>
          <button
            onClick={() => setShowCreateModal(true)}
            className="btn btn-primary"
          >
            + Создать маппинг
          </button>
        </div>

        {error && (
          <div style={{ padding: '1rem', background: '#f8d7da', color: '#721c24', borderRadius: '4px', margin: '1rem' }}>
            {error}
          </div>
        )}

        {/* Фильтры */}
        {!dataSourceId && !modelId && (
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
                    loadMappings();
                  }}
                  onKeyPress={(e) => {
                    if (e.key === 'Enter') {
                      setPage(0);
                      loadMappings();
                    }
                  }}
                />
              </div>
            </div>
          </div>
        )}

        {/* Таблица */}
        {mappings.length === 0 ? (
          <div style={{ padding: '2rem', textAlign: 'center' }}>
            <p>Маппинги не найдены</p>
          </div>
        ) : (
          <>
            <div style={{ overflowX: 'auto' }}>
              <table style={{ width: '100%', borderCollapse: 'collapse', background: 'white' }}>
                <thead>
                  <tr style={{ background: '#f8f9fa', borderBottom: '2px solid #dee2e6' }}>
                    <th style={{ padding: '0.75rem', textAlign: 'left' }}>Название</th>
                    <th style={{ padding: '0.75rem', textAlign: 'left' }}>Источник данных</th>
                    <th style={{ padding: '0.75rem', textAlign: 'left' }}>Модель</th>
                    <th style={{ padding: '0.75rem', textAlign: 'left' }}>Правил</th>
                    <th style={{ padding: '0.75rem', textAlign: 'left' }}>Статус</th>
                    <th style={{ padding: '0.75rem', textAlign: 'left' }}>Создано</th>
                    <th style={{ padding: '0.75rem', textAlign: 'left' }}>Действия</th>
                  </tr>
                </thead>
                <tbody>
                  {mappings.map((mapping) => (
                    <tr key={mapping.id} style={{ borderBottom: '1px solid #dee2e6' }}>
                      <td style={{ padding: '0.75rem' }}>
                        <div>
                          <strong>{mapping.name}</strong>
                          {mapping.description && (
                            <div style={{ fontSize: '0.875rem', color: '#6c757d', marginTop: '0.25rem' }}>
                              {mapping.description}
                            </div>
                          )}
                        </div>
                      </td>
                      <td style={{ padding: '0.75rem' }}>
                        <Link to={`/data-sources/${mapping.dataSourceId}/raw-data`} className="btn btn-sm btn-link">
                          {mapping.dataSourceName}
                        </Link>
                      </td>
                      <td style={{ padding: '0.75rem' }}>
                        <Link to={`/models/${mapping.modelId}`} className="btn btn-sm btn-link">
                          {mapping.modelName}
                        </Link>
                      </td>
                      <td style={{ padding: '0.75rem' }}>
                        {mapping.mappingRules?.length || 0}
                      </td>
                      <td style={{ padding: '0.75rem' }}>
                        <span
                          style={{
                            padding: '0.25rem 0.5rem',
                            borderRadius: '4px',
                            background: mapping.isActive ? '#28a745' : '#6c757d',
                            color: 'white',
                            fontWeight: 'bold',
                            fontSize: '0.875rem',
                          }}
                        >
                          {mapping.isActive ? 'Активен' : 'Неактивен'}
                        </span>
                      </td>
                      <td style={{ padding: '0.75rem' }}>
                        {new Date(mapping.createdAt).toLocaleDateString('ru-RU')}
                      </td>
                      <td style={{ padding: '0.75rem' }}>
                        <div style={{ display: 'flex', gap: '0.5rem' }}>
                          <button
                            onClick={() => setShowExecutionsModal(true)}
                            className="btn btn-sm btn-link"
                          >
                            История
                          </button>
                          <button
                            onClick={() => openEditModal(mapping)}
                            className="btn btn-sm btn-link"
                          >
                            Редактировать
                          </button>
                          <button
                            onClick={() => handleDelete(mapping.id)}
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
          <div className="modal-content modal-large" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h3>Создать маппинг данных</h3>
              <button onClick={() => setShowCreateModal(false)} className="btn btn-sm btn-secondary">×</button>
            </div>
            <div className="modal-body">
              <div style={{ marginBottom: '1rem' }}>
                <label style={{ display: 'block', marginBottom: '0.5rem', fontWeight: 'bold' }}>Источник данных *</label>
                <select
                  className="form-input"
                  value={formData.dataSourceId}
                  onChange={(e) => setFormData({ ...formData, dataSourceId: e.target.value })}
                  disabled={!!dataSourceId}
                >
                  <option value="">Выберите источник данных</option>
                  {dataSources.map(ds => (
                    <option key={ds.id} value={ds.id}>{ds.name}</option>
                  ))}
                </select>
              </div>
              <div style={{ marginBottom: '1rem' }}>
                <label style={{ display: 'block', marginBottom: '0.5rem', fontWeight: 'bold' }}>Модель *</label>
                <select
                  className="form-input"
                  value={formData.modelId}
                  onChange={(e) => setFormData({ ...formData, modelId: e.target.value })}
                  disabled={!!modelId}
                >
                  <option value="">Выберите модель</option>
                  {models.map(model => (
                    <option key={model.id} value={model.id}>{model.name}</option>
                  ))}
                </select>
              </div>
              <div style={{ marginBottom: '1rem' }}>
                <label style={{ display: 'block', marginBottom: '0.5rem', fontWeight: 'bold' }}>Название *</label>
                <input
                  type="text"
                  className="form-input"
                  value={formData.name}
                  onChange={(e) => setFormData({ ...formData, name: e.target.value })}
                  placeholder="Название маппинга"
                />
              </div>
              <div style={{ marginBottom: '1rem' }}>
                <label style={{ display: 'block', marginBottom: '0.5rem', fontWeight: 'bold' }}>Описание</label>
                <textarea
                  className="form-input"
                  value={formData.description}
                  onChange={(e) => setFormData({ ...formData, description: e.target.value })}
                  placeholder="Описание маппинга"
                  rows={3}
                />
              </div>
              <div style={{ marginBottom: '1rem' }}>
                <label style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
                  <input
                    type="checkbox"
                    checked={formData.isActive}
                    onChange={(e) => setFormData({ ...formData, isActive: e.target.checked })}
                  />
                  <span>Активен</span>
                </label>
              </div>
              <div style={{ marginBottom: '1rem' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '0.5rem' }}>
                  <label style={{ fontWeight: 'bold' }}>Правила маппинга *</label>
                  <button onClick={addMappingRule} className="btn btn-sm btn-primary">+ Добавить правило</button>
                </div>
                {formData.mappingRules.map((rule, index) => (
                  <div key={index} style={{ 
                    display: 'flex', 
                    gap: '0.5rem', 
                    marginBottom: '0.5rem',
                    padding: '0.75rem',
                    background: '#f5f5f5',
                    borderRadius: '4px'
                  }}>
                    <input
                      type="text"
                      className="form-input"
                      placeholder="Поле источника"
                      value={rule.sourceField}
                      onChange={(e) => updateMappingRule(index, 'sourceField', e.target.value)}
                      style={{ flex: 1 }}
                    />
                    <span style={{ alignSelf: 'center' }}>→</span>
                    <input
                      type="text"
                      className="form-input"
                      placeholder="Атрибут модели"
                      value={rule.targetAttribute}
                      onChange={(e) => updateMappingRule(index, 'targetAttribute', e.target.value)}
                      style={{ flex: 1 }}
                    />
                    <button
                      onClick={() => removeMappingRule(index)}
                      className="btn btn-sm"
                      style={{ background: '#dc3545', color: 'white' }}
                    >
                      ×
                    </button>
                  </div>
                ))}
                {formData.mappingRules.length === 0 && (
                  <div style={{ padding: '1rem', textAlign: 'center', color: '#6c757d' }}>
                    Нет правил маппинга. Добавьте хотя бы одно правило.
                  </div>
                )}
              </div>
            </div>
            <div className="modal-footer">
              <button onClick={() => setShowCreateModal(false)} className="btn btn-secondary">Отмена</button>
              <button 
                onClick={handleCreate} 
                className="btn btn-primary" 
                disabled={!formData.dataSourceId || !formData.modelId || !formData.name || formData.mappingRules.length === 0}
              >
                Создать
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Модальное окно редактирования */}
      {showEditModal && selectedMapping && (
        <div className="modal-overlay" onClick={() => setShowEditModal(false)}>
          <div className="modal-content modal-large" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h3>Редактировать маппинг данных</h3>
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
                <label style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
                  <input
                    type="checkbox"
                    checked={formData.isActive}
                    onChange={(e) => setFormData({ ...formData, isActive: e.target.checked })}
                  />
                  <span>Активен</span>
                </label>
              </div>
              <div style={{ marginBottom: '1rem' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '0.5rem' }}>
                  <label style={{ fontWeight: 'bold' }}>Правила маппинга *</label>
                  <button onClick={addMappingRule} className="btn btn-sm btn-primary">+ Добавить правило</button>
                </div>
                {formData.mappingRules.map((rule, index) => (
                  <div key={index} style={{ 
                    display: 'flex', 
                    gap: '0.5rem', 
                    marginBottom: '0.5rem',
                    padding: '0.75rem',
                    background: '#f5f5f5',
                    borderRadius: '4px'
                  }}>
                    <input
                      type="text"
                      className="form-input"
                      placeholder="Поле источника"
                      value={rule.sourceField}
                      onChange={(e) => updateMappingRule(index, 'sourceField', e.target.value)}
                      style={{ flex: 1 }}
                    />
                    <span style={{ alignSelf: 'center' }}>→</span>
                    <input
                      type="text"
                      className="form-input"
                      placeholder="Атрибут модели"
                      value={rule.targetAttribute}
                      onChange={(e) => updateMappingRule(index, 'targetAttribute', e.target.value)}
                      style={{ flex: 1 }}
                    />
                    <button
                      onClick={() => removeMappingRule(index)}
                      className="btn btn-sm"
                      style={{ background: '#dc3545', color: 'white' }}
                    >
                      ×
                    </button>
                  </div>
                ))}
              </div>
            </div>
            <div className="modal-footer">
              <button onClick={() => setShowEditModal(false)} className="btn btn-secondary">Отмена</button>
              <button 
                onClick={handleUpdate} 
                className="btn btn-primary" 
                disabled={!formData.name || formData.mappingRules.length === 0}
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

export default DataMappingsPage;
