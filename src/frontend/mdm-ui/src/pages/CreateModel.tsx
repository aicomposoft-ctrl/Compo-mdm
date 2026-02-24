import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { modelsApi } from '../services/api';
import { CreateModelRequest, CreateAttributeRequest, AttributeType } from '../types';
import AttributeForm from '../components/AttributeForm';
import { validateModel, ValidationError, getFieldError } from '../utils/validation';
import '../styles/CreateModel.css';

function CreateModel() {
  const navigate = useNavigate();
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [validationErrors, setValidationErrors] = useState<ValidationError[]>([]);
  const [touched, setTouched] = useState<Record<string, boolean>>({});
  const [formData, setFormData] = useState<CreateModelRequest>({
    name: '',
    description: '',
    attributes: [],
  });

  const [attributes, setAttributes] = useState<CreateAttributeRequest[]>([]);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    
    // Валидация формы
    const modelData: CreateModelRequest = {
      ...formData,
      attributes: attributes,
    };
    
    const validation = validateModel(modelData);
    if (!validation.isValid) {
      setValidationErrors(validation.errors);
      // Помечаем все поля как touched для показа ошибок
      const allTouched: Record<string, boolean> = {};
      validation.errors.forEach((err) => {
        allTouched[err.field] = true;
      });
      setTouched(allTouched);
      setError('Пожалуйста, исправьте ошибки в форме');
      return;
    }

    try {
      setLoading(true);
      setError(null);
      setValidationErrors([]);

      const createdModel = await modelsApi.create(modelData);
      navigate(`/models/${createdModel.id}`);
    } catch (err: any) {
      // Обработка ошибок валидации с сервера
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
          'Ошибка при создании модели'
        );
      }
      console.error('Error creating model:', err);
    } finally {
      setLoading(false);
    }
  };

  const handleFieldChange = (field: keyof CreateModelRequest, value: any) => {
    setFormData({ ...formData, [field]: value });
    setTouched({ ...touched, [field]: true });
    // Очищаем ошибки для этого поля при изменении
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

  const updateAttribute = (index: number, attribute: CreateAttributeRequest) => {
    const updated = [...attributes];
    updated[index] = attribute;
    setAttributes(updated);
  };

  const removeAttribute = (index: number) => {
    setAttributes(attributes.filter((_, i) => i !== index));
  };

  return (
    <div className="create-model">
      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Создать модель данных</h2>
          <button
            onClick={() => navigate('/')}
            className="btn btn-secondary"
          >
            ← Назад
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
              value={formData.name}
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
              value={formData.description}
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
                    key={index}
                    attribute={attr}
                    index={index}
                    onUpdate={(updated) => updateAttribute(index, updated)}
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
              onClick={() => navigate('/')}
              className="btn btn-secondary"
            >
              Отмена
            </button>
            <button
              type="submit"
              className="btn btn-primary"
              disabled={loading}
            >
              {loading ? 'Создание...' : 'Создать модель'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}

export default CreateModel;
