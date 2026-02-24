import { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { dashboardApi, demoApi } from '../services/api';
import { DashboardStatsResponse, AuditLogResponse } from '../types';

function DashboardPage() {
  const [stats, setStats] = useState<DashboardStatsResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [autoRefresh, setAutoRefresh] = useState(true);
  const [refreshInterval, setRefreshInterval] = useState(60); // секунды
  const [demoLoading, setDemoLoading] = useState(false);
  const [demoMessage, setDemoMessage] = useState<string | null>(null);

  useEffect(() => {
    loadStats();
    
    if (autoRefresh) {
      const interval = setInterval(() => {
        loadStats();
      }, refreshInterval * 1000);
      
      return () => clearInterval(interval);
    }
  }, [autoRefresh, refreshInterval]);

  const loadStats = async () => {
    try {
      setError(null);
      const data = await dashboardApi.getStats();
      setStats(data);
    } catch (err: any) {
      const errorMessage = err.response?.data?.message || 
                          err.response?.data?.error || 
                          'Ошибка при загрузке статистики';
      setError(errorMessage);
      console.error('Error loading dashboard stats:', err);
    } finally {
      setLoading(false);
    }
  };

  const loadDemoData = async () => {
    try {
      setDemoLoading(true);
      setDemoMessage(null);
      setError(null);
      const result = await demoApi.loadRfiMockData();
      setDemoMessage(result.message);
      await loadStats();
    } catch (err: any) {
      let msg = err.response?.data?.message ?? err.response?.data?.error ?? err?.message ?? 'Ошибка загрузки демо-данных';
      if (typeof msg === 'string' && (msg.includes('static resource') || err.response?.status === 404)) {
        msg = 'Эндпоинт демо-данных недоступен. Запустите backend с профилем local: SPRING_PROFILES_ACTIVE=local (или перезапустите приложение).';
      }
      setError(msg);
    } finally {
      setDemoLoading(false);
    }
  };

  const formatDate = (dateString: string) => {
    return new Date(dateString).toLocaleString('ru-RU');
  };

  const formatActionType = (actionType: string) => {
    const actionMap: Record<string, string> = {
      CREATE: 'Создание',
      UPDATE: 'Обновление',
      DELETE: 'Удаление',
      MERGE: 'Слияние',
      IMPORT: 'Импорт',
      EXPORT: 'Экспорт',
    };
    return actionMap[actionType] || actionType;
  };

  const formatEntityType = (entityType: string) => {
    const entityMap: Record<string, string> = {
      MODEL: 'Модель',
      RECORD: 'Запись',
      TAXONOMY: 'Таксономия',
      DATA_SOURCE: 'Источник данных',
      USER: 'Пользователь',
    };
    return entityMap[entityType] || entityType;
  };

  if (loading && !stats) {
    return (
      <div style={{ padding: '2rem', textAlign: 'center' }}>
        <div>Загрузка статистики...</div>
      </div>
    );
  }

  return (
    <div style={{ padding: '1rem', maxWidth: '1400px', margin: '0 auto' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1rem' }}>
        <h1 style={{ margin: 0 }}>Дашборд</h1>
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
              value={refreshInterval}
              onChange={(e) => setRefreshInterval(Number(e.target.value))}
              style={{ padding: '0.25rem' }}
            >
              <option value={30}>30 сек</option>
              <option value={60}>1 мин</option>
              <option value={300}>5 мин</option>
            </select>
          )}
          <button onClick={loadStats} style={{ padding: '0.5rem 1rem' }}>
            Обновить
          </button>
        </div>
      </div>

      {error && (
        <div style={{ padding: '1rem', background: '#f8d7da', color: '#721c24', borderRadius: '4px', marginBottom: '1rem' }}>
          {error}
        </div>
      )}

      {demoMessage && (
        <div style={{ padding: '1rem', background: '#d4edda', color: '#155724', borderRadius: '4px', marginBottom: '1rem' }}>
          {demoMessage}
        </div>
      )}

      {(!stats || stats.totalModels === 0) && (
        <div style={{ padding: '1.5rem', background: '#e7f1ff', border: '1px solid #b6d4fe', borderRadius: '8px', marginBottom: '1.5rem' }}>
          <div style={{ fontWeight: 600, marginBottom: '0.5rem' }}>
            {stats ? 'Данных пока нет' : 'Не удалось загрузить статистику или данных пока нет'}
          </div>
          <p style={{ margin: '0 0 1rem 0', color: '#0c5460' }}>
            Загрузите демо-данные для примеров из RFI: модели «Продукт», «Поставщик», «Сотрудник», справочники «Валюты» и «Страны», записи и таксономия «Типы отделов».
          </p>
          <button
            onClick={loadDemoData}
            disabled={demoLoading}
            style={{ padding: '0.5rem 1rem', background: '#0d6efd', color: 'white', border: 'none', borderRadius: '4px', cursor: demoLoading ? 'wait' : 'pointer' }}
          >
            {demoLoading ? 'Загрузка...' : 'Загрузить демо-данные RFI'}
          </button>
        </div>
      )}

      {stats && (
        <>
          {/* Основная статистика */}
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))', gap: '1rem', marginBottom: '2rem' }}>
            <div style={{ background: 'white', padding: '1.5rem', borderRadius: '8px', boxShadow: '0 2px 4px rgba(0,0,0,0.1)' }}>
              <div style={{ fontSize: '0.875rem', color: '#6c757d', marginBottom: '0.5rem' }}>Модели данных</div>
              <div style={{ fontSize: '2rem', fontWeight: 'bold', color: '#007bff' }}>{stats.totalModels}</div>
              <div style={{ fontSize: '0.75rem', color: '#6c757d', marginTop: '0.25rem' }}>
                {stats.modelsWithRecords} с записями
              </div>
            </div>

            <div style={{ background: 'white', padding: '1.5rem', borderRadius: '8px', boxShadow: '0 2px 4px rgba(0,0,0,0.1)' }}>
              <div style={{ fontSize: '0.875rem', color: '#6c757d', marginBottom: '0.5rem' }}>Записи</div>
              <div style={{ fontSize: '2rem', fontWeight: 'bold', color: '#28a745' }}>{stats.totalRecords}</div>
              <div style={{ fontSize: '0.75rem', color: '#6c757d', marginTop: '0.25rem' }}>
                {stats.activeRecords} активных
              </div>
            </div>

            <div style={{ background: 'white', padding: '1.5rem', borderRadius: '8px', boxShadow: '0 2px 4px rgba(0,0,0,0.1)' }}>
              <div style={{ fontSize: '0.875rem', color: '#6c757d', marginBottom: '0.5rem' }}>Источники данных</div>
              <div style={{ fontSize: '2rem', fontWeight: 'bold', color: '#17a2b8' }}>{stats.totalDataSources}</div>
              <div style={{ fontSize: '0.75rem', color: '#6c757d', marginTop: '0.25rem' }}>
                {stats.activeDataSources} активных
              </div>
            </div>

            <div style={{ background: 'white', padding: '1.5rem', borderRadius: '8px', boxShadow: '0 2px 4px rgba(0,0,0,0.1)' }}>
              <div style={{ fontSize: '0.875rem', color: '#6c757d', marginBottom: '0.5rem' }}>Необработанные данные</div>
              <div style={{ fontSize: '2rem', fontWeight: 'bold', color: '#ffc107' }}>{stats.pendingRawRecords}</div>
              <div style={{ fontSize: '0.75rem', color: '#6c757d', marginTop: '0.25rem' }}>
                {stats.processedRawRecords} обработано
              </div>
            </div>

            <div style={{ background: 'white', padding: '1.5rem', borderRadius: '8px', boxShadow: '0 2px 4px rgba(0,0,0,0.1)' }}>
              <div style={{ fontSize: '0.875rem', color: '#6c757d', marginBottom: '0.5rem' }}>Маппинги</div>
              <div style={{ fontSize: '2rem', fontWeight: 'bold', color: '#6f42c1' }}>{stats.totalMappings}</div>
              <div style={{ fontSize: '0.75rem', color: '#6c757d', marginTop: '0.25rem' }}>
                {stats.successMappings} успешных
              </div>
            </div>

            <div style={{ background: 'white', padding: '1.5rem', borderRadius: '8px', boxShadow: '0 2px 4px rgba(0,0,0,0.1)' }}>
              <div style={{ fontSize: '0.875rem', color: '#6c757d', marginBottom: '0.5rem' }}>Дубликаты</div>
              <div style={{ fontSize: '2rem', fontWeight: 'bold', color: '#fd7e14' }}>{stats.totalDuplicateGroups}</div>
              <div style={{ fontSize: '0.75rem', color: '#6c757d', marginTop: '0.25rem' }}>
                {stats.pendingDuplicateGroups} ожидают обработки
              </div>
            </div>
          </div>

          {/* Детальная статистика */}
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '1rem', marginBottom: '2rem' }}>
            {/* Статистика по записям */}
            <div style={{ background: 'white', padding: '1.5rem', borderRadius: '8px', boxShadow: '0 2px 4px rgba(0,0,0,0.1)' }}>
              <h3 style={{ marginTop: 0, marginBottom: '1rem' }}>Статистика по записям</h3>
              <div style={{ display: 'flex', flexDirection: 'column', gap: '0.75rem' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span>Всего:</span>
                  <strong>{stats.totalRecords}</strong>
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span>Активных:</span>
                  <strong style={{ color: '#28a745' }}>{stats.activeRecords}</strong>
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span>Черновиков:</span>
                  <strong style={{ color: '#6c757d' }}>{stats.draftRecords}</strong>
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span>Архивных:</span>
                  <strong style={{ color: '#6c757d' }}>{stats.archivedRecords}</strong>
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span>Версий:</span>
                  <strong>{stats.totalRecordVersions}</strong>
                </div>
              </div>
            </div>

            {/* Статистика по обработке данных */}
            <div style={{ background: 'white', padding: '1.5rem', borderRadius: '8px', boxShadow: '0 2px 4px rgba(0,0,0,0.1)' }}>
              <h3 style={{ marginTop: 0, marginBottom: '1rem' }}>Обработка данных</h3>
              <div style={{ display: 'flex', flexDirection: 'column', gap: '0.75rem' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span>Всего raw records:</span>
                  <strong>{stats.totalRawRecords}</strong>
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span>Ожидают обработки:</span>
                  <strong style={{ color: '#ffc107' }}>{stats.pendingRawRecords}</strong>
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span>Обработано:</span>
                  <strong style={{ color: '#28a745' }}>{stats.processedRawRecords}</strong>
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span>Ошибок:</span>
                  <strong style={{ color: '#dc3545' }}>{stats.errorRawRecords}</strong>
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span>Ошибок маппинга:</span>
                  <strong style={{ color: '#dc3545' }}>{stats.errorMappings}</strong>
                </div>
              </div>
            </div>
          </div>

          {/* Дополнительная статистика */}
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(250px, 1fr))', gap: '1rem', marginBottom: '2rem' }}>
            <div style={{ background: 'white', padding: '1.5rem', borderRadius: '8px', boxShadow: '0 2px 4px rgba(0,0,0,0.1)' }}>
              <h3 style={{ marginTop: 0, marginBottom: '1rem' }}>Таксономии</h3>
              <div style={{ display: 'flex', flexDirection: 'column', gap: '0.5rem' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span>Таксономий:</span>
                  <strong>{stats.totalTaxonomies}</strong>
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span>Категорий:</span>
                  <strong>{stats.totalCategories}</strong>
                </div>
              </div>
            </div>

            <div style={{ background: 'white', padding: '1.5rem', borderRadius: '8px', boxShadow: '0 2px 4px rgba(0,0,0,0.1)' }}>
              <h3 style={{ marginTop: 0, marginBottom: '1rem' }}>Пользователи</h3>
              <div style={{ display: 'flex', flexDirection: 'column', gap: '0.5rem' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span>Всего:</span>
                  <strong>{stats.totalUsers}</strong>
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span>Активных:</span>
                  <strong style={{ color: '#28a745' }}>{stats.activeUsers}</strong>
                </div>
              </div>
            </div>

            <div style={{ background: 'white', padding: '1.5rem', borderRadius: '8px', boxShadow: '0 2px 4px rgba(0,0,0,0.1)' }}>
              <h3 style={{ marginTop: 0, marginBottom: '1rem' }}>Источники данных</h3>
              <div style={{ display: 'flex', flexDirection: 'column', gap: '0.5rem' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span>Всего:</span>
                  <strong>{stats.totalDataSources}</strong>
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span>Активных:</span>
                  <strong style={{ color: '#28a745' }}>{stats.activeDataSources}</strong>
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span>С ошибками:</span>
                  <strong style={{ color: '#dc3545' }}>{stats.errorDataSources}</strong>
                </div>
              </div>
            </div>
          </div>

          {/* Последние действия */}
          {stats.recentActivities && stats.recentActivities.length > 0 && (
            <div style={{ background: 'white', padding: '1.5rem', borderRadius: '8px', boxShadow: '0 2px 4px rgba(0,0,0,0.1)' }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1rem' }}>
                <h3 style={{ margin: 0 }}>Последние действия</h3>
                <Link to="/audit-log" style={{ color: '#007bff', textDecoration: 'none' }}>
                  Все действия →
                </Link>
              </div>
              <div style={{ display: 'flex', flexDirection: 'column', gap: '0.75rem' }}>
                {stats.recentActivities.map((activity: AuditLogResponse) => (
                  <div
                    key={activity.id}
                    style={{
                      padding: '0.75rem',
                      background: '#f8f9fa',
                      borderRadius: '4px',
                      borderLeft: '3px solid #007bff',
                    }}
                  >
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'start' }}>
                      <div>
                        <div style={{ fontWeight: 'bold', marginBottom: '0.25rem' }}>
                          {formatActionType(activity.actionType)} {formatEntityType(activity.entityType)}
                        </div>
                        {activity.entityName && (
                          <div style={{ fontSize: '0.875rem', color: '#6c757d' }}>
                            {activity.entityName}
                          </div>
                        )}
                        {activity.username && (
                          <div style={{ fontSize: '0.75rem', color: '#6c757d', marginTop: '0.25rem' }}>
                            Пользователь: {activity.username}
                          </div>
                        )}
                      </div>
                      <div style={{ fontSize: '0.75rem', color: '#6c757d', whiteSpace: 'nowrap', marginLeft: '1rem' }}>
                        {formatDate(activity.createdAt)}
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          )}
        </>
      )}
    </div>
  );
}

export default DashboardPage;
