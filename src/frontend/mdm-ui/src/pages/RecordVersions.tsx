import { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { recordsApi } from '../services/api';
import { RecordVersionsResponse, RecordVersionResponse } from '../types';
import '../styles/RecordVersions.css';

function RecordVersions() {
  const { modelId, id } = useParams<{ modelId: string; id: string }>();
  const navigate = useNavigate();
  const [versionsData, setVersionsData] = useState<RecordVersionsResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [restoring, setRestoring] = useState<number | null>(null);

  useEffect(() => {
    if (modelId && id) {
      loadVersions();
    }
  }, [modelId, id]);

  const loadVersions = async () => {
    if (!modelId || !id) return;

    try {
      setLoading(true);
      setError(null);
      const data = await recordsApi.getVersions(modelId, id);
      setVersionsData(data);
    } catch (err: any) {
      setError(
        err.response?.data?.message ||
        err.response?.data?.error ||
        'Ошибка при загрузке версий'
      );
      console.error('Error loading versions:', err);
    } finally {
      setLoading(false);
    }
  };

  const handleRestore = async (version: number) => {
    if (!modelId || !id) return;

    const confirmMessage = `Вы уверены, что хотите откатить запись к версии ${version}? Это создаст новую версию с данными из версии ${version}.`;
    if (!window.confirm(confirmMessage)) {
      return;
    }

    try {
      setRestoring(version);
      setError(null);
      await recordsApi.restoreVersion(modelId, id, version);
      // Перенаправляем на страницу записи после отката
      navigate(`/models/${modelId}/records/${id}`);
    } catch (err: any) {
      setError(
        err.response?.data?.message ||
        err.response?.data?.error ||
        'Ошибка при откате версии'
      );
      console.error('Error restoring version:', err);
    } finally {
      setRestoring(null);
    }
  };

  if (loading) {
    return (
      <div className="record-versions">
        <div className="card">
          <div className="loading">Загрузка версий...</div>
        </div>
      </div>
    );
  }

  if (error && !versionsData) {
    return (
      <div className="record-versions">
        <div className="card">
          <div className="error-banner">{error}</div>
          <button onClick={() => navigate(`/models/${modelId}/records/${id}`)} className="btn btn-secondary">
            ← К записи
          </button>
        </div>
      </div>
    );
  }

  if (!versionsData) {
    return null;
  }

  return (
    <div className="record-versions">
      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">История версий записи</h2>
            <p className="card-subtitle">
              Текущая версия: {versionsData.currentVersion} | Всего версий: {versionsData.versions.length}
            </p>
          </div>
          <button
            onClick={() => navigate(`/models/${modelId}/records/${id}`)}
            className="btn btn-secondary"
          >
            ← К записи
          </button>
        </div>

        {error && <div className="error-banner">{error}</div>}

        {versionsData.versions.length === 0 ? (
          <div className="empty-state">
            <p>История версий пуста</p>
          </div>
        ) : (
          <div className="versions-list">
            {versionsData.versions.map((version) => (
              <div
                key={version.version}
                className={`version-item ${version.version === versionsData.currentVersion ? 'current' : ''}`}
              >
                <div className="version-header">
                  <div className="version-info">
                    <h3>
                      Версия {version.version}
                      {version.version === versionsData.currentVersion && (
                        <span className="current-badge">Текущая</span>
                      )}
                    </h3>
                    <div className="version-meta">
                      <span>
                        {new Date(version.createdAt).toLocaleString('ru-RU')}
                      </span>
                      {version.changedFields && version.changedFields.length > 0 && (
                        <span className="changed-fields">
                          Изменено: {version.changedFields.join(', ')}
                        </span>
                      )}
                    </div>
                  </div>
                  <div className="version-actions">
                    {version.version !== versionsData.currentVersion && (
                      <button
                        onClick={() => handleRestore(version.version)}
                        className="btn btn-sm btn-primary"
                        disabled={restoring === version.version}
                      >
                        {restoring === version.version ? 'Откат...' : 'Откатить к этой версии'}
                      </button>
                    )}
                  </div>
                </div>
                <div className="version-data">
                  <pre>{JSON.stringify(version.data, null, 2)}</pre>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}

export default RecordVersions;
