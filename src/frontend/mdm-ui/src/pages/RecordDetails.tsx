import { useState, useEffect } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import { recordsApi, modelsApi, taxonomiesApi, recordHierarchyApi, relationshipsApi } from '../services/api';
import { Record, Model, Attribute, AttributeType, Taxonomy, TaxonomyCategory, RecordTaxonomyAssignment, RecordHierarchyTree, RecordHierarchy, Relationship } from '../types';
import '../styles/RecordDetails.css';

function RecordDetails() {
  const { modelId, id } = useParams<{ modelId: string; id: string }>();
  const navigate = useNavigate();
  const [record, setRecord] = useState<Record | null>(null);
  const [model, setModel] = useState<Model | null>(null);
  const [taxonomies, setTaxonomies] = useState<Taxonomy[]>([]);
  const [recordCategories, setRecordCategories] = useState<RecordTaxonomyAssignment[]>([]);
  const [hierarchyTree, setHierarchyTree] = useState<RecordHierarchyTree | null>(null);
  const [parentHierarchies, setParentHierarchies] = useState<RecordHierarchy[]>([]);
  const [childHierarchies, setChildHierarchies] = useState<RecordHierarchy[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [showAssignCategory, setShowAssignCategory] = useState(false);
  const [selectedTaxonomyId, setSelectedTaxonomyId] = useState<string | null>(null);
  const [availableCategories, setAvailableCategories] = useState<TaxonomyCategory[]>([]);
  const [showHierarchy, setShowHierarchy] = useState(false);
  const [showSetParent, setShowSetParent] = useState(false);
  const [availableRecords, setAvailableRecords] = useState<Record[]>([]);
  const [relationships, setRelationships] = useState<Relationship[]>([]);

  useEffect(() => {
    if (modelId && id) {
      loadData();
    }
  }, [modelId, id]);

  const loadData = async () => {
    if (!modelId || !id) return;

    try {
      setLoading(true);
      setError(null);

      const [recordData, modelData, taxonomiesData, categoriesData] = await Promise.all([
        recordsApi.getById(modelId, id),
        modelsApi.getById(modelId),
        taxonomiesApi.getByModelId(modelId).catch(() => []),
        taxonomiesApi.getRecordCategories(id).catch(() => ({ categories: [] })),
      ]);

      setRecord(recordData);
      setModel(modelData);
      setTaxonomies(taxonomiesData);
      setRecordCategories(categoriesData.categories || []);

      // Загружаем связи записи
      try {
        const rels = await relationshipsApi.getRelationshipsByRecord(id);
        setRelationships(rels);
      } catch { setRelationships([]); }
      
      // Загружаем иерархию и списки родителей/детей отдельно, чтобы не блокировать загрузку основной страницы
      await loadHierarchyData(modelId, id);
    } catch (err: any) {
      setError(
        err.response?.data?.message ||
        err.response?.data?.error ||
        'Ошибка при загрузке записи'
      );
      console.error('Error loading record:', err);
    } finally {
      setLoading(false);
    }
  };

  const handleDeleteRecord = async () => {
    if (!modelId || !id || !record) return;

    const recordName = record.data?.name || record.data?.header || record.data?.title || 'эту запись';
    if (!window.confirm(`Вы уверены, что хотите удалить запись "${recordName}"?`)) {
      return;
    }

    try {
      await recordsApi.delete(modelId, id);
      navigate(`/models/${modelId}/records`);
    } catch (err: any) {
      const errorMessage = err.response?.data?.message || 
                          err.response?.data?.error || 
                          'Ошибка при удалении записи';
      alert(errorMessage);
      console.error('Error deleting record:', err);
    }
  };

  if (loading) {
    return (
      <div className="record-details">
        <div className="loading">Загрузка записи...</div>
      </div>
    );
  }

  if (error || !record) {
    return (
      <div className="record-details">
        <div className="error-banner">{error || 'Запись не найдена'}</div>
        <button
          onClick={() => navigate(`/models/${modelId}/records`)}
          className="btn btn-secondary"
        >
          ← Назад к записям
        </button>
      </div>
    );
  }

  if (!model) {
    return (
      <div className="record-details">
        <div className="error-banner">Модель не найдена</div>
        <button onClick={() => navigate('/')} className="btn btn-secondary">
          ← Назад к моделям
        </button>
      </div>
    );
  }

  const attributes = model.attributes || [];
  const recordData = record.data || {};

  return (
    <div className="record-details">
      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Запись: {model.name}</h2>
            <p className="card-subtitle">ID: {record.id}</p>
          </div>
          <div className="header-actions">
            <button
              onClick={() => navigate(`/models/${modelId}/records/${record.id}/versions`)}
              className="btn btn-secondary"
            >
              📜 История версий
            </button>
            <button
              onClick={() => navigate(`/models/${modelId}/records/${record.id}/edit`)}
              className="btn btn-primary"
              style={{ marginLeft: '1rem' }}
            >
              ✏️ Редактировать
            </button>
            <button
              onClick={handleDeleteRecord}
              className="btn btn-danger"
              disabled={record.status === 'deleted'}
              style={{ marginLeft: '1rem' }}
            >
              🗑️ Удалить
            </button>
            <button
              onClick={() => navigate(`/models/${modelId}/records`)}
              className="btn btn-secondary"
              style={{ marginLeft: '1rem' }}
            >
              ← Назад к записям
            </button>
          </div>
        </div>

        <div className="record-info">
          <div className="info-item">
            <strong>ID записи:</strong> {record.id}
          </div>
          <div className="info-item">
            <strong>Модель:</strong> {model.name}
          </div>
          <div className="info-item">
            <strong>Версия:</strong> {record.version}
          </div>
          <div className="info-item">
            <strong>Статус:</strong>{' '}
            <span className={`status-badge status-${record.status}`}>
              {record.status}
            </span>
          </div>
          <div className="info-item">
            <strong>Создано:</strong>{' '}
            {new Date(record.createdAt).toLocaleString('ru-RU')}
          </div>
          {record.updatedAt && (
            <div className="info-item">
              <strong>Обновлено:</strong>{' '}
              {new Date(record.updatedAt).toLocaleString('ru-RU')}
            </div>
          )}
        </div>

        <div className="record-data-section">
          <h3>Данные записи</h3>

          {attributes.length === 0 ? (
            <div className="empty-state">
              <p>В модели нет атрибутов</p>
            </div>
          ) : (
            <table className="record-data-table">
              <thead>
                <tr>
                  <th>Атрибут</th>
                  <th>Тип</th>
                  <th>Значение</th>
                </tr>
              </thead>
              <tbody>
                {attributes.map((attr) => {
                  const value = recordData[attr.name];
                  return (
                    <tr key={attr.id}>
                      <td>
                        <strong>{attr.name}</strong>
                        {attr.required && (
                          <span className="required-badge">*</span>
                        )}
                      </td>
                      <td>
                        <span className="badge badge-primary">{attr.type}</span>
                        {attr.unit && (
                          <span className="unit-text"> ({attr.unit})</span>
                        )}
                      </td>
                      <td className="record-value">
                        {renderValue(value, attr.type, attr)}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          )}

          {/* Показываем также все поля из data, которые могут не быть в атрибутах */}
          {Object.keys(recordData).length > 0 && (
            <div className="record-raw-data">
              <h4>Все данные (JSON)</h4>
              <pre className="json-preview">
                {JSON.stringify(recordData, null, 2)}
              </pre>
            </div>
          )}
        </div>

        {/* Связанные записи */}
        {relationships.length > 0 && (
          <div className="record-relationships-section" style={{ marginTop: '2rem' }}>
            <h3>Связанные записи</h3>
            <div className="table-container">
              <table className="table">
                <thead>
                  <tr>
                    <th>Тип связи</th>
                    <th>Направление</th>
                    <th>Связанная запись</th>
                    <th>Действия</th>
                  </tr>
                </thead>
                <tbody>
                  {relationships.map((rel) => {
                    const isSource = rel.sourceRecordId === id;
                    const linkedRecordId = isSource ? rel.targetRecordId : rel.sourceRecordId;
                    const linkedRecordName = isSource ? (rel.targetRecordName || linkedRecordId) : (rel.sourceRecordName || linkedRecordId);
                    const dirLabel = rel.direction === 'BIDIRECTIONAL' ? '↔' : isSource ? '→' : '←';
                    return (
                      <tr key={rel.id}>
                        <td>{rel.relationshipType?.name || 'N/A'}</td>
                        <td>{dirLabel} {rel.direction === 'BIDIRECTIONAL' ? 'Двусторонняя' : isSource ? 'Исходящая' : 'Входящая'}</td>
                        <td>
                          <strong>{linkedRecordName}</strong>
                        </td>
                        <td>
                          <button
                            className="btn btn-secondary btn-sm"
                            onClick={() => {
                              const linkedModelId = isSource ? rel.targetModelId : rel.sourceModelId;
                              if (linkedModelId) {
                                navigate(`/models/${linkedModelId}/records/${linkedRecordId}`);
                              } else {
                                alert('ID модели связанной записи не найден.');
                              }
                            }}
                          >
                            Открыть
                          </button>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          </div>
        )}

        {/* Раздел таксономий - показываем всегда */}
        <div className="record-taxonomies-section" style={{ marginTop: '2rem' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1rem' }}>
            <h3>Классификация по таксономиям</h3>
            {taxonomies.length > 0 ? (
              <button
                onClick={() => {
                  setShowAssignCategory(true);
                  setSelectedTaxonomyId(null);
                  setAvailableCategories([]);
                }}
                className="btn btn-primary"
              >
                + Привязать к категории
              </button>
            ) : (
              <span style={{ color: '#7f8c8d', fontSize: '0.9rem' }}>
                Создайте таксономию для модели, чтобы классифицировать записи
              </span>
            )}
          </div>

          {taxonomies.length === 0 ? (
            <div className="empty-state">
              <p>Для этой модели нет таксономий. Создайте таксономию в деталях модели, чтобы классифицировать записи.</p>
            </div>
          ) : recordCategories.length === 0 ? (
            <div className="empty-state">
              <p>Запись не привязана ни к одной категории. Нажмите "+ Привязать к категории" для добавления.</p>
            </div>
          ) : (
            <div className="table-container">
              <table className="table">
                <thead>
                  <tr>
                    <th>Таксономия</th>
                    <th>Категория</th>
                    <th>Действия</th>
                  </tr>
                </thead>
                <tbody>
                  {recordCategories.map((assignment) => (
                    <tr key={assignment.id}>
                      <td>{assignment.taxonomyName}</td>
                      <td>{assignment.categoryName}</td>
                      <td>
                        <button
                          onClick={async () => {
                            if (window.confirm(`Удалить привязку к категории "${assignment.categoryName}"?`)) {
                              try {
                                await taxonomiesApi.removeRecordFromCategory(record!.id, assignment.categoryId);
                                loadData();
                              } catch (err: any) {
                                alert('Ошибка при удалении привязки');
                                console.error('Error removing assignment:', err);
                              }
                            }
                          }}
                          className="btn btn-sm btn-danger"
                        >
                          Удалить
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}

          {/* Форма привязки к категории */}
          {showAssignCategory && (
            <div className="card" style={{ marginTop: '1.5rem', padding: '1.5rem', backgroundColor: '#f8f9fa' }}>
              <h4>Привязать запись к категории</h4>
              <div className="form-group">
                <label className="form-label">Выберите таксономию</label>
                <select
                  className="form-input"
                  value={selectedTaxonomyId || ''}
                  onChange={async (e) => {
                    const taxonomyId = e.target.value;
                    setSelectedTaxonomyId(taxonomyId);
                    if (taxonomyId) {
                      try {
                        const categories = await taxonomiesApi.getCategories(taxonomyId, true);
                        setAvailableCategories(categories);
                      } catch (err) {
                        console.error('Error loading categories:', err);
                        setAvailableCategories([]);
                      }
                    } else {
                      setAvailableCategories([]);
                    }
                  }}
                >
                  <option value="">-- Выберите таксономию --</option>
                  {taxonomies.map((tax) => (
                    <option key={tax.id} value={tax.id}>
                      {tax.name}
                    </option>
                  ))}
                </select>
              </div>

              {selectedTaxonomyId && availableCategories.length > 0 && (
                <div className="form-group">
                  <label className="form-label">Выберите категорию</label>
                  <CategorySelect
                    categories={availableCategories}
                    assignedCategoryIds={recordCategories.map(c => c.categoryId)}
                    onSelect={async (categoryId: string) => {
                      try {
                        await taxonomiesApi.assignRecordToCategory(record!.id, { categoryId });
                        setShowAssignCategory(false);
                        loadData();
                      } catch (err: any) {
                        alert(err.response?.data?.message || 'Ошибка при привязке к категории');
                        console.error('Error assigning category:', err);
                      }
                    }}
                  />
                </div>
              )}

              <div className="form-actions">
                <button
                  onClick={() => {
                    setShowAssignCategory(false);
                    setSelectedTaxonomyId(null);
                    setAvailableCategories([]);
                  }}
                  className="btn btn-secondary"
                >
                  Отмена
                </button>
              </div>
            </div>
          )}
        </div>

        {/* Раздел иерархий */}
        <div className="record-hierarchy-section" style={{ marginTop: '2rem' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1rem' }}>
            <h3>Иерархия записей</h3>
            <div>
              <button
                onClick={() => {
                  setShowHierarchy(!showHierarchy);
                  if (!showHierarchy && hierarchyTree === null) {
                    loadHierarchyData();
                  }
                }}
                className="btn btn-info"
                style={{ marginRight: '0.5rem' }}
              >
                {showHierarchy ? 'Скрыть' : 'Показать'} иерархию
              </button>
              <button
                onClick={async () => {
                  try {
                    const recordsResponse = await recordsApi.getByModelId(modelId!);
                    const records = Array.isArray(recordsResponse) ? recordsResponse : recordsResponse.content || [];
                    // Фильтруем удаленные записи и текущую запись
                    const available = records.filter(r => r.id !== id && r.status !== 'deleted');
                    setAvailableRecords(available);
                    setShowSetParent(true);
                  } catch (err) {
                    alert('Ошибка при загрузке записей');
                    console.error('Error loading records:', err);
                  }
                }}
                className="btn btn-primary"
              >
                + Установить родителя
              </button>
            </div>
          </div>

          {showHierarchy && (
            <div className="card" style={{ padding: '1.5rem', backgroundColor: '#f8f9fa' }}>
              {hierarchyTree && (
                <div style={{ marginBottom: '1rem' }}>
                  <strong>Уровень в иерархии:</strong> {hierarchyTree.level}
                  {hierarchyTree.hierarchyType && hierarchyTree.hierarchyType !== 'default' && (
                    <span style={{ marginLeft: '1rem', color: '#7f8c8d' }}>
                      Тип: {hierarchyTree.hierarchyType}
                    </span>
                  )}
                </div>
              )}

              {/* Двухпанельное представление, как в Pimcore: слева родители, справа дети */}
              <div style={{ display: 'flex', gap: '2rem', alignItems: 'flex-start' }}>
                {/* Левая панель — где запись является дочерней (её родители) */}
                <div style={{ flex: 1 }}>
                  <h4>Родители записи</h4>
                  {parentHierarchies.length === 0 ? (
                    <div style={{ color: '#7f8c8d', fontSize: '0.9rem' }}>
                      У записи нет родителей в иерархии.
                    </div>
                  ) : (
                    <ul style={{ listStyle: 'none', paddingLeft: 0, marginTop: '0.5rem' }}>
                      {parentHierarchies.map((h) => (
                        <li
                          key={h.id}
                          style={{
                            marginBottom: '0.35rem',
                            padding: '0.4rem 0.6rem',
                            backgroundColor: '#ecf0f1',
                            borderRadius: '4px',
                            cursor: 'pointer',
                          }}
                          onClick={() => navigate(`/models/${modelId}/records/${h.parentRecordId}`)}
                        >
                          Родитель: {h.parentRecordId?.substring(0, 8)}... (уровень {h.level})
                        </li>
                      ))}
                    </ul>
                  )}
                </div>

                {/* Правая панель — где запись выступает родителем (её дети) */}
                <div style={{ flex: 1 }}>
                  <h4>Дочерние записи</h4>
                  {childHierarchies.length === 0 ? (
                    <div style={{ color: '#7f8c8d', fontSize: '0.9rem' }}>
                      Для этой записи нет дочерних элементов.
                    </div>
                  ) : (
                    <ul style={{ listStyle: 'none', paddingLeft: 0, marginTop: '0.5rem' }}>
                      {childHierarchies.map((h) => (
                        <li
                          key={h.id}
                          style={{
                            marginBottom: '0.35rem',
                            padding: '0.4rem 0.6rem',
                            backgroundColor: '#ecf0f1',
                            borderRadius: '4px',
                            cursor: 'pointer',
                          }}
                          onClick={() => navigate(`/models/${modelId}/records/${h.recordId}`)}
                        >
                          Ребёнок: {h.recordId.substring(0, 8)}... (уровень {h.level})
                        </li>
                      ))}
                    </ul>
                  )}
                </div>
              </div>

              {parentHierarchies.length > 0 && (
                <div style={{ marginTop: '1rem' }}>
                  <button
                    onClick={async () => {
                      if (window.confirm('Удалить связь с родителем?')) {
                        try {
                          await recordHierarchyApi.removeParent(modelId!, id!);
                          await loadData();
                          setShowHierarchy(false);
                        } catch (err: any) {
                          alert(err.response?.data?.message || 'Ошибка при удалении связи');
                          console.error('Error removing parent:', err);
                        }
                      }
                    }}
                    className="btn btn-sm btn-danger"
                  >
                    Удалить связь с родителем
                  </button>
                </div>
              )}
            </div>
          )}

          {showHierarchy && !hierarchyTree && parentHierarchies.length === 0 && childHierarchies.length === 0 && (
            <div className="empty-state">
              <p>Запись не участвует в иерархии.</p>
            </div>
          )}

          {/* Форма установки родителя */}
          {showSetParent && (
            <div className="card" style={{ marginTop: '1.5rem', padding: '1.5rem', backgroundColor: '#f8f9fa' }}>
              <h4>Установить родителя для записи</h4>
              <div className="form-group">
                <label className="form-label">Выберите родительскую запись</label>
                <select
                  className="form-input"
                  onChange={async (e) => {
                    const parentId = e.target.value;
                    if (parentId) {
                      try {
                        await recordHierarchyApi.setParent(modelId!, id!, { parentRecordId: parentId });
                        setShowSetParent(false);
                        setAvailableRecords([]);
                        // Перезагружаем данные, включая иерархию
                        await loadData();
                        setShowHierarchy(true);
                      } catch (err: any) {
                        alert(err.response?.data?.message || 'Ошибка при установке родителя');
                        console.error('Error setting parent:', err);
                      }
                    }
                  }}
                >
                  <option value="">-- Выберите родительскую запись --</option>
                  {availableRecords.map((r) => {
                    const recordName = r.data?.header || r.data?.name || r.data?.title || r.data?.ИМя || `Запись ${r.id.substring(0, 8)}`;
                    return (
                      <option key={r.id} value={r.id}>
                        {recordName}
                      </option>
                    );
                  })}
                </select>
              </div>

              <div className="form-actions">
                <button
                  onClick={() => {
                    setShowSetParent(false);
                    setAvailableRecords([]);
                  }}
                  className="btn btn-secondary"
                >
                  Отмена
                </button>
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );

  async function loadHierarchyData(currentModelId?: string, currentId?: string) {
    const mId = currentModelId || modelId;
    const rId = currentId || id;
    if (!mId || !rId) return;

    try {
      const [tree, parents, children] = await Promise.all([
        recordHierarchyApi.getHierarchyTree(mId, rId).catch(() => null),
        recordHierarchyApi.getParents(mId, rId).catch(() => []),
        recordHierarchyApi.getChildren(mId, rId).catch(() => []),
      ]);

      setHierarchyTree(tree);
      setParentHierarchies(parents);
      setChildHierarchies(children);
    } catch (err) {
      console.error('Error loading hierarchy data:', err);
      setHierarchyTree(null);
      setParentHierarchies([]);
      setChildHierarchies([]);
    }
  }

  function renderValue(value: any, type: string, attribute?: Attribute) {
    if (value === undefined || value === null) {
      return <span className="empty-value">—</span>;
    }

    switch (type) {
      case 'BOOLEAN':
        return (
          <span className={`badge ${value ? 'badge-success' : 'badge-secondary'}`}>
            {value ? 'Да' : 'Нет'}
          </span>
        );

      case 'REFERENCE':
        if (attribute?.referenceModelId && typeof value === 'string') {
          return (
            <ReferenceValue
              referenceModelId={attribute.referenceModelId}
              recordId={value}
              navigate={navigate}
            />
          );
        }
        return <span className="reference-value-simple">{String(value)}</span>;

      case 'REFERENCE_ARRAY':
        if (Array.isArray(value) && attribute?.referenceModelId) {
          return (
            <div className="array-value">
              {value.map((item, index) => (
                <ReferenceValue
                  key={index}
                  referenceModelId={attribute.referenceModelId}
                  recordId={String(item)}
                  navigate={navigate}
                />
              ))}
            </div>
          );
        }
        if (Array.isArray(value)) {
          return (
            <div className="array-value">
              {value.map((item, index) => (
                <span key={index} className="array-item">
                  {String(item)}
                </span>
              ))}
            </div>
          );
        }
        return <span>{String(value)}</span>;

      case 'COMPOSITE':
        if (typeof value === 'object') {
          return (
            <pre className="composite-value">
              {JSON.stringify(value, null, 2)}
            </pre>
          );
        }
        return <span>{String(value)}</span>;

      default:
        return <span>{String(value)}</span>;
    }
  }
}

// Компонент для отображения связанной записи с переходом
function ReferenceValue({
  referenceModelId,
  recordId,
  navigate,
}: {
  referenceModelId: string;
  recordId: string;
  navigate: (path: string) => void;
}) {
  const [record, setRecord] = useState<Record | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    loadRecord();
  }, [referenceModelId, recordId]);

  const loadRecord = async () => {
    try {
      setLoading(true);
      const data = await recordsApi.getById(referenceModelId, recordId);
      setRecord(data);
    } catch (error) {
      console.error('Error loading reference record:', error);
      setRecord(null);
    } finally {
      setLoading(false);
    }
  };

  const getHeaderValue = (record: Record): string => {
    const data = record.data || {};
    if (data.header) return String(data.header);
    if (data.name) return String(data.name);
    if (data.title) return String(data.title);
    
    for (const key in data) {
      const val = data[key];
      if (typeof val === 'string' && val.trim() !== '') {
        return val;
      }
    }
    
    return record.id.substring(0, 8) + '...';
  };

  if (loading) {
    return <span className="reference-value-loading">Загрузка...</span>;
  }

  if (!record || record.status === 'deleted') {
    return (
      <span className="reference-value-error">
        {recordId.substring(0, 8)}... (не найдена)
      </span>
    );
  }

  return (
    <span
      className="reference-value-link"
      onClick={() => navigate(`/models/${referenceModelId}/records/${recordId}`)}
      title="Перейти к записи"
    >
      {getHeaderValue(record)}
      <span className="reference-value-id"> ({recordId.substring(0, 8)}...)</span>
    </span>
  );
}

// Компонент для выбора категории с древовидной структурой
function CategorySelect({
  categories,
  assignedCategoryIds,
  onSelect,
  level = 0,
}: {
  categories: TaxonomyCategory[];
  assignedCategoryIds: string[];
  onSelect: (categoryId: string) => void;
  level?: number;
}) {
  return (
    <div style={{ marginLeft: `${level * 20}px` }}>
      {categories.map((category) => {
        const isAssigned = assignedCategoryIds.includes(category.id);
        return (
          <div key={category.id} style={{ marginBottom: '0.5rem' }}>
            <button
              type="button"
              onClick={() => onSelect(category.id)}
              disabled={isAssigned}
              className="btn btn-sm"
              style={{
                backgroundColor: isAssigned ? '#95a5a6' : '#3498db',
                color: 'white',
                marginRight: '0.5rem',
              }}
            >
              {isAssigned ? '✓ Привязана' : 'Выбрать'}
            </button>
            <span style={{ fontWeight: level === 0 ? 'bold' : 'normal' }}>
              {category.name} {category.description && `(${category.description})`}
            </span>
            {category.children && category.children.length > 0 && (
              <CategorySelect
                categories={category.children}
                assignedCategoryIds={assignedCategoryIds}
                onSelect={onSelect}
                level={level + 1}
              />
            )}
          </div>
        );
      })}
    </div>
  );
}

export default RecordDetails;
