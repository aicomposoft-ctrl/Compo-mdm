import { useState, useEffect } from 'react';
import { useParams, Link } from 'react-router-dom';
import { rawDataApi, dataSourcesApi } from '../services/api';
import { RawDataRecord, RawDataRecordStatus, DataSource, PagedResponse } from '../types';

const STATUS_LABELS: { [key in RawDataRecordStatus]: string } = {
  PENDING: 'Ожидает',
  PROCESSING: 'Обрабатывается',
  PROCESSED: 'Обработано',
  ERROR: 'Ошибка',
  SKIPPED: 'Пропущено',
};

const STATUS_COLORS: { [key in RawDataRecordStatus]: string } = {
  PENDING: '#ffc107',
  PROCESSING: '#17a2b8',
  PROCESSED: '#28a745',
  ERROR: '#dc3545',
  SKIPPED: '#6c757d',
};

function RawDataPage() {
  const { dataSourceId } = useParams<{ dataSourceId?: string }>();
  const [rawDataRecords, setRawDataRecords] = useState<RawDataRecord[]>([]);
  const [dataSource, setDataSource] = useState<DataSource | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [page, setPage] = useState(0);
  const [pagination, setPagination] = useState<any>(null);
  const [statusFilter, setStatusFilter] = useState<RawDataRecordStatus | ''>('');
  const [search, setSearch] = useState('');
  const [selectedRecord, setSelectedRecord] = useState<RawDataRecord | null>(null);

  useEffect(() => {
    if (dataSourceId) {
      loadDataSource();
    }
    loadRawDataRecords();
  }, [page, statusFilter, search, dataSourceId]);

  const loadDataSource = async () => {
    if (!dataSourceId) return;
    try {
      const ds = await dataSourcesApi.getById(dataSourceId);
      setDataSource(ds);
    } catch (err: any) {
      console.error('Error loading data source:', err);
    }
  };

  const loadRawDataRecords = async () => {
    setLoading(true);
    setError(null);
    try {
      const response = await rawDataApi.getAll(
        page,
        20,
        dataSourceId || undefined,
        statusFilter || undefined,
        search || undefined
      );
      setRawDataRecords(response.content);
      setPagination(response.page);
    } catch (err: any) {
      const errorMessage = err.response?.data?.message || 
                          err.response?.data?.error || 
                          'Ошибка при загрузке необработанных данных';
      setError(errorMessage);
      console.error('Error loading raw data records:', err);
    } finally {
      setLoading(false);
    }
  };

  const formatDate = (dateString?: string) => {
    if (!dateString) return '-';
    return new Date(dateString).toLocaleString('ru-RU');
  };

  if (loading && rawDataRecords.length === 0) {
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
            <h2 className="card-title">
              Необработанные данные
              {dataSource && `: ${dataSource.name}`}
            </h2>
            {dataSource?.description && (
              <p className="card-subtitle">{dataSource.description}</p>
            )}
          </div>
          <div>
            {dataSourceId && (
              <Link to={`/data-sources`} className="btn btn-secondary">
                ← К источникам данных
              </Link>
            )}
            {!dataSourceId && (
              <Link to="/data-sources" className="btn btn-secondary">
                ← К источникам данных
              </Link>
            )}
          </div>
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
                placeholder="Поиск в данных..."
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                onBlur={() => {
                  setPage(0);
                  loadRawDataRecords();
                }}
                onKeyPress={(e) => {
                  if (e.key === 'Enter') {
                    setPage(0);
                    loadRawDataRecords();
                  }
                }}
              />
            </div>
            <div>
              <select
                className="form-input"
                value={statusFilter}
                onChange={(e) => {
                  setStatusFilter(e.target.value as RawDataRecordStatus || '');
                  setPage(0);
                }}
              >
                <option value="">Все статусы</option>
                {(Object.keys(STATUS_LABELS) as RawDataRecordStatus[]).map(status => (
                  <option key={status} value={status}>{STATUS_LABELS[status]}</option>
                ))}
              </select>
            </div>
          </div>
        </div>

        {/* Таблица */}
        {rawDataRecords.length === 0 ? (
          <div style={{ padding: '2rem', textAlign: 'center' }}>
            <p>Записи необработанных данных не найдены</p>
          </div>
        ) : (
          <>
            <div style={{ overflowX: 'auto' }}>
              <table style={{ width: '100%', borderCollapse: 'collapse', background: 'white' }}>
                <thead>
                  <tr style={{ background: '#f8f9fa', borderBottom: '2px solid #dee2e6' }}>
                    <th style={{ padding: '0.75rem', textAlign: 'left' }}>ID</th>
                    <th style={{ padding: '0.75rem', textAlign: 'left' }}>Источник</th>
                    <th style={{ padding: '0.75rem', textAlign: 'left' }}>Статус</th>
                    <th style={{ padding: '0.75rem', textAlign: 'left' }}>Данные</th>
                    <th style={{ padding: '0.75rem', textAlign: 'left' }}>Обработано</th>
                    <th style={{ padding: '0.75rem', textAlign: 'left' }}>Создано</th>
                    <th style={{ padding: '0.75rem', textAlign: 'left' }}>Действия</th>
                  </tr>
                </thead>
                <tbody>
                  {rawDataRecords.map((record) => (
                    <tr key={record.id} style={{ borderBottom: '1px solid #dee2e6' }}>
                      <td style={{ padding: '0.75rem', fontFamily: 'monospace', fontSize: '0.875rem' }}>
                        {record.id.substring(0, 8)}...
                      </td>
                      <td style={{ padding: '0.75rem' }}>
                        {record.dataSourceName}
                      </td>
                      <td style={{ padding: '0.75rem' }}>
                        <span
                          style={{
                            padding: '0.25rem 0.5rem',
                            borderRadius: '4px',
                            background: STATUS_COLORS[record.status],
                            color: 'white',
                            fontWeight: 'bold',
                            fontSize: '0.875rem',
                          }}
                        >
                          {STATUS_LABELS[record.status]}
                        </span>
                      </td>
                      <td style={{ padding: '0.75rem', maxWidth: '300px' }}>
                        <div style={{ 
                          overflow: 'hidden', 
                          textOverflow: 'ellipsis', 
                          whiteSpace: 'nowrap',
                          fontFamily: 'monospace',
                          fontSize: '0.875rem'
                        }}>
                          {JSON.stringify(record.rawData).substring(0, 100)}
                          {JSON.stringify(record.rawData).length > 100 && '...'}
                        </div>
                      </td>
                      <td style={{ padding: '0.75rem' }}>
                        {record.processedRecordId ? (
                          <Link 
                            to={`/models/${record.metadata?.modelId || ''}/records/${record.processedRecordId}`}
                            className="btn btn-sm btn-link"
                          >
                            {record.processedRecordId.substring(0, 8)}...
                          </Link>
                        ) : (
                          '-'
                        )}
                      </td>
                      <td style={{ padding: '0.75rem' }}>{formatDate(record.createdAt)}</td>
                      <td style={{ padding: '0.75rem' }}>
                        <button
                          onClick={() => setSelectedRecord(record)}
                          className="btn btn-sm btn-link"
                        >
                          Просмотр
                        </button>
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

      {/* Модальное окно просмотра */}
      {selectedRecord && (
        <div className="modal-overlay" onClick={() => setSelectedRecord(null)}>
          <div className="modal-content modal-large" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h3>Запись необработанных данных</h3>
              <button onClick={() => setSelectedRecord(null)} className="btn btn-sm btn-secondary">×</button>
            </div>
            <div className="modal-body">
              <div style={{ marginBottom: '1rem' }}>
                <strong>ID:</strong> {selectedRecord.id}
              </div>
              <div style={{ marginBottom: '1rem' }}>
                <strong>Источник:</strong> {selectedRecord.dataSourceName}
              </div>
              <div style={{ marginBottom: '1rem' }}>
                <strong>Статус:</strong>{' '}
                <span
                  style={{
                    padding: '0.25rem 0.5rem',
                    borderRadius: '4px',
                    background: STATUS_COLORS[selectedRecord.status],
                    color: 'white',
                    fontWeight: 'bold',
                  }}
                >
                  {STATUS_LABELS[selectedRecord.status]}
                </span>
              </div>
              {selectedRecord.errorMessage && (
                <div style={{ marginBottom: '1rem', padding: '0.75rem', background: '#f8d7da', borderRadius: '4px' }}>
                  <strong>Ошибка:</strong> {selectedRecord.errorMessage}
                </div>
              )}
              {selectedRecord.processedRecordId && (
                <div style={{ marginBottom: '1rem' }}>
                  <strong>Обработанная запись:</strong>{' '}
                  <Link to={`/models/${selectedRecord.metadata?.modelId || ''}/records/${selectedRecord.processedRecordId}`}>
                    {selectedRecord.processedRecordId}
                  </Link>
                </div>
              )}
              <div style={{ marginBottom: '1rem' }}>
                <strong>Исходные данные:</strong>
                <pre style={{ 
                  background: '#f5f5f5', 
                  padding: '1rem', 
                  borderRadius: '4px', 
                  overflow: 'auto',
                  maxHeight: '400px',
                  marginTop: '0.5rem'
                }}>
                  {JSON.stringify(selectedRecord.rawData, null, 2)}
                </pre>
              </div>
              {selectedRecord.metadata && (
                <div style={{ marginBottom: '1rem' }}>
                  <strong>Метаданные:</strong>
                  <pre style={{ 
                    background: '#f5f5f5', 
                    padding: '1rem', 
                    borderRadius: '4px', 
                    overflow: 'auto',
                    maxHeight: '200px',
                    marginTop: '0.5rem'
                  }}>
                    {JSON.stringify(selectedRecord.metadata, null, 2)}
                  </pre>
                </div>
              )}
              {selectedRecord.processingMetadata && (
                <div style={{ marginBottom: '1rem' }}>
                  <strong>Метаданные обработки:</strong>
                  <pre style={{ 
                    background: '#f5f5f5', 
                    padding: '1rem', 
                    borderRadius: '4px', 
                    overflow: 'auto',
                    maxHeight: '200px',
                    marginTop: '0.5rem'
                  }}>
                    {JSON.stringify(selectedRecord.processingMetadata, null, 2)}
                  </pre>
                </div>
              )}
              <div style={{ marginBottom: '1rem' }}>
                <strong>Создано:</strong> {formatDate(selectedRecord.createdAt)}
              </div>
              {selectedRecord.processedAt && (
                <div style={{ marginBottom: '1rem' }}>
                  <strong>Обработано:</strong> {formatDate(selectedRecord.processedAt)}
                </div>
              )}
            </div>
            <div className="modal-footer">
              <button onClick={() => setSelectedRecord(null)} className="btn btn-secondary">
                Закрыть
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}

export default RawDataPage;
