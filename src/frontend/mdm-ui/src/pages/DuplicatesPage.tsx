import { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { duplicatesApi, modelsApi } from '../services/api';
import { DuplicateGroup, DuplicateGroupStatus, PagedResponse, Model, MergeDuplicatesRequest } from '../types';
import '../styles/DuplicatesPage.css';

const STATUS_LABELS: { [key in DuplicateGroupStatus]: string } = {
  PENDING: 'Ожидает проверки',
  REVIEWED: 'Проверено',
  MERGED: 'Объединено',
  REJECTED: 'Отклонено',
};

function DuplicatesPage() {
  const { modelId } = useParams<{ modelId: string }>();
  const navigate = useNavigate();
  const [model, setModel] = useState<Model | null>(null);
  const [groups, setGroups] = useState<DuplicateGroup[]>([]);
  const [loading, setLoading] = useState(true);
  const [detecting, setDetecting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [pagination, setPagination] = useState<{ totalElements: number; totalPages: number; number: number } | null>(null);
  const [statusFilter, setStatusFilter] = useState<DuplicateGroupStatus | ''>('');
  const [page, setPage] = useState(0);
  const [selectedGroup, setSelectedGroup] = useState<DuplicateGroup | null>(null);

  useEffect(() => {
    if (modelId) {
      loadModel();
      loadDuplicateGroups();
    }
  }, [modelId, statusFilter, page]);

  const loadModel = async () => {
    if (!modelId) return;
    try {
      const modelData = await modelsApi.getById(modelId);
      setModel(modelData);
    } catch (err) {
      console.error('Error loading model:', err);
    }
  };

  const loadDuplicateGroups = async () => {
    if (!modelId) return;
    setLoading(true);
    setError(null);
    try {
      const response: PagedResponse<DuplicateGroup> = await duplicatesApi.getDuplicateGroups(
        modelId,
        statusFilter || undefined,
        page,
        20
      );
      setGroups(response.content);
      setPagination(response.page);
    } catch (err: any) {
      const errorMessage = err.response?.data?.message || 
                          err.response?.data?.error || 
                          'Ошибка при загрузке дубликатов';
      setError(errorMessage);
      console.error('Error loading duplicate groups:', err);
    } finally {
      setLoading(false);
    }
  };

  const handleDetectDuplicates = async () => {
    if (!modelId) return;
    
    if (!window.confirm('Запустить обнаружение дубликатов? Это может занять некоторое время.')) {
      return;
    }

    setDetecting(true);
    setError(null);
    try {
      const result = await duplicatesApi.detectDuplicates(modelId);
      alert(`Обнаружено групп дубликатов: ${result.groupsCreated}`);
      await loadDuplicateGroups();
    } catch (err: any) {
      const errorMessage = err.response?.data?.message || 
                          err.response?.data?.error || 
                          'Ошибка при обнаружении дубликатов';
      setError(errorMessage);
      alert(errorMessage);
      console.error('Error detecting duplicates:', err);
    } finally {
      setDetecting(false);
    }
  };

  const formatDate = (dateString: string) => {
    return new Date(dateString).toLocaleString('ru-RU', {
      year: 'numeric',
      month: '2-digit',
      day: '2-digit',
      hour: '2-digit',
      minute: '2-digit',
    });
  };

  const formatSimilarity = (score?: number) => {
    if (score === undefined || score === null) return '-';
    return `${(score * 100).toFixed(1)}%`;
  };

  const handleSetGoldenRecord = async (recordId: string) => {
    if (!modelId || !selectedGroup) return;

    try {
      await duplicatesApi.setGoldenRecord(modelId, selectedGroup.id, recordId);
      setSelectedGoldenRecord(recordId);
      // Перезагружаем группу
      const updatedGroup = await duplicatesApi.getDuplicateGroup(modelId, selectedGroup.id);
      setSelectedGroup(updatedGroup);
    } catch (err: any) {
      const errorMessage = err.response?.data?.message || 
                          err.response?.data?.error || 
                          'Ошибка при установке золотой записи';
      alert(errorMessage);
      console.error('Error setting golden record:', err);
    }
  };

  const handleMergeDuplicates = async () => {
    if (!modelId || !selectedGroup || !selectedGoldenRecord) {
      alert('Выберите золотую запись для слияния');
      return;
    }

    if (!window.confirm(
      `Вы уверены, что хотите объединить ${selectedGroup.records.length} записей в одну? ` +
      `Дубликаты будут удалены, а их данные объединены в золотую запись.`
    )) {
      return;
    }

    setMerging(true);
    try {
      const request: MergeDuplicatesRequest = {
        goldenRecordId: selectedGoldenRecord,
        deleteDuplicates: true,
      };

      await duplicatesApi.mergeDuplicates(modelId, selectedGroup.id, request);
      alert('Дубликаты успешно объединены!');
      setSelectedGroup(null);
      setSelectedGoldenRecord(null);
      await loadDuplicateGroups();
    } catch (err: any) {
      const errorMessage = err.response?.data?.message || 
                          err.response?.data?.error || 
                          'Ошибка при объединении дубликатов';
      alert(errorMessage);
      console.error('Error merging duplicates:', err);
    } finally {
      setMerging(false);
    }
  };

  if (loading && groups.length === 0) {
    return (
      <div className="duplicates-page">
        <div className="loading">Загрузка...</div>
      </div>
    );
  }

  return (
    <div className="duplicates-page">
      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">
              Дубликаты записей
              {model && `: ${model.name}`}
            </h2>
            {model?.description && (
              <p className="card-subtitle">{model.description}</p>
            )}
          </div>
          <div className="header-actions">
            <button
              onClick={() => navigate(`/models/${modelId}/records`)}
              className="btn btn-secondary"
            >
              ← К записям
            </button>
            <button
              onClick={handleDetectDuplicates}
              className="btn btn-primary"
              disabled={detecting}
            >
              {detecting ? 'Обнаружение...' : '🔍 Обнаружить дубликаты'}
            </button>
          </div>
        </div>

        {/* Фильтры */}
        <div className="duplicates-filters" style={{ padding: '1rem', background: '#f5f5f5', borderRadius: '4px', marginBottom: '1rem' }}>
          <div style={{ display: 'flex', gap: '1rem', alignItems: 'center', flexWrap: 'wrap' }}>
            <div>
              <label style={{ display: 'block', marginBottom: '0.5rem', fontWeight: 'bold' }}>Статус:</label>
              <select
                className="form-input"
                value={statusFilter}
                onChange={(e) => {
                  setStatusFilter(e.target.value as DuplicateGroupStatus || '');
                  setPage(0);
                }}
              >
                <option value="">Все</option>
                {(Object.keys(STATUS_LABELS) as DuplicateGroupStatus[]).map(status => (
                  <option key={status} value={status}>{STATUS_LABELS[status]}</option>
                ))}
              </select>
            </div>
            <div style={{ flex: '1' }}></div>
            {pagination && (
              <div style={{ color: '#666' }}>
                Найдено групп: {pagination.totalElements}
              </div>
            )}
          </div>
        </div>

        {error && (
          <div className="error-banner" style={{ marginBottom: '1rem' }}>
            {error}
          </div>
        )}

        {/* Список групп дубликатов */}
        {groups.length === 0 ? (
          <div className="empty-state">
            <p>Группы дубликатов не найдены</p>
            <button
              onClick={handleDetectDuplicates}
              className="btn btn-primary"
              disabled={detecting}
            >
              {detecting ? 'Обнаружение...' : 'Запустить обнаружение дубликатов'}
            </button>
          </div>
        ) : (
          <>
            <div className="duplicate-groups-list">
              {groups.map((group) => (
                <div key={group.id} className="duplicate-group-card">
                  <div className="group-header">
                    <div className="group-info">
                      <h3>Группа #{group.id.substring(0, 8)}</h3>
                      <div className="group-meta">
                        <span className={`status-badge status-${group.status.toLowerCase()}`}>
                          {STATUS_LABELS[group.status]}
                        </span>
                        <span className="similarity-badge">
                          Схожесть: {formatSimilarity(group.similarityScore)}
                        </span>
                        <span className="records-count">
                          Записей: {group.records.length}
                        </span>
                      </div>
                    </div>
                    <div className="group-actions">
                      <button
                        onClick={() => setSelectedGroup(group)}
                        className="btn btn-sm btn-primary"
                      >
                        Просмотр
                      </button>
                    </div>
                  </div>
                  <div className="group-records-preview">
                    {group.records.slice(0, 3).map((record, idx) => (
                      <div key={record.id} className="record-preview">
                        {record.isGolden && <span className="golden-badge">⭐ Золотая запись</span>}
                        <div className="record-data-preview">
                          {Object.entries(record.recordData).slice(0, 3).map(([key, value]) => (
                            <div key={key} className="data-item">
                              <strong>{key}:</strong> {String(value)}
                            </div>
                          ))}
                        </div>
                      </div>
                    ))}
                    {group.records.length > 3 && (
                      <div className="more-records">... и еще {group.records.length - 3}</div>
                    )}
                  </div>
                  <div className="group-footer">
                    <span className="created-at">Создано: {formatDate(group.createdAt)}</span>
                  </div>
                </div>
              ))}
            </div>

            {/* Пагинация */}
            {pagination && pagination.totalPages > 1 && (
              <div className="pagination" style={{ marginTop: '1rem', display: 'flex', justifyContent: 'center', gap: '0.5rem', alignItems: 'center' }}>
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

      {/* Модальное окно просмотра группы */}
      {selectedGroup && (
        <div className="modal-overlay" onClick={() => setSelectedGroup(null)}>
          <div className="modal-content modal-large" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h3>Группа дубликатов #{selectedGroup.id.substring(0, 8)}</h3>
              <button
                onClick={() => setSelectedGroup(null)}
                className="btn btn-sm btn-secondary"
              >
                ×
              </button>
            </div>
            <div className="modal-body">
              <div className="group-details">
                <div className="detail-row">
                  <strong>Статус:</strong>
                  <span className={`status-badge status-${selectedGroup.status.toLowerCase()}`}>
                    {STATUS_LABELS[selectedGroup.status]}
                  </span>
                </div>
                <div className="detail-row">
                  <strong>Схожесть:</strong>
                  <span>{formatSimilarity(selectedGroup.similarityScore)}</span>
                </div>
                <div className="detail-row">
                  <strong>Количество записей:</strong>
                  <span>{selectedGroup.records.length}</span>
                </div>
                <div className="detail-row">
                  <strong>Создано:</strong>
                  <span>{formatDate(selectedGroup.createdAt)}</span>
                </div>
              </div>

              <h4 style={{ marginTop: '1.5rem', marginBottom: '1rem' }}>Записи в группе:</h4>
              {selectedGroup.status !== 'MERGED' && (
                <div style={{ marginBottom: '1rem', padding: '0.75rem', background: '#e7f3ff', borderRadius: '4px', fontSize: '0.9rem' }}>
                  <strong>Выберите золотую запись:</strong> Нажмите на кнопку "Сделать золотой" для записи, которая станет основной после слияния.
                </div>
              )}
              <div className="records-list">
                {selectedGroup.records.map((record) => {
                  const isSelected = selectedGoldenRecord === record.recordId || record.isGolden;
                  if (!selectedGoldenRecord && record.isGolden) {
                    setSelectedGoldenRecord(record.recordId);
                  }
                  return (
                    <div key={record.id} className={`record-card ${isSelected ? 'golden' : ''}`}>
                      <div className="record-header">
                        <h5>
                          {isSelected && <span className="golden-badge">⭐ Золотая запись</span>}
                          Запись #{record.recordId.substring(0, 8)}
                        </h5>
                        <div className="record-actions">
                          {selectedGroup.status !== 'MERGED' && (
                            <button
                              onClick={() => handleSetGoldenRecord(record.recordId)}
                              className="btn btn-sm"
                              style={{ 
                                background: isSelected ? '#28a745' : '#6c757d',
                                color: 'white',
                                marginRight: '0.5rem'
                              }}
                              disabled={isSelected}
                            >
                              {isSelected ? '✓ Золотая' : 'Сделать золотой'}
                            </button>
                          )}
                          <button
                            onClick={() => navigate(`/models/${modelId}/records/${record.recordId}`)}
                            className="btn btn-sm btn-link"
                          >
                            Открыть
                          </button>
                        </div>
                      </div>
                      <div className="record-data">
                        {Object.entries(record.recordData).map(([key, value]) => (
                          <div key={key} className="data-row">
                            <span className="data-key">{key}:</span>
                            <span className="data-value">{String(value)}</span>
                          </div>
                        ))}
                      </div>
                      {record.similarityDetails && (
                        <details className="similarity-details">
                          <summary>Детали схожести</summary>
                          <pre>{JSON.stringify(record.similarityDetails, null, 2)}</pre>
                        </details>
                      )}
                    </div>
                  );
                })}
              </div>
            </div>
            <div className="modal-footer">
              <button
                onClick={() => {
                  setSelectedGroup(null);
                  setSelectedGoldenRecord(null);
                }}
                className="btn btn-secondary"
                disabled={merging}
              >
                Закрыть
              </button>
              <button
                onClick={handleMergeDuplicates}
                className="btn btn-primary"
                disabled={merging || !selectedGoldenRecord || selectedGroup.status === 'MERGED'}
                title={!selectedGoldenRecord ? 'Выберите золотую запись' : selectedGroup.status === 'MERGED' ? 'Группа уже объединена' : 'Объединить дубликаты'}
              >
                {merging ? 'Объединение...' : 'Объединить в золотую запись'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}

export default DuplicatesPage;
