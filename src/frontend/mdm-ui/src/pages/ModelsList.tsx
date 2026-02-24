import { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { modelsApi } from '../services/api';
import { Model } from '../types';
import '../styles/ModelsList.css';

function ModelsList() {
  const [models, setModels] = useState<Model[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    loadModels();
  }, []);

  const loadModels = async () => {
    try {
      setLoading(true);
      setError(null);
      const data = await modelsApi.getAll();
      setModels(data);
    } catch (err: any) {
      setError(err.response?.data?.message || 'Ошибка при загрузке моделей');
      console.error('Error loading models:', err);
    } finally {
      setLoading(false);
    }
  };

  if (loading) {
    return <div className="loading">Загрузка моделей...</div>;
  }

  if (error) {
    return (
      <div>
        <div className="error">{error}</div>
        <button className="btn btn-primary" onClick={loadModels}>
          Попробовать снова
        </button>
      </div>
    );
  }

  return (
    <div className="models-list">
      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Модели данных</h2>
          <Link to="/models/create" className="btn btn-primary">
            + Создать модель
          </Link>
        </div>

        {models.length === 0 ? (
          <div className="empty-state">
            <h3>Модели не найдены</h3>
            <p>Создайте первую модель данных для начала работы</p>
            <Link to="/models/create" className="btn btn-primary" style={{ marginTop: '1rem' }}>
              Создать модель
            </Link>
          </div>
        ) : (
          <table className="table">
            <thead>
              <tr>
                <th>Название</th>
                <th>Описание</th>
                <th>Атрибутов</th>
                <th>Версия</th>
                <th>Дата создания</th>
                <th>Действия</th>
              </tr>
            </thead>
            <tbody>
              {models.map((model) => (
                <tr key={model.id}>
                  <td>
                    <Link to={`/models/${model.id}`} className="model-link">
                      {model.name}
                    </Link>
                  </td>
                  <td>{model.description || '-'}</td>
                  <td>
                    <span className="badge badge-primary">
                      {model.attributes?.length || 0}
                    </span>
                  </td>
                  <td>{model.version}</td>
                  <td>
                    {model.createdAt
                      ? new Date(model.createdAt).toLocaleDateString('ru-RU')
                      : '-'}
                  </td>
                  <td>
                    <Link
                      to={`/models/${model.id}`}
                      className="btn btn-secondary"
                      style={{ fontSize: '0.85rem', padding: '0.4rem 0.8rem' }}
                    >
                      Открыть
                    </Link>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </div>
  );
}

export default ModelsList;
