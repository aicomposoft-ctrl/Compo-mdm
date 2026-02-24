import { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { recordsApi, modelsApi } from '../services/api';
import { Model, Attribute, AttributeType, UpdateRecordRequest, Record } from '../types';
import ReferenceSelect from '../components/ReferenceSelect';
import ReferenceArraySelect from '../components/ReferenceArraySelect';
import '../styles/CreateRecord.css';

function EditRecord() {
  const { modelId, id } = useParams<{ modelId: string; id: string }>();
  const navigate = useNavigate();
  const [model, setModel] = useState<Model | null>(null);
  const [record, setRecord] = useState<Record | null>(null);
  const [loading, setLoading] = useState(false);
  const [loadingData, setLoadingData] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [formData, setFormData] = useState<{ [key: string]: any }>({});
  const [touched, setTouched] = useState<{ [key: string]: boolean }>({});
  const [fieldErrors, setFieldErrors] = useState<{ [key: string]: string }>({});

  useEffect(() => {
    if (modelId && id) {
      loadData();
    }
  }, [modelId, id]);

  const loadData = async () => {
    if (!modelId || !id) return;

    try {
      setLoadingData(true);
      setError(null);
      
      const [modelData, recordData] = await Promise.all([
        modelsApi.getById(modelId),
        recordsApi.getById(modelId, id),
      ]);

      setModel(modelData);
      setRecord(recordData);

      // Инициализируем форму данными записи
      if (recordData.data) {
        const initialData: { [key: string]: any } = { ...recordData.data };
        // Преобразуем INTEGER значения в строки для сохранения точности
        modelData.attributes?.forEach((attr) => {
          if (attr.type === AttributeType.INTEGER && initialData[attr.name] !== undefined && initialData[attr.name] !== null) {
            initialData[attr.name] = String(initialData[attr.name]);
          }
        });
        setFormData(initialData);
      }
    } catch (err: any) {
      setError(
        err.response?.data?.message ||
        err.response?.data?.error ||
        'Ошибка при загрузке данных'
      );
      console.error('Error loading data:', err);
    } finally {
      setLoadingData(false);
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();

    // Валидация на клиенте
    const errors: { [key: string]: string } = {};
    model?.attributes?.forEach((attr) => {
      if (attr.required && (formData[attr.name] === undefined || formData[attr.name] === '')) {
        errors[attr.name] = `Поле '${attr.name}' обязательно для заполнения`;
      }
    });

    if (Object.keys(errors).length > 0) {
      setFieldErrors(errors);
      // Помечаем поля с ошибками как touched
      const allTouched: { [key: string]: boolean } = {};
      Object.keys(errors).forEach((field) => {
        allTouched[field] = true;
      });
      setTouched(allTouched);
      setError('Пожалуйста, исправьте ошибки в форме');
      return;
    }

    try {
      setLoading(true);
      setError(null);
      setFieldErrors({});

      // Преобразуем строковые значения INTEGER в числа перед отправкой
      const processedData: { [key: string]: any } = { ...formData };
      model?.attributes?.forEach((attr) => {
        if (attr.type === AttributeType.INTEGER && processedData[attr.name] !== undefined && processedData[attr.name] !== null) {
          const strValue = String(processedData[attr.name]);
          if (strValue !== '') {
            // Используем Number() для преобразования, но проверяем на безопасность
            const numValue = Number(strValue);
            if (!isNaN(numValue) && isFinite(numValue)) {
              processedData[attr.name] = numValue;
            }
          }
        }
      });

      const request: UpdateRecordRequest = {
        data: processedData,
      };

      const updatedRecord = await recordsApi.update(modelId!, id!, request);
      navigate(`/models/${modelId}/records/${id}`);
    } catch (err: any) {
      const errorData = err.response?.data;
      
      // Парсим структурированные ошибки по полям
      if (errorData?.errors && typeof errorData.errors === 'object') {
        const fieldErrorsMap: Record<string, string> = {};
        Object.keys(errorData.errors).forEach((field) => {
          fieldErrorsMap[field] = errorData.errors[field];
        });
        setFieldErrors(fieldErrorsMap);
        
        // Помечаем поля с ошибками как touched
        const touchedMap: Record<string, boolean> = {};
        Object.keys(fieldErrorsMap).forEach((field) => {
          touchedMap[field] = true;
        });
        setTouched(touchedMap);
        
        // Общее сообщение об ошибке
        setError(errorData.message || 'Пожалуйста, исправьте ошибки в форме');
      } else if (errorData?.message) {
        setError(errorData.message);
      } else {
        setError('Ошибка при обновлении записи');
      }
      console.error('Error updating record:', err);
    } finally {
      setLoading(false);
    }
  };

  const handleFieldChange = (attributeName: string, value: any) => {
    setFormData({ ...formData, [attributeName]: value });
    setTouched({ ...touched, [attributeName]: true });
    // Очищаем ошибку для этого поля при изменении
    if (fieldErrors[attributeName]) {
      const newErrors = { ...fieldErrors };
      delete newErrors[attributeName];
      setFieldErrors(newErrors);
    }
  };

  const handleBlur = (field: string) => {
    setTouched({ ...touched, [field]: true });
  };

  const renderField = (attribute: Attribute) => {
    const value = formData[attribute.name];
    const hasError = touched[attribute.name] && fieldErrors[attribute.name];
    const isRequired = attribute.required;

    switch (attribute.type) {
      case AttributeType.STRING:
        return (
          <input
            type="text"
            className={`form-input ${hasError ? 'form-input-error' : ''}`}
            value={value || ''}
            onChange={(e) => handleFieldChange(attribute.name, e.target.value)}
            onBlur={() => handleBlur(attribute.name)}
            placeholder={attribute.description || `Введите ${attribute.name}`}
            required={isRequired}
          />
        );

      case AttributeType.INTEGER:
        // Храним как строку для сохранения точности больших чисел
        const intValue = value !== undefined && value !== null ? String(value) : '';
        return (
          <input
            type="text"
            inputMode="numeric"
            pattern="[0-9]*"
            className={`form-input ${hasError ? 'form-input-error' : ''}`}
            value={intValue}
            onChange={(e) => {
              const inputValue = e.target.value;
              // Разрешаем только цифры и пустую строку
              if (inputValue === '' || /^-?\d+$/.test(inputValue)) {
                handleFieldChange(attribute.name, inputValue === '' ? undefined : inputValue);
              }
            }}
            onBlur={() => handleBlur(attribute.name)}
            placeholder={attribute.description || `Введите ${attribute.name}`}
            required={isRequired}
          />
        );

      case AttributeType.FLOAT:
        return (
          <input
            type="number"
            step="any"
            className={`form-input ${hasError ? 'form-input-error' : ''}`}
            value={value || ''}
            onChange={(e) => handleFieldChange(attribute.name, e.target.value ? parseFloat(e.target.value) : undefined)}
            onBlur={() => handleBlur(attribute.name)}
            placeholder={attribute.description || `Введите ${attribute.name}`}
            required={isRequired}
          />
        );

      case AttributeType.BOOLEAN:
        return (
          <label className="checkbox-label">
            <input
              type="checkbox"
              checked={value || false}
              onChange={(e) => handleFieldChange(attribute.name, e.target.checked)}
              onBlur={() => handleBlur(attribute.name)}
            />
            <span>{attribute.description || attribute.name}</span>
          </label>
        );

      case AttributeType.DATE:
        return (
          <input
            type="date"
            className={`form-input ${hasError ? 'form-input-error' : ''}`}
            value={value || ''}
            onChange={(e) => handleFieldChange(attribute.name, e.target.value)}
            onBlur={() => handleBlur(attribute.name)}
            required={isRequired}
          />
        );

      case AttributeType.DATETIME:
        return (
          <input
            type="datetime-local"
            className={`form-input ${hasError ? 'form-input-error' : ''}`}
            value={value || ''}
            onChange={(e) => handleFieldChange(attribute.name, e.target.value)}
            onBlur={() => handleBlur(attribute.name)}
            required={isRequired}
          />
        );

      case AttributeType.TIME:
        return (
          <input
            type="time"
            className={`form-input ${hasError ? 'form-input-error' : ''}`}
            value={value || ''}
            onChange={(e) => handleFieldChange(attribute.name, e.target.value)}
            onBlur={() => handleBlur(attribute.name)}
            required={isRequired}
          />
        );

      case AttributeType.ENUM:
        let enumValues: string[] = [];
        if (attribute.enumValues) {
          try {
            enumValues = JSON.parse(attribute.enumValues);
          } catch {
            enumValues = [];
          }
        }
        return (
          <select
            className={`form-input ${hasError ? 'form-input-error' : ''}`}
            value={value || ''}
            onChange={(e) => handleFieldChange(attribute.name, e.target.value)}
            onBlur={() => handleBlur(attribute.name)}
            required={isRequired}
          >
            <option value="">Выберите значение</option>
            {enumValues.map((enumValue) => (
              <option key={enumValue} value={enumValue}>
                {enumValue}
              </option>
            ))}
          </select>
        );

      case AttributeType.REFERENCE:
        if (!attribute.referenceModelId) {
          return (
            <div className="field-error">
              Не указана связанная модель для атрибута {attribute.name}
            </div>
          );
        }
        return (
          <ReferenceSelect
            modelId={attribute.referenceModelId}
            value={value || ''}
            onChange={(newValue) => handleFieldChange(attribute.name, newValue)}
            onBlur={() => handleBlur(attribute.name)}
            placeholder={`Выберите запись из модели...`}
            required={isRequired}
            error={hasError}
          />
        );

      case AttributeType.REFERENCE_ARRAY:
        if (!attribute.referenceModelId) {
          return (
            <div className="field-error">
              Не указана связанная модель для атрибута {attribute.name}
            </div>
          );
        }
        return (
          <ReferenceArraySelect
            modelId={attribute.referenceModelId}
            value={Array.isArray(value) ? value : []}
            onChange={(newValue) => handleFieldChange(attribute.name, newValue)}
            onBlur={() => handleBlur(attribute.name)}
            placeholder={`Выберите записи из модели...`}
            required={isRequired}
            error={hasError}
          />
        );

      case AttributeType.COMPOSITE:
        return (
          <textarea
            className={`form-input form-textarea ${hasError ? 'form-input-error' : ''}`}
            value={typeof value === 'object' ? JSON.stringify(value, null, 2) : ''}
            onChange={(e) => {
              try {
                const parsed = JSON.parse(e.target.value);
                handleFieldChange(attribute.name, parsed);
              } catch {
                handleFieldChange(attribute.name, e.target.value);
              }
            }}
            onBlur={() => handleBlur(attribute.name)}
            placeholder='Введите JSON объект, например: {"field1": "value1", "field2": "value2"}'
            rows={5}
            required={isRequired}
          />
        );

      default:
        return (
          <input
            type="text"
            className={`form-input ${hasError ? 'form-input-error' : ''}`}
            value={value || ''}
            onChange={(e) => handleFieldChange(attribute.name, e.target.value)}
            onBlur={() => handleBlur(attribute.name)}
            required={isRequired}
          />
        );
    }
  };

  if (loadingData) {
    return (
      <div className="create-record">
        <div className="loading">Загрузка данных...</div>
      </div>
    );
  }

  if (error && (!model || !record)) {
    return (
      <div className="create-record">
        <div className="error-banner">{error}</div>
        <button onClick={() => navigate(`/models/${modelId}/records`)} className="btn btn-secondary">
          ← Назад к записям
        </button>
      </div>
    );
  }

  if (!model || !record) {
    return (
      <div className="create-record">
        <div className="error-banner">Данные не найдены</div>
        <button onClick={() => navigate(`/models/${modelId}/records`)} className="btn btn-secondary">
          ← Назад к записям
        </button>
      </div>
    );
  }

  const attributes = model.attributes || [];

  return (
    <div className="create-record">
      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Редактировать запись в модели: {model.name}</h2>
            {model.description && (
              <p className="card-subtitle">{model.description}</p>
            )}
            <p className="card-subtitle" style={{ marginTop: '0.5rem', fontSize: '0.9rem' }}>
              Версия: {record.version} | ID: {record.id.substring(0, 8)}...
            </p>
          </div>
          <button
            onClick={() => navigate(`/models/${modelId}/records/${id}`)}
            className="btn btn-secondary"
          >
            ← Назад
          </button>
        </div>

        {error && <div className="error-banner">{error}</div>}

        <form onSubmit={handleSubmit}>
          {attributes.map((attribute) => (
            <div key={attribute.id} className="form-group">
              <label className="form-label">
                {attribute.description || attribute.name}
                {attribute.required && <span className="required">*</span>}
                {attribute.unit && <span className="unit"> ({attribute.unit})</span>}
              </label>
              {renderField(attribute)}
              {touched[attribute.name] && fieldErrors[attribute.name] && (
                <div className="field-error">{fieldErrors[attribute.name]}</div>
              )}
              {attribute.description && (
                <div className="field-hint">{attribute.description}</div>
              )}
            </div>
          ))}

          {attributes.length === 0 && (
            <div className="empty-state">
              <p>В модели нет атрибутов. Добавьте атрибуты к модели перед редактированием записей.</p>
            </div>
          )}

          <div className="form-actions">
            <button
              type="button"
              onClick={() => navigate(`/models/${modelId}/records/${id}`)}
              className="btn btn-secondary"
            >
              Отмена
            </button>
            <button
              type="submit"
              className="btn btn-primary"
              disabled={loading || attributes.length === 0}
            >
              {loading ? 'Сохранение...' : 'Сохранить изменения'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}

export default EditRecord;
