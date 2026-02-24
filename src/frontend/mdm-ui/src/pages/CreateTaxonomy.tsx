import { useState, useEffect } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { taxonomiesApi, modelsApi } from '../services/api';
import { CreateTaxonomyRequest, Model } from '../types';
import '../styles/CreateModel.css'; // Используем тот же стиль

function CreateTaxonomy() {
  const { modelId } = useParams<{ modelId: string }>();
  const navigate = useNavigate();
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [model, setModel] = useState<Model | null>(null);
  const [formData, setFormData] = useState<CreateTaxonomyRequest>({
    name: '',
    description: '',
    modelId: modelId || '',
  });

  useEffect(() => {
    if (modelId) {
      loadModel();
    }
  }, [modelId]);

  const loadModel = async () => {
    if (!modelId) return;
    try {
      const modelData = await modelsApi.getById(modelId);
      setModel(modelData);
      setFormData({ ...formData, modelId });
    } catch (err: any) {
      setError('Ошибка при загрузке модели');
      console.error('Error loading model:', err);
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();

    if (!formData.name.trim()) {
      setError('Название таксономии обязательно');
      return;
    }

    try {
      setLoading(true);
      setError(null);

      const taxonomy = await taxonomiesApi.create(formData);
      navigate(`/models/${modelId}/taxonomies/${taxonomy.id}`);
    } catch (err: any) {
      setError(
        err.response?.data?.message ||
        err.response?.data?.error ||
        'Ошибка при создании таксономии'
      );
      console.error('Error creating taxonomy:', err);
    } finally {
      setLoading(false);
    }
  };

  const handleFieldChange = (field: keyof CreateTaxonomyRequest, value: any) => {
    setFormData({ ...formData, [field]: value });
    setError(null);
  };

  return (
    <div className="create-model">
      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Создать таксономию</h2>
          {model && <p className="card-subtitle">Модель: {model.name}</p>}
          <button
            onClick={() => navigate(`/models/${modelId}`)}
            className="btn btn-secondary"
          >
            ← Назад
          </button>
        </div>

        {error && <div className="error-banner">{error}</div>}

        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label className="form-label">
              Название таксономии <span className="required">*</span>
            </label>
            <input
              type="text"
              className="form-input"
              value={formData.name}
              onChange={(e) => handleFieldChange('name', e.target.value)}
              placeholder="Например: Тип товара, Категория техники"
              required
            />
          </div>

          <div className="form-group">
            <label className="form-label">Описание</label>
            <textarea
              className="form-input form-textarea"
              value={formData.description}
              onChange={(e) => handleFieldChange('description', e.target.value)}
              placeholder="Описание таксономии"
              rows={3}
            />
          </div>

          <div className="form-actions">
            <button
              type="button"
              onClick={() => navigate(`/models/${modelId}`)}
              className="btn btn-secondary"
            >
              Отмена
            </button>
            <button
              type="submit"
              className="btn btn-primary"
              disabled={loading}
            >
              {loading ? 'Создание...' : 'Создать таксономию'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}

export default CreateTaxonomy;
