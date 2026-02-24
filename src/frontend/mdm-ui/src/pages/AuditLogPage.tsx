import { useState, useEffect } from 'react';
import { useSearchParams } from 'react-router-dom';
import { auditApi } from '../services/api';
import { AuditLog, AuditActionType, AuditEntityType, PagedResponse } from '../types';
import '../styles/AuditLogPage.css';

const ACTION_LABELS: { [key in AuditActionType]: string } = {
  CREATE: 'Создание',
  UPDATE: 'Обновление',
  DELETE: 'Удаление',
  VIEW: 'Просмотр',
  EXPORT: 'Экспорт',
  IMPORT: 'Импорт',
  LOGIN: 'Вход',
  LOGOUT: 'Выход',
  APPROVE: 'Утверждение',
  REJECT: 'Отклонение',
  RESTORE: 'Восстановление',
  MERGE: 'Слияние',
};

const ENTITY_LABELS: { [key in AuditEntityType]: string } = {
  MODEL: 'Модель',
  RECORD: 'Запись',
  ATTRIBUTE: 'Атрибут',
  TAXONOMY: 'Таксономия',
  TAXONOMY_CATEGORY: 'Категория',
  USER: 'Пользователь',
  RECORD_HIERARCHY: 'Иерархия',
  RECORD_VERSION: 'Версия',
  SAVED_FILTER: 'Сохраненный фильтр',
  DATA_SOURCE: 'Источник данных',
};

function AuditLogPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const [logs, setLogs] = useState<AuditLog[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [pagination, setPagination] = useState<{ totalElements: number; totalPages: number; number: number } | null>(null);

  // Фильтры из URL
  const [entityType, setEntityType] = useState<AuditEntityType | ''>(searchParams.get('entityType') as AuditEntityType || '');
  const [entityId, setEntityId] = useState(searchParams.get('entityId') || '');
  const [actionType, setActionType] = useState<AuditActionType | ''>(searchParams.get('actionType') as AuditActionType || '');
  const [page, setPage] = useState(parseInt(searchParams.get('page') || '0'));

  useEffect(() => {
    loadAuditLogs();
  }, [entityType, entityId, actionType, page]);

  const loadAuditLogs = async () => {
    setLoading(true);
    setError(null);
    try {
      const params: any = {
        page,
        size: 20,
      };

      if (entityType) params.entityType = entityType;
      if (entityId) params.entityId = entityId;
      if (actionType) params.actionType = actionType;

      const response: PagedResponse<AuditLog> = await auditApi.getAuditLogs(params);
      setLogs(response.content);
      setPagination(response.page);
    } catch (err: any) {
      const errorMessage = err.response?.data?.message || 
                          err.response?.data?.error || 
                          'Ошибка при загрузке истории';
      setError(errorMessage);
      console.error('Error loading audit logs:', err);
    } finally {
      setLoading(false);
    }
  };

  const handleFilterChange = () => {
    setPage(0);
    const newParams = new URLSearchParams();
    if (entityType) newParams.set('entityType', entityType);
    if (entityId) newParams.set('entityId', entityId);
    if (actionType) newParams.set('actionType', actionType);
    newParams.set('page', '0');
    setSearchParams(newParams);
  };

  const formatDate = (dateString: string) => {
    return new Date(dateString).toLocaleString('ru-RU', {
      year: 'numeric',
      month: '2-digit',
      day: '2-digit',
      hour: '2-digit',
      minute: '2-digit',
      second: '2-digit',
    });
  };

  const formatChanges = (changes: any) => {
    if (!changes) return null;

    // Если есть структура с before/after для каждого поля
    if (changes.before && changes.after && typeof changes.before === 'object' && typeof changes.after === 'object') {
      const changesList: string[] = [];
      const allKeys = new Set([...Object.keys(changes.before || {}), ...Object.keys(changes.after || {})]);
      
      allKeys.forEach(key => {
        const oldVal = changes.before[key];
        const newVal = changes.after[key];
        
        if (JSON.stringify(oldVal) !== JSON.stringify(newVal)) {
          const oldStr = oldVal === null || oldVal === undefined ? '(пусто)' : String(oldVal);
          const newStr = newVal === null || newVal === undefined ? '(пусто)' : String(newVal);
          changesList.push(`${key}: "${oldStr}" → "${newStr}"`);
        }
      });
      
      if (changesList.length > 0) {
        return changesList.join('\n');
      }
    }

    // Если есть массив измененных полей с деталями
    if (changes.changedFields && Array.isArray(changes.changedFields)) {
      if (changes.fieldDetails && typeof changes.fieldDetails === 'object') {
        const detailsList: string[] = [];
        changes.changedFields.forEach((field: string) => {
          const detail = changes.fieldDetails[field];
          if (detail && detail.oldValue !== undefined && detail.newValue !== undefined) {
            const oldStr = detail.oldValue === null || detail.oldValue === undefined ? '(пусто)' : String(detail.oldValue);
            const newStr = detail.newValue === null || detail.newValue === undefined ? '(пусто)' : String(detail.newValue);
            detailsList.push(`${field}: "${oldStr}" → "${newStr}"`);
          } else {
            detailsList.push(`${field}: изменено`);
          }
        });
        return detailsList.length > 0 ? detailsList.join('\n') : `Изменены поля: ${changes.changedFields.join(', ')}`;
      }
      return `Изменены поля: ${changes.changedFields.join(', ')}`;
    }

    // Если есть простая структура old/new
    if (changes.old && changes.new) {
      return `Было: ${JSON.stringify(changes.old)}\nСтало: ${JSON.stringify(changes.new)}`;
    }

    // Если есть oldValue и newValue
    if (changes.oldValue !== undefined && changes.newValue !== undefined) {
      const oldStr = changes.oldValue === null || changes.oldValue === undefined ? '(пусто)' : String(changes.oldValue);
      const newStr = changes.newValue === null || changes.newValue === undefined ? '(пусто)' : String(changes.newValue);
      return `Было: "${oldStr}"\nСтало: "${newStr}"`;
    }

    return JSON.stringify(changes, null, 2);
  };

  if (loading && logs.length === 0) {
    return (
      <div className="audit-log-page">
        <div className="loading">Загрузка истории...</div>
      </div>
    );
  }

  return (
    <div className="audit-log-page">
      <div className="card">
        <div className="card-header">
          <h2 className="card-title">История изменений</h2>
        </div>

        {/* Фильтры */}
        <div className="audit-filters" style={{ padding: '1rem', background: '#f5f5f5', borderRadius: '4px', marginBottom: '1rem' }}>
          <div style={{ display: 'flex', gap: '1rem', flexWrap: 'wrap', alignItems: 'flex-end' }}>
            <div>
              <label style={{ display: 'block', marginBottom: '0.5rem', fontWeight: 'bold' }}>Тип сущности:</label>
              <select
                className="form-input"
                value={entityType}
                onChange={(e) => {
                  setEntityType(e.target.value as AuditEntityType || '');
                  handleFilterChange();
                }}
              >
                <option value="">Все</option>
                {(Object.keys(ENTITY_LABELS) as AuditEntityType[]).map(type => (
                  <option key={type} value={type}>{ENTITY_LABELS[type]}</option>
                ))}
              </select>
            </div>
            <div>
              <label style={{ display: 'block', marginBottom: '0.5rem', fontWeight: 'bold' }}>ID сущности:</label>
              <input
                type="text"
                className="form-input"
                value={entityId}
                onChange={(e) => setEntityId(e.target.value)}
                onBlur={handleFilterChange}
                placeholder="UUID сущности"
              />
            </div>
            <div>
              <label style={{ display: 'block', marginBottom: '0.5rem', fontWeight: 'bold' }}>Тип действия:</label>
              <select
                className="form-input"
                value={actionType}
                onChange={(e) => {
                  setActionType(e.target.value as AuditActionType || '');
                  handleFilterChange();
                }}
              >
                <option value="">Все</option>
                {(Object.keys(ACTION_LABELS) as AuditActionType[]).map(type => (
                  <option key={type} value={type}>{ACTION_LABELS[type]}</option>
                ))}
              </select>
            </div>
            <div>
              <button
                onClick={() => {
                  setEntityType('');
                  setEntityId('');
                  setActionType('');
                  setPage(0);
                  setSearchParams({});
                }}
                className="btn btn-secondary"
              >
                Сбросить
              </button>
            </div>
          </div>
        </div>

        {error && (
          <div className="error-banner" style={{ marginBottom: '1rem' }}>
            {error}
          </div>
        )}

        {/* Таблица логов */}
        {logs.length === 0 ? (
          <div className="empty-state">
            <p>История изменений не найдена</p>
          </div>
        ) : (
          <>
            <div className="audit-table-container">
              <table className="audit-table">
                <thead>
                  <tr>
                    <th>Дата/Время</th>
                    <th>Пользователь</th>
                    <th>Действие</th>
                    <th>Тип сущности</th>
                    <th>Сущность</th>
                    <th>Изменения</th>
                    <th>IP адрес</th>
                  </tr>
                </thead>
                <tbody>
                  {logs.map((log) => (
                    <tr key={log.id}>
                      <td>{formatDate(log.createdAt)}</td>
                      <td>
                        {log.username || log.userId || 'Система'}
                      </td>
                      <td>
                        <span className={`action-badge action-${log.actionType.toLowerCase()}`}>
                          {ACTION_LABELS[log.actionType]}
                        </span>
                      </td>
                      <td>{ENTITY_LABELS[log.entityType]}</td>
                      <td>
                        {log.entityName || log.entityId?.substring(0, 8) + '...' || '-'}
                      </td>
                      <td>
                        {log.changes ? (
                          <details style={{ cursor: 'pointer' }}>
                            <summary style={{ color: '#007bff', fontWeight: 'bold' }}>
                              {(() => {
                                const changes = log.changes;
                                if (changes.changedFields && Array.isArray(changes.changedFields)) {
                                  return `Показать изменения (${changes.changedFields.length} полей)`;
                                }
                                return 'Показать изменения';
                              })()}
                            </summary>
                            <div style={{ marginTop: '0.5rem', padding: '0.75rem', background: '#f8f9fa', borderRadius: '4px', fontSize: '0.9rem' }}>
                              <pre style={{ margin: 0, whiteSpace: 'pre-wrap', wordBreak: 'break-word' }}>
                                {formatChanges(log.changes)}
                              </pre>
                            </div>
                          </details>
                        ) : (
                          '-'
                        )}
                      </td>
                      <td>{log.ipAddress || '-'}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            {/* Пагинация */}
            {pagination && pagination.totalPages > 1 && (
              <div className="pagination" style={{ marginTop: '1rem', display: 'flex', justifyContent: 'center', gap: '0.5rem', alignItems: 'center' }}>
                <button
                  onClick={() => {
                    setPage(0);
                    const newParams = new URLSearchParams(searchParams);
                    newParams.set('page', '0');
                    setSearchParams(newParams);
                  }}
                  disabled={page === 0}
                  className="btn btn-sm"
                  style={{ opacity: page === 0 ? 0.5 : 1 }}
                >
                  « Первая
                </button>
                <button
                  onClick={() => {
                    setPage(page - 1);
                    const newParams = new URLSearchParams(searchParams);
                    newParams.set('page', String(page - 1));
                    setSearchParams(newParams);
                  }}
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
                  onClick={() => {
                    setPage(page + 1);
                    const newParams = new URLSearchParams(searchParams);
                    newParams.set('page', String(page + 1));
                    setSearchParams(newParams);
                  }}
                  disabled={page >= pagination.totalPages - 1}
                  className="btn btn-sm"
                  style={{ opacity: page >= pagination.totalPages - 1 ? 0.5 : 1 }}
                >
                  Следующая ›
                </button>
                <button
                  onClick={() => {
                    setPage(pagination.totalPages - 1);
                    const newParams = new URLSearchParams(searchParams);
                    newParams.set('page', String(pagination.totalPages - 1));
                    setSearchParams(newParams);
                  }}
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
    </div>
  );
}

export default AuditLogPage;
