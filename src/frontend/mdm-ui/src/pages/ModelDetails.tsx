import { useState, useEffect } from 'react';
import { useParams, Link, useNavigate } from 'react-router-dom';
import { modelsApi, taxonomiesApi } from '../services/api';
import { Model, Taxonomy } from '../types';
import ModelRelationshipsTab from '../components/ModelRelationshipsTab';
import '../styles/ModelDetails.css';

function ModelDetails() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const [model, setModel] = useState<Model | null>(null);
  const [taxonomies, setTaxonomies] = useState<Taxonomy[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (id) {
      loadModel(id);
    }
  }, [id]);

  const loadModel = async (modelId: string) => {
    try {
      setLoading(true);
      setError(null);
      const [modelData, taxonomiesData] = await Promise.all([
        modelsApi.getById(modelId),
        taxonomiesApi.getByModelId(modelId).catch(() => []), // Игнорируем ошибки для таксономий
      ]);
      setModel(modelData);
      setTaxonomies(taxonomiesData);
    } catch (err: any) {
      setError(err.response?.data?.message || 'Ошибка при загрузке модели');
      console.error('Error loading model:', err);
    } finally {
      setLoading(false);
    }
  };

  if (loading) {
    return <div className="loading">Загрузка модели...</div>;
  }

  if (error || !model) {
    return (
      <div>
        <div className="error">{error || 'Модель не найдена'}</div>
        <Link to="/" className="btn btn-primary">
          Вернуться к списку
        </Link>
      </div>
    );
  }

  return (
    <div className="model-details">
      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">{model.name}</h2>
            {model.description && (
              <p style={{ marginTop: '0.5rem', color: '#7f8c8d' }}>
                {model.description}
              </p>
            )}
          </div>
          <Link to="/" className="btn btn-secondary">
            ← Назад к списку
          </Link>
        </div>

        <div className="model-info">
          <div className="info-item">
            <strong>ID:</strong> {model.id}
          </div>
          <div className="info-item">
            <strong>Версия:</strong> {model.version}
          </div>
          <div className="info-item">
            <strong>Дата создания:</strong>{' '}
            {model.createdAt
              ? new Date(model.createdAt).toLocaleString('ru-RU')
              : '-'}
          </div>
          {model.tenantId && (
            <div className="info-item">
              <strong>Tenant ID:</strong> {model.tenantId}
            </div>
          )}
        </div>

        <div className="model-actions">
          <button
            onClick={() => navigate(`/models/${model.id}/edit`)}
            className="btn btn-secondary"
            style={{ marginRight: '1rem' }}
          >
            ✏️ Редактировать модель
          </button>
          <button
            onClick={() => navigate(`/models/${model.id}/visual-editor`)}
            className="btn btn-success"
            style={{ marginRight: '1rem' }}
          >
            🎨 Визуальный редактор
          </button>
          <button
            onClick={() => navigate(`/models/${model.id}/taxonomies/create`)}
            className="btn btn-info"
            style={{ marginRight: '1rem' }}
          >
            📁 Создать таксономию
          </button>
          <button
            onClick={() => navigate(`/models/${model.id}/records`)}
            className="btn btn-primary"
          >
            Просмотр записей →
          </button>
        </div>

        <div className="taxonomies-section" style={{ marginTop: '2rem' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1rem' }}>
            <h3>Таксономии ({taxonomies.length})</h3>
          </div>

          {taxonomies.length === 0 ? (
            <div className="empty-state">
              <p>У модели нет таксономий</p>
            </div>
          ) : (
            <div className="table-container">
              <table className="table">
                <thead>
                  <tr>
                    <th>Название</th>
                    <th>Описание</th>
                    <th>Дата создания</th>
                    <th>Действия</th>
                  </tr>
                </thead>
                <tbody>
                  {taxonomies.map((taxonomy) => (
                    <tr key={taxonomy.id}>
                      <td>
                        <strong>{taxonomy.name}</strong>
                      </td>
                      <td>{taxonomy.description || '-'}</td>
                      <td>
                        {taxonomy.createdAt
                          ? new Date(taxonomy.createdAt).toLocaleString('ru-RU')
                          : '-'}
                      </td>
                      <td>
                        <button
                          onClick={() => navigate(`/models/${model.id}/taxonomies/${taxonomy.id}`)}
                          className="btn btn-sm btn-link"
                        >
                          Управление категориями
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>

        <div className="attributes-section">
          <h3>Атрибуты ({model.attributes?.length || 0})</h3>

          {!model.attributes || model.attributes.length === 0 ? (
            <div className="empty-state">
              <p>У модели нет атрибутов</p>
            </div>
          ) : (
            <table className="table">
              <thead>
                <tr>
                  <th>Название</th>
                  <th>Тип</th>
                  <th>Обязательное</th>
                  <th>Уникальное</th>
                  <th>Единицы</th>
                  <th>Описание</th>
                </tr>
              </thead>
              <tbody>
                {model.attributes.map((attr) => (
                  <tr key={attr.id}>
                    <td>
                      <strong>{attr.name}</strong>
                    </td>
                    <td>
                      <span className="badge badge-primary">{attr.type}</span>
                    </td>
                    <td>
                      {attr.required ? (
                        <span className="badge badge-success">Да</span>
                      ) : (
                        <span style={{ color: '#95a5a6' }}>Нет</span>
                      )}
                    </td>
                    <td>
                      {attr.uniqueConstraint ? (
                        <span className="badge badge-success">Да</span>
                      ) : (
                        <span style={{ color: '#95a5a6' }}>Нет</span>
                      )}
                    </td>
                    <td>{attr.unit || '-'}</td>
                    <td>{attr.description || '-'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>

        {/* Раздел связей между моделями */}
        <div className="model-relationships-section" style={{ marginTop: '2rem' }}>
          <ModelRelationshipsTab modelId={model.id} />
        </div>
      </div>
    </div>
  );
}

export default ModelDetails;
