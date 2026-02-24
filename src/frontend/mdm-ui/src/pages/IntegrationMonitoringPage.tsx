import { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { dataSourcesApi } from '../services/api';
import { IntegrationMonitoringSummaryResponse, DataSourceMonitoringResponse, DataSourceStatus } from '../types';

const STATUS_COLORS: { [key in DataSourceStatus]: string } = {
  INACTIVE: '#6c757d',
  ACTIVE: '#28a745',
  ERROR: '#dc3545',
  PAUSED: '#ffc107',
};

const STATUS_LABELS: { [key in DataSourceStatus]: string } = {
  INACTIVE: 'Неактивен',
  ACTIVE: 'Активен',
  ERROR: 'Ошибка',
  PAUSED: 'Приостановлен',
};

function IntegrationMonitoringPage() {
  const [summary, setSummary] = useState<IntegrationMonitoringSummaryResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [autoRefresh, setAutoRefresh] = useState(true);
  const [refreshInterval, setRefreshInterval] = useState(30); // секунды

  useEffect(() => {
    loadMonitoring();
    
    if (autoRefresh) {
      const interval = setInterval(() => {
        loadMonitoring();
      }, refreshInterval * 1000);
      
      return () => clearInterval(interval);
    }
  }, [autoRefresh, refreshInterval]);

  const loadMonitoring = async () => {
    try {
      setError(null);
      const data = await dataSourcesApi.getMonitoringSummary();
      setSummary(data);
    } catch (err: any) {
      const errorMessage = err.response?.data?.message || 
                          err.response?.data?.error || 
                          'Ошибка при загрузке мониторинга';
      setError(errorMessage);
      console.error('Error loading monitoring:', err);
    } finally {
      setLoading(false);
    }
  };

  const formatDate = (dateString?: string) => {
    if (!dateString) return '-';
    return new Date(dateString).toLocaleString('ru-RU');
  };

  if (loading && !summary) {
    return (
      <div style={{ padding: '2rem' }}>
        <div className="loading">Загрузка мониторинга...</div>
      </div>
    );
  }

  if (error && !summary) {
    return (
      <div style={{ padding: '2rem' }}>
        <div style={{ padding: '1rem', background: '#f8d7da', color: '#721c24', borderRadius: '4px' }}>
          {error}
        </div>
      </div>
    );
  }

  if (!summary) {
    return null;
  }

  return (
    <div style={{ padding: '2rem' }}>
      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Мониторинг интеграций</h2>
            <p className="card-subtitle">Статус источников данных и обработки</p>
          </div>
          <div style={{ display: 'flex', gap: '1rem', alignItems: 'center' }}>
            <label style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
              <input
                type="checkbox"
                checked={autoRefresh}
                onChange={(e) => setAutoRefresh(e.target.checked)}
              />
              <span>Автообновление</span>
            </label>
            {autoRefresh && (
              <select
                className="form-input"
                value={refreshInterval}
                onChange={(e) => setRefreshInterval(Number(e.target.value))}
                style={{ width: '120px' }}
              >
                <option value="10">10 сек</option>
                <option value="30">30 сек</option>
                <option value="60">1 мин</option>
                <option value="300">5 мин</option>
              </select>
            )}
            <button onClick={loadMonitoring} className="btn btn-primary">
              Обновить
            </button>
          </div>
        </div>

        {error && (
          <div style={{ padding: '1rem', background: '#f8d7da', color: '#721c24', borderRadius: '4px', margin: '1rem' }}>
            {error}
          </div>
        )}

        {/* Общая статистика */}
        <div style={{ padding: '1rem', background: '#f5f5f5', borderRadius: '4px', marginBottom: '1rem' }}>
          <h3 style={{ marginTop: 0, marginBottom: '1rem' }}>Общая статистика</h3>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))', gap: '1rem' }}>
            <div style={{ background: 'white', padding: '1rem', borderRadius: '4px' }}>
              <div style={{ fontSize: '0.875rem', color: '#6c757d', marginBottom: '0.5rem' }}>Всего источников</div>
              <div style={{ fontSize: '1.5rem', fontWeight: 'bold' }}>{summary.totalDataSources}</div>
            </div>
            <div style={{ background: 'white', padding: '1rem', borderRadius: '4px' }}>
              <div style={{ fontSize: '0.875rem', color: '#6c757d', marginBottom: '0.5rem' }}>Активных</div>
              <div style={{ fontSize: '1.5rem', fontWeight: 'bold', color: '#28a745' }}>{summary.activeDataSources}</div>
            </div>
            <div style={{ background: 'white', padding: '1rem', borderRadius: '4px' }}>
              <div style={{ fontSize: '0.875rem', color: '#6c757d', marginBottom: '0.5rem' }}>С ошибками</div>
              <div style={{ fontSize: '1.5rem', fontWeight: 'bold', color: '#dc3545' }}>{summary.errorDataSources}</div>
            </div>
            <div style={{ background: 'white', padding: '1rem', borderRadius: '4px' }}>
              <div style={{ fontSize: '0.875rem', color: '#6c757d', marginBottom: '0.5rem' }}>Необработанных записей</div>
              <div style={{ fontSize: '1.5rem', fontWeight: 'bold', color: '#ffc107' }}>{summary.pendingRawRecords}</div>
            </div>
            <div style={{ background: 'white', padding: '1rem', borderRadius: '4px' }}>
              <div style={{ fontSize: '0.875rem', color: '#6c757d', marginBottom: '0.5rem' }}>Обработано</div>
              <div style={{ fontSize: '1.5rem', fontWeight: 'bold', color: '#28a745' }}>{summary.processedRawRecords}</div>
            </div>
            <div style={{ background: 'white', padding: '1rem', borderRadius: '4px' }}>
              <div style={{ fontSize: '0.875rem', color: '#6c757d', marginBottom: '0.5rem' }}>Ошибок обработки</div>
              <div style={{ fontSize: '1.5rem', fontWeight: 'bold', color: '#dc3545' }}>{summary.errorRawRecords}</div>
            </div>
            <div style={{ background: 'white', padding: '1rem', borderRadius: '4px' }}>
              <div style={{ fontSize: '0.875rem', color: '#6c757d', marginBottom: '0.5rem' }}>Успешных маппингов</div>
              <div style={{ fontSize: '1.5rem', fontWeight: 'bold', color: '#28a745' }}>{summary.successMappings}</div>
            </div>
            <div style={{ background: 'white', padding: '1rem', borderRadius: '4px' }}>
              <div style={{ fontSize: '0.875rem', color: '#6c757d', marginBottom: '0.5rem' }}>Ошибок маппинга</div>
              <div style={{ fontSize: '1.5rem', fontWeight: 'bold', color: '#dc3545' }}>{summary.errorMappings}</div>
            </div>
          </div>
        </div>

        {/* Детальная информация по источникам */}
        <div>
          <h3 style={{ marginBottom: '1rem' }}>Источники данных</h3>
          {summary.dataSources.length === 0 ? (
            <div style={{ padding: '2rem', textAlign: 'center' }}>
              <p>Источники данных не найдены</p>
            </div>
          ) : (
            <div style={{ display: 'grid', gap: '1rem' }}>
              {summary.dataSources.map((ds: DataSourceMonitoringResponse) => (
                <div key={ds.dataSourceId} style={{ border: '1px solid #dee2e6', borderRadius: '4px', padding: '1rem', background: 'white' }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'start', marginBottom: '1rem' }}>
                    <div>
                      <h4 style={{ margin: 0, marginBottom: '0.5rem' }}>
                        <Link to={`/data-sources/${ds.dataSourceId}/raw-data`} style={{ textDecoration: 'none', color: 'inherit' }}>
                          {ds.dataSourceName}
                        </Link>
                      </h4>
                      <div style={{ display: 'flex', gap: '1rem', alignItems: 'center', fontSize: '0.875rem', color: '#6c757d' }}>
                        <span style={{
                          padding: '0.25rem 0.5rem',
                          background: STATUS_COLORS[ds.status as DataSourceStatus],
                          color: 'white',
                          borderRadius: '4px',
                          fontWeight: 'bold',
                        }}>
                          {STATUS_LABELS[ds.status as DataSourceStatus]}
                        </span>
                        {ds.lastSyncAt && (
                          <span>Последняя синхронизация: {formatDate(ds.lastSyncAt)}</span>
                        )}
                        {ds.syncSchedule && (
                          <span>Расписание: <code>{ds.syncSchedule}</code></span>
                        )}
                      </div>
                    </div>
                    <Link to={`/data-sources/${ds.dataSourceId}/raw-data`} className="btn btn-sm btn-link">
                      Детали →
                    </Link>
                  </div>

                  {/* Статистика по raw records */}
                  <div style={{ marginBottom: '1rem' }}>
                    <div style={{ fontSize: '0.875rem', fontWeight: 'bold', marginBottom: '0.5rem', color: '#6c757d' }}>
                      Необработанные данные
                    </div>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(120px, 1fr))', gap: '0.5rem' }}>
                      <div style={{ padding: '0.5rem', background: '#f8f9fa', borderRadius: '4px', textAlign: 'center' }}>
                        <div style={{ fontSize: '0.75rem', color: '#6c757d' }}>Всего</div>
                        <div style={{ fontSize: '1.25rem', fontWeight: 'bold' }}>{ds.totalRawRecords}</div>
                      </div>
                      <div style={{ padding: '0.5rem', background: '#fff3cd', borderRadius: '4px', textAlign: 'center' }}>
                        <div style={{ fontSize: '0.75rem', color: '#6c757d' }}>Ожидает</div>
                        <div style={{ fontSize: '1.25rem', fontWeight: 'bold', color: '#ffc107' }}>{ds.pendingRecords}</div>
                      </div>
                      <div style={{ padding: '0.5rem', background: '#d1ecf1', borderRadius: '4px', textAlign: 'center' }}>
                        <div style={{ fontSize: '0.75rem', color: '#6c757d' }}>Обрабатывается</div>
                        <div style={{ fontSize: '1.25rem', fontWeight: 'bold', color: '#17a2b8' }}>{ds.processingRecords}</div>
                      </div>
                      <div style={{ padding: '0.5rem', background: '#d4edda', borderRadius: '4px', textAlign: 'center' }}>
                        <div style={{ fontSize: '0.75rem', color: '#6c757d' }}>Обработано</div>
                        <div style={{ fontSize: '1.25rem', fontWeight: 'bold', color: '#28a745' }}>{ds.processedRecords}</div>
                      </div>
                      <div style={{ padding: '0.5rem', background: '#f8d7da', borderRadius: '4px', textAlign: 'center' }}>
                        <div style={{ fontSize: '0.75rem', color: '#6c757d' }}>Ошибки</div>
                        <div style={{ fontSize: '1.25rem', fontWeight: 'bold', color: '#dc3545' }}>{ds.errorRecords}</div>
                      </div>
                      <div style={{ padding: '0.5rem', background: '#e2e3e5', borderRadius: '4px', textAlign: 'center' }}>
                        <div style={{ fontSize: '0.75rem', color: '#6c757d' }}>Пропущено</div>
                        <div style={{ fontSize: '1.25rem', fontWeight: 'bold', color: '#6c757d' }}>{ds.skippedRecords}</div>
                      </div>
                    </div>
                  </div>

                  {/* Статистика по маппингам */}
                  <div style={{ marginBottom: '1rem' }}>
                    <div style={{ fontSize: '0.875rem', fontWeight: 'bold', marginBottom: '0.5rem', color: '#6c757d' }}>
                      Маппинги
                    </div>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(120px, 1fr))', gap: '0.5rem' }}>
                      <div style={{ padding: '0.5rem', background: '#f8f9fa', borderRadius: '4px', textAlign: 'center' }}>
                        <div style={{ fontSize: '0.75rem', color: '#6c757d' }}>Всего</div>
                        <div style={{ fontSize: '1.25rem', fontWeight: 'bold' }}>{ds.totalMappings}</div>
                      </div>
                      <div style={{ padding: '0.5rem', background: '#fff3cd', borderRadius: '4px', textAlign: 'center' }}>
                        <div style={{ fontSize: '0.75rem', color: '#6c757d' }}>Ожидает</div>
                        <div style={{ fontSize: '1.25rem', fontWeight: 'bold', color: '#ffc107' }}>{ds.pendingMappings}</div>
                      </div>
                      <div style={{ padding: '0.5rem', background: '#d4edda', borderRadius: '4px', textAlign: 'center' }}>
                        <div style={{ fontSize: '0.75rem', color: '#6c757d' }}>Успешно</div>
                        <div style={{ fontSize: '1.25rem', fontWeight: 'bold', color: '#28a745' }}>{ds.successMappings}</div>
                      </div>
                      <div style={{ padding: '0.5rem', background: '#f8d7da', borderRadius: '4px', textAlign: 'center' }}>
                        <div style={{ fontSize: '0.75rem', color: '#6c757d' }}>Ошибки</div>
                        <div style={{ fontSize: '1.25rem', fontWeight: 'bold', color: '#dc3545' }}>{ds.errorMappings}</div>
                      </div>
                    </div>
                  </div>

                  {/* Последняя ошибка */}
                  {ds.lastErrorMessage && (
                    <div style={{ padding: '0.75rem', background: '#f8d7da', borderRadius: '4px', marginTop: '1rem' }}>
                      <div style={{ fontSize: '0.875rem', fontWeight: 'bold', marginBottom: '0.25rem', color: '#721c24' }}>
                        Последняя ошибка {ds.lastErrorAt && `(${formatDate(ds.lastErrorAt)})`}
                      </div>
                      <div style={{ fontSize: '0.875rem', color: '#721c24' }}>{ds.lastErrorMessage}</div>
                    </div>
                  )}

                  {/* Время последней успешной обработки */}
                  {ds.lastSuccessfulProcessAt && (
                    <div style={{ padding: '0.5rem', fontSize: '0.875rem', color: '#6c757d', marginTop: '0.5rem' }}>
                      Последняя успешная обработка: {formatDate(ds.lastSuccessfulProcessAt)}
                    </div>
                  )}
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}

export default IntegrationMonitoringPage;
