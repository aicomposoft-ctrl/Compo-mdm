import { useState, useEffect } from 'react';
import { CreateAttributeRequest, AttributeType } from '../types';
import { ValidationError, getFieldError } from '../utils/validation';
import '../styles/AttributeForm.css';

interface AttributeFormProps {
  attribute: CreateAttributeRequest;
  index: number;
  onUpdate: (attribute: CreateAttributeRequest) => void;
  onRemove: () => void;
  validationErrors?: ValidationError[];
  touched?: Record<string, boolean>;
  onFieldTouched?: (field: string) => void;
}

function AttributeForm({
  attribute,
  index,
  onUpdate,
  onRemove,
  validationErrors = [],
  touched = {},
  onFieldTouched,
}: AttributeFormProps) {
  const [localAttribute, setLocalAttribute] = useState<CreateAttributeRequest>(attribute);

  useEffect(() => {
    setLocalAttribute(attribute);
  }, [attribute]);

  const handleChange = (field: keyof CreateAttributeRequest, value: any) => {
    const updated = { ...localAttribute, [field]: value };
    setLocalAttribute(updated);
    onUpdate(updated);
    
    // Очищаем ошибку для этого поля при изменении
    if (onFieldTouched) {
      onFieldTouched(field);
    }
  };

  const handleBlur = (field: string) => {
    if (onFieldTouched) {
      onFieldTouched(field);
    }
  };

  const getFieldPath = (field: string) => `attributes[${index}].${field}`;
  const hasError = (field: string) => {
    const fieldPath = getFieldPath(field);
    return touched[fieldPath] && getFieldError(validationErrors, fieldPath);
  };

  const attributeTypeOptions = [
    { value: AttributeType.STRING, label: 'Текст (String)' },
    { value: AttributeType.INTEGER, label: 'Целое число (Integer)' },
    { value: AttributeType.FLOAT, label: 'Число с точкой (Float)' },
    { value: AttributeType.DATE, label: 'Дата (Date)' },
    { value: AttributeType.TIME, label: 'Время (Time)' },
    { value: AttributeType.DATETIME, label: 'Дата и время (DateTime)' },
    { value: AttributeType.BOOLEAN, label: 'Логическое (Boolean)' },
    { value: AttributeType.COMPOSITE, label: 'Составной (Composite)' },
    { value: AttributeType.REFERENCE, label: 'Ссылка (Reference)' },
    { value: AttributeType.REFERENCE_ARRAY, label: 'Массив ссылок (Reference Array)' },
    { value: AttributeType.ENUM, label: 'Перечисление (Enum)' },
  ];

  const showUnit = localAttribute.type === AttributeType.INTEGER || 
                   localAttribute.type === AttributeType.FLOAT;
  const showReferenceModel = localAttribute.type === AttributeType.REFERENCE || 
                            localAttribute.type === AttributeType.REFERENCE_ARRAY;
  const showEnumValues = localAttribute.type === AttributeType.ENUM;
  const showCompositeSchema = localAttribute.type === AttributeType.COMPOSITE;

  return (
    <div className="attribute-form-card">
      <div className="attribute-form-header">
        <h4>Атрибут #{index + 1}</h4>
        <button
          type="button"
          onClick={onRemove}
          className="btn btn-danger"
          style={{ fontSize: '0.85rem', padding: '0.4rem 0.8rem' }}
        >
          Удалить
        </button>
      </div>

      <div className="attribute-form-body">
        <div className="form-row">
          <div className="form-group" style={{ flex: 2 }}>
            <label className="form-label">
              Название атрибута <span className="required">*</span>
            </label>
            <input
              type="text"
              className={`form-input ${
                hasError('name') ? 'form-input-error' : ''
              }`}
              value={localAttribute.name}
              onChange={(e) => handleChange('name', e.target.value)}
              onBlur={() => handleBlur('name')}
              placeholder="Например: name, price, email"
              required
            />
            {hasError('name') && (
              <div className="field-error">
                {getFieldError(validationErrors, getFieldPath('name'))}
              </div>
            )}
          </div>

          <div className="form-group" style={{ flex: 1 }}>
            <label className="form-label">
              Тип <span className="required">*</span>
            </label>
            <select
              className={`form-select ${
                hasError('type') ? 'form-input-error' : ''
              }`}
              value={localAttribute.type}
              onChange={(e) => handleChange('type', e.target.value as AttributeType)}
              onBlur={() => handleBlur('type')}
              required
            >
              {attributeTypeOptions.map((opt) => (
                <option key={opt.value} value={opt.value}>
                  {opt.label}
                </option>
              ))}
            </select>
            {hasError('type') && (
              <div className="field-error">
                {getFieldError(validationErrors, getFieldPath('type'))}
              </div>
            )}
          </div>
        </div>

        {showUnit && (
          <div className="form-group">
            <label className="form-label">Единицы измерения</label>
            <input
              type="text"
              className="form-input"
              value={localAttribute.unit || ''}
              onChange={(e) => handleChange('unit', e.target.value)}
              placeholder="Например: kg, m, RUB, шт"
            />
          </div>
        )}

        {showReferenceModel && (
          <div className="form-group">
            <label className="form-label">
              ID модели для ссылки <span className="required">*</span>
            </label>
            <input
              type="text"
              className={`form-input ${
                hasError('referenceModelId') ? 'form-input-error' : ''
              }`}
              value={localAttribute.referenceModelId || ''}
              onChange={(e) => handleChange('referenceModelId', e.target.value)}
              onBlur={() => handleBlur('referenceModelId')}
              placeholder="UUID модели (например: 123e4567-e89b-12d3-a456-426614174000)"
            />
            {hasError('referenceModelId') && (
              <div className="field-error">
                {getFieldError(validationErrors, getFieldPath('referenceModelId'))}
              </div>
            )}
          </div>
        )}

        {showEnumValues && (
          <div className="form-group">
            <label className="form-label">
              Значения enum (JSON массив) <span className="required">*</span>
            </label>
            <textarea
              className={`form-input form-textarea ${
                hasError('enumValues') ? 'form-input-error' : ''
              }`}
              value={localAttribute.enumValues || ''}
              onChange={(e) => handleChange('enumValues', e.target.value)}
              onBlur={() => handleBlur('enumValues')}
              placeholder='["value1", "value2", "value3"]'
              rows={3}
            />
            {hasError('enumValues') && (
              <div className="field-error">
                {getFieldError(validationErrors, getFieldPath('enumValues'))}
              </div>
            )}
            <div className="field-hint">
              Введите JSON массив строк, например: ["option1", "option2", "option3"]
            </div>
          </div>
        )}

        {showCompositeSchema && (
          <div className="form-group">
            <label className="form-label">
              Схема composite (JSON объект) <span className="required">*</span>
            </label>
            <textarea
              className={`form-input form-textarea ${
                hasError('compositeSchema') ? 'form-input-error' : ''
              }`}
              value={localAttribute.compositeSchema || ''}
              onChange={(e) => handleChange('compositeSchema', e.target.value)}
              onBlur={() => handleBlur('compositeSchema')}
              placeholder='{"field1": "string", "field2": "number"}'
              rows={4}
            />
            {hasError('compositeSchema') && (
              <div className="field-error">
                {getFieldError(validationErrors, getFieldPath('compositeSchema'))}
              </div>
            )}
            <div className="field-hint">
              Введите JSON объект, описывающий структуру составного типа
            </div>
          </div>
        )}

        <div className="form-row">
          <div className="form-group">
            <label className="form-label">
              <input
                type="checkbox"
                className="form-checkbox"
                checked={localAttribute.required || false}
                onChange={(e) => handleChange('required', e.target.checked)}
              />
              Обязательное поле
            </label>
          </div>

          <div className="form-group">
            <label className="form-label">
              <input
                type="checkbox"
                className="form-checkbox"
                checked={localAttribute.uniqueConstraint || false}
                onChange={(e) => handleChange('uniqueConstraint', e.target.checked)}
              />
              Уникальное значение
            </label>
          </div>
        </div>

        <div className="form-group">
          <label className="form-label">Описание</label>
          <input
            type="text"
            className="form-input"
            value={localAttribute.description || ''}
            onChange={(e) => handleChange('description', e.target.value)}
            placeholder="Описание атрибута"
          />
        </div>
      </div>
    </div>
  );
}

export default AttributeForm;
