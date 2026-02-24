import { useState, useEffect } from 'react';
import { relationshipsApi, modelsApi } from '../services/api';
import { ModelRelationshipRule, RelationshipType, Model, CreateModelRelationshipRuleRequest } from '../types';
import '../styles/ModelRelationshipsTab.css';

interface ModelRelationshipsTabProps {
  modelId: string;
}

function ModelRelationshipsTab({ modelId }: ModelRelationshipsTabProps) {
  const [rules, setRules] = useState<ModelRelationshipRule[]>([]);
  const [relationshipTypes, setRelationshipTypes] = useState<RelationshipType[]>([]);
  const [availableModels, setAvailableModels] = useState<Model[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [showCreateModal, setShowCreateModal] = useState(false);
  const [formData, setFormData] = useState<Partial<CreateModelRelationshipRuleRequest>>({
    sourceModelId: modelId,
    allowed: true,
  });

  useEffect(() => {
    loadData();
  }, [modelId]);

  const loadData = async () => {
    try {
      setLoading(true);
      setError(null);
      const [rulesData, typesData, modelsData] = await Promise.all([
        relationshipsApi.getModelRelationshipRules(modelId),
        relationshipsApi.getRelationshipTypes(true),
        modelsApi.getAll(),
      ]);
      setRules(rulesData);
      setRelationshipTypes(typesData);
      setAvailableModels(modelsData.filter(m => m.id !== modelId));
    } catch (err: any) {
      setError(err.response?.data?.message || 'Ошибка при загрузке данных');
    } finally {
      setLoading(false);
    }
  };

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!formData.targetModelId || !formData.relationshipTypeId) {
      setError('Выберите целевую модель и тип связи');
      return;
    }

    try {
      setLoading(true);
      setError(null);
      const request: CreateModelRelationshipRuleRequest = {
        sourceModelId: modelId,
        targetModelId: formData.targetModelId!,
        relationshipTypeId: formData.relationshipTypeId!,
        allowed: formData.allowed ?? true,
        maxConnections: formData.maxConnections,
        validationRules: formData.validationRules,
      };
      await relationshipsApi.createModelRelationshipRule(request);
      setShowCreateModal(false);
      setFormData({ sourceModelId: modelId, allowed: true });
      loadData();
    } catch (err: any) {
      setError(err.response?.data?.message || 'Ошибка при создании правила');
    } finally {
      setLoading(false);
    }
  };

  const handleDelete = async (ruleId: string) => {
    if (!window.confirm('Удалить это правило связи?')) return;

    try {
      await relationshipsApi.deleteModelRelationshipRule(ruleId);
      loadData();
    } catch (err: any) {
      alert(err.response?.data?.message || 'Ошибка при удалении правила');
    }
  };

  const getModelName = (modelId: string) => {
    return availableModels.find(m => m.id === modelId)?.name || modelId;
  };

  const getRelationshipTypeName = (typeId: string) => {
    return relationshipTypes.find(t => t.id === typeId)?.name || typeId;
  };

  if (loading && rules.length === 0) {
    return <div className="loading">Загрузка связей моделей...</div>;
  }

  return (
    <div className="model-relationships-tab">
      <div className="relationships-header">
        <h3>Связи с другими моделями</h3>
        <button
          className="btn btn-primary"
          onClick={() => setShowCreateModal(true)}
        >
          + Создать связь с моделью
        </button>
      </div>

      {error && <div className="error-banner">{error}</div>}

      <div className="relationships-list">
        {rules.length === 0 ? (
          <div className="empty-state">
            <p>У этой модели пока нет связей с другими моделями.</p>
            <p>Создайте связь, чтобы определить отношения между моделями данных (например, "Продукт" ↔ "Поставщик").</p>
          </div>
        ) : (
          <table className="relationships-table">
            <thead>
              <tr>
                <th>Исходная модель</th>
                <th>Тип связи</th>
                <th>Целевая модель</th>
                <th>Cardinality</th>
                <th>Разрешено</th>
                <th>Макс. связей</th>
                <th>Действия</th>
              </tr>
            </thead>
            <tbody>
              {rules.map((rule) => (
                <tr key={rule.id}>
                  <td>
                    <strong>{rule.sourceModelName || getModelName(rule.sourceModelId)}</strong>
                  </td>
                  <td>
                    <span className="relationship-type-badge">
                      {rule.relationshipTypeName || getRelationshipTypeName(rule.relationshipTypeId)}
                    </span>
                  </td>
                  <td>
                    <strong>{rule.targetModelName || getModelName(rule.targetModelId)}</strong>
                  </td>
                  <td>
                    {relationshipTypes.find(t => t.id === rule.relationshipTypeId)?.cardinality || '-'}
                  </td>
                  <td>
                    <span className={`status-badge ${rule.allowed ? 'status-active' : 'status-inactive'}`}>
                      {rule.allowed ? 'Да' : 'Нет'}
                    </span>
                  </td>
                  <td>
                    {rule.maxConnections || '∞'}
                  </td>
                  <td>
                    <button
                      onClick={() => handleDelete(rule.id)}
                      className="btn btn-sm btn-danger"
                    >
                      Удалить
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>

      {showCreateModal && (
        <div className="modal-overlay" onClick={() => setShowCreateModal(false)}>
          <div className="modal-content" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h2>Создать связь с моделью</h2>
              <button className="modal-close" onClick={() => setShowCreateModal(false)}>×</button>
            </div>

            <form onSubmit={handleCreate} className="create-relationship-form">
              {error && <div className="error-banner">{error}</div>}

              <div className="form-group">
                <label>Исходная модель *</label>
                <input
                  type="text"
                  value={availableModels.find(m => m.id === modelId)?.name || modelId}
                  disabled
                  className="form-input"
                />
                <div className="form-hint">Текущая модель</div>
              </div>

              <div className="form-group">
                <label>Тип связи *</label>
                <select
                  value={formData.relationshipTypeId || ''}
                  onChange={(e) => setFormData({ ...formData, relationshipTypeId: e.target.value })}
                  required
                  className="form-input"
                >
                  <option value="">Выберите тип связи</option>
                  {relationshipTypes.map((type) => (
                    <option key={type.id} value={type.id}>
                      {type.name} ({type.cardinality})
                    </option>
                  ))}
                </select>
                {formData.relationshipTypeId && (
                  <div className="form-hint">
                    {relationshipTypes.find(t => t.id === formData.relationshipTypeId)?.description || 
                     `Cardinality: ${relationshipTypes.find(t => t.id === formData.relationshipTypeId)?.cardinality}`}
                  </div>
                )}
              </div>

              <div className="form-group">
                <label>Целевая модель *</label>
                <select
                  value={formData.targetModelId || ''}
                  onChange={(e) => setFormData({ ...formData, targetModelId: e.target.value })}
                  required
                  className="form-input"
                >
                  <option value="">Выберите модель</option>
                  {availableModels.map((model) => (
                    <option key={model.id} value={model.id}>
                      {model.name}
                    </option>
                  ))}
                </select>
              </div>

              <div className="form-group">
                <label>
                  <input
                    type="checkbox"
                    checked={formData.allowed ?? true}
                    onChange={(e) => setFormData({ ...formData, allowed: e.target.checked })}
                  />
                  {' '}Разрешено
                </label>
              </div>

              <div className="form-group">
                <label>Максимальное количество связей (необязательно)</label>
                <input
                  type="number"
                  min="1"
                  value={formData.maxConnections || ''}
                  onChange={(e) => setFormData({ 
                    ...formData, 
                    maxConnections: e.target.value ? parseInt(e.target.value) : undefined 
                  })}
                  className="form-input"
                  placeholder="Оставьте пустым для неограниченного количества"
                />
              </div>

              <div className="form-actions">
                <button type="button" onClick={() => setShowCreateModal(false)} className="btn btn-secondary">
                  Отмена
                </button>
                <button type="submit" className="btn btn-primary" disabled={loading}>
                  {loading ? 'Создание...' : 'Создать связь'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}

export default ModelRelationshipsTab;
