import { useState, useEffect } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { modelsApi } from '../services/api';
import { UpdateModelRequest, UpdateAttributeRequest, AttributeType, Model } from '../types';
import AttributeForm from '../components/AttributeForm';
import { validateModel, ValidationError, getFieldError } from '../utils/validation';
import '../styles/CreateModel.css';

function EditModel() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [validationErrors, setValidationErrors] = useState<ValidationError[]>([]);
  const [touched, setTouched] = useState<Record<string, boolean>>({});
  const [model, setModel] = useState<Model | null>(null);
  const [formData, setFormData] = useState<UpdateModelRequest>({
    name: '',
    description: '',
    attributes: [],
  });

  const [attributes, setAttributes] = useState<UpdateAttributeRequest[]>([]);

  useEffect(() => {
    if (id) {
      loadModel();
    }
  }, [id]);

  const loadModel = async () => {
    if (!id) return;

    try {
      setLoading(true);
      setError(null);

      const modelData = await modelsApi.getById(id);
      setModel(modelData);

      // Заполняем форму данными модели
      setFormData({
        name: modelData.name,
        description: modelData.description || '',
      });

      // Преобразуем атрибуты модели в UpdateAttributeRequest
      const updateAttributes: UpdateAttributeRequest[] = (modelData.attributes || []).map((attr) => ({
        id: attr.id,
        name: attr.name,
        type: attr.type as AttributeType,
        required: attr.required,
        uniqueConstraint: attr.uniqueConstraint,
        unit: attr.unit,
        referenceModelId: attr.referenceModelId,
        enumValues: attr.enumValues,
        compositeSchema: attr.compositeSchema,
        defaultValue: attr.defaultValue,
        validationRules: attr.validationRules,
        description: attr.description,
      }));

      setAttributes(updateAttributes);
    } catch (err: any) {
      setError(
        err.response?.data?.message ||
        err.response?.data?.error ||
        'Ошибка при загрузке модели'
      );
      console.error('Error loading model:', err);
    } finally {
      setLoading(false);
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    
    if (!id) return;

    // Валидация формы (используем те же правила, что и при создании)
    const modelDataForValidation = {
      name: formData.name || '',
      description: formData.description || '',
      attributes: attributes.map(attr => ({
        name: attr.name || '',
        type: attr.type || AttributeType.STRING,
        required: attr.required || false,
        uniqueConstraint: attr.uniqueConstraint || false,
        unit: attr.unit,
        referenceModelId: attr.referenceModelId,
        enumValues: attr.enumValues,
        compositeSchema: attr.compositeSchema,
        defaultValue: attr.defaultValue,
        validationRules: attr.validationRules,
        description: attr.description,
      })),
    };
    
    const validation = validateModel(modelDataForValidation);
    if (!validation.isValid) {
      setValidationErrors(validation.errors);
      const allTouched: Record<string, boolean> = {};
      validation.errors.forEach((err) => {
        allTouched[err.field] = true;
      });
      setTouched(allTouched);
      setError('Пожалуйста, исправьте ошибки в форме');
      return;
    }

    try {
      setSaving(true);
      setError(null);
      setValidationErrors([]);

      const updateData: UpdateModelRequest = {
        name: formData.name,
        description: formData.description,
        attributes: attributes,
      };

      const updatedModel = await modelsApi.update(id, updateData);
      navigate(`/models/${updatedModel.id}`);
    } catch (err: any) {
      if (err.response?.status === 400) {
        const serverErrors: ValidationError[] = [];
        const errorData = err.response?.data;
        
        if (errorData?.message) {
          serverErrors.push({
            field: 'name',
            message: errorData.message,
          });
        }
        
        if (errorData?.errors) {
          Object.keys(errorData.errors).forEach((field) => {
            serverErrors.push({
              field,
              message: errorData.errors[field],
            });
          });
        }
        
        setValidationErrors(serverErrors);
        setError('Ошибка валидации данных');
      } else {
        setError(
          err.response?.data?.message ||
          err.response?.data?.error ||
          'Ошибка при обновлении модели'
        );
      }
      console.error('Error updating model:', err);
    } finally {
      setSaving(false);
    }
  };

  const handleFieldChange = (field: keyof UpdateModelRequest, value: any) => {
    setFormData({ ...formData, [field]: value });
    setTouched({ ...touched, [field]: true });
    setValidationErrors(validationErrors.filter((e) => e.field !== field));
  };

  const handleBlur = (field: string) => {
    setTouched({ ...touched, [field]: true });
  };

  const addAttribute = () => {
    setAttributes([
      ...attributes,
      {
        name: '',
        type: AttributeType.STRING,
        required: false,
        uniqueConstraint: false,
      },
    ]);
  };

  const updateAttribute = (index: number, attribute: UpdateAttributeRequest) => {
    const updated = [...attributes];
    updated[index] = attribute;
    setAttributes(updated);
  };

  const removeAttribute = (index: number) => {
    setAttributes(attributes.filter((_, i) => i !== index));
  };

  if (loading) {
    return (
      <div className="create-model">
        <div className="card">
          <div className="loading">Загрузка модели...</div>
        </div>
      </div>
    );
  }

  if (error && !model) {
    return (
      <div className="create-model">
        <div className="card">
          <div className="error-banner">{error}</div>
          <button onClick={() => navigate('/')} className="btn btn-secondary">
            ← Назад к моделям
          </button>
        </div>
      </div>
    );
  }

  return (
    <div className="create-model">
      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Редактировать модель: {model?.name}</h2>
          <button
            onClick={() => navigate(`/models/${id}`)}
            className="btn btn-secondary"
          >
            ← К модели
          </button>
        </div>

        {error && <div className="error-banner">{error}</div>}

        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label className="form-label">
              Название модели <span className="required">*</span>
            </label>
            <input
              type="text"
              className={`form-input ${
                touched.name && getFieldError(validationErrors, 'name')
                  ? 'form-input-error'
                  : ''
              }`}
              value={formData.name || ''}
              onChange={(e) => handleFieldChange('name', e.target.value)}
              onBlur={() => handleBlur('name')}
              placeholder="Например: Product, Customer, Order"
              required
            />
            {touched.name && getFieldError(validationErrors, 'name') && (
              <div className="field-error">
                {getFieldError(validationErrors, 'name')}
              </div>
            )}
          </div>

          <div className="form-group">
            <label className="form-label">Описание</label>
            <textarea
              className="form-input form-textarea"
              value={formData.description || ''}
              onChange={(e) => handleFieldChange('description', e.target.value)}
              placeholder="Описание модели данных"
              rows={3}
            />
          </div>

          <div className="attributes-section">
            <div className="section-header">
              <h3>Атрибуты модели</h3>
              <button
                type="button"
                onClick={addAttribute}
                className="btn btn-success"
              >
                + Добавить атрибут
              </button>
            </div>

            {attributes.length === 0 ? (
              <div className="empty-state">
                <p>Добавьте атрибуты к модели</p>
              </div>
            ) : (
              <div className="attributes-list">
                {attributes.map((attr, index) => (
                  <AttributeForm
                    key={attr.id || `new-${index}`}
                    attribute={attr as any} // AttributeForm ожидает CreateAttributeRequest, но структура совместима
                    index={index}
                    onUpdate={(updated) => updateAttribute(index, updated as UpdateAttributeRequest)}
                    onRemove={() => removeAttribute(index)}
                    validationErrors={validationErrors}
                    touched={touched}
                    onFieldTouched={(field) => {
                      setTouched({ ...touched, [`attributes[${index}].${field}`]: true });
                    }}
                  />
                ))}
              </div>
            )}
          </div>

          <div className="form-actions">
            <button
              type="button"
              onClick={() => navigate(`/models/${id}`)}
              className="btn btn-secondary"
            >
              Отмена
            </button>
            <button
              type="submit"
              className="btn btn-primary"
              disabled={saving}
            >
              {saving ? 'Сохранение...' : 'Сохранить изменения'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}

export default EditModel;
