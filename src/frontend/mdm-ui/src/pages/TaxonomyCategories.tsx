import { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { taxonomiesApi } from '../services/api';
import { Taxonomy, TaxonomyCategory, CreateTaxonomyCategoryRequest } from '../types';
import '../styles/ModelDetails.css';

function TaxonomyCategories() {
  const { modelId, taxonomyId } = useParams<{ modelId: string; taxonomyId: string }>();
  const navigate = useNavigate();
  const [taxonomy, setTaxonomy] = useState<Taxonomy | null>(null);
  const [categories, setCategories] = useState<TaxonomyCategory[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [showCreateForm, setShowCreateForm] = useState(false);
  const [parentCategoryId, setParentCategoryId] = useState<string | null>(null);
  const [formData, setFormData] = useState<CreateTaxonomyCategoryRequest>({
    name: '',
    description: '',
    code: '',
    parentId: undefined,
  });

  useEffect(() => {
    if (taxonomyId) {
      loadData();
    }
  }, [taxonomyId]);

  const loadData = async () => {
    if (!taxonomyId) return;
    try {
      setLoading(true);
      setError(null);
      const [taxonomyData, categoriesData] = await Promise.all([
        taxonomiesApi.getById(taxonomyId),
        taxonomiesApi.getCategories(taxonomyId, true),
      ]);
      setTaxonomy(taxonomyData);
      setCategories(categoriesData);
    } catch (err: any) {
      setError(err.response?.data?.message || 'Ошибка при загрузке данных');
      console.error('Error loading taxonomy:', err);
    } finally {
      setLoading(false);
    }
  };

  const handleCreateCategory = async (e: React.FormEvent) => {
    e.preventDefault();

    if (!formData.name.trim()) {
      setError('Название категории обязательно');
      return;
    }

    if (!taxonomyId) return;

    try {
      setLoading(true);
      setError(null);

      const categoryData: CreateTaxonomyCategoryRequest = {
        ...formData,
        parentId: parentCategoryId || undefined,
      };

      await taxonomiesApi.createCategory(taxonomyId, categoryData);
      setShowCreateForm(false);
      setFormData({ name: '', description: '', code: '', parentId: undefined });
      setParentCategoryId(null);
      loadData();
    } catch (err: any) {
      setError(
        err.response?.data?.message ||
        err.response?.data?.error ||
        'Ошибка при создании категории'
      );
      console.error('Error creating category:', err);
    } finally {
      setLoading(false);
    }
  };

  const renderCategoryTree = (categoryList: TaxonomyCategory[], level: number = 0): JSX.Element[] => {
    return categoryList.map((category) => (
      <div key={category.id} style={{ marginLeft: `${level * 20}px`, marginBottom: '0.5rem' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: '1rem', padding: '0.5rem', backgroundColor: level % 2 === 0 ? '#f8f9fa' : '#ffffff', borderRadius: '4px' }}>
          <div style={{ flex: 1 }}>
            <strong>{category.name}</strong>
            {category.description && <div style={{ fontSize: '0.9rem', color: '#7f8c8d' }}>{category.description}</div>}
            {category.code && <div style={{ fontSize: '0.85rem', color: '#95a5a6' }}>Код: {category.code}</div>}
            <div style={{ fontSize: '0.85rem', color: '#95a5a6' }}>Уровень: {category.level}</div>
          </div>
          <button
            onClick={() => {
              setParentCategoryId(category.id);
              setShowCreateForm(true);
            }}
            className="btn btn-sm btn-success"
          >
            + Подкатегория
          </button>
        </div>
        {category.children && category.children.length > 0 && (
          <div style={{ marginTop: '0.5rem' }}>
            {renderCategoryTree(category.children, level + 1)}
          </div>
        )}
      </div>
    ));
  };

  if (loading && !taxonomy) {
    return <div className="loading">Загрузка таксономии...</div>;
  }

  if (error && !taxonomy) {
    return (
      <div>
        <div className="error">{error}</div>
        <button onClick={() => navigate(`/models/${modelId}`)} className="btn btn-secondary">
          ← Назад к модели
        </button>
      </div>
    );
  }

  return (
    <div className="model-details">
      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">{taxonomy?.name}</h2>
            {taxonomy?.description && (
              <p style={{ marginTop: '0.5rem', color: '#7f8c8d' }}>
                {taxonomy.description}
              </p>
            )}
          </div>
          <button
            onClick={() => navigate(`/models/${modelId}`)}
            className="btn btn-secondary"
          >
            ← Назад к модели
          </button>
        </div>

        {error && <div className="error-banner">{error}</div>}

        <div className="model-actions" style={{ marginBottom: '1rem' }}>
          <button
            onClick={() => {
              setParentCategoryId(null);
              setShowCreateForm(true);
            }}
            className="btn btn-primary"
          >
            + Создать категорию
          </button>
        </div>

        {showCreateForm && (
          <div className="card" style={{ marginBottom: '2rem', padding: '1.5rem' }}>
            <h3>{parentCategoryId ? 'Создать подкатегорию' : 'Создать категорию'}</h3>
            <form onSubmit={handleCreateCategory}>
              <div className="form-group">
                <label className="form-label">
                  Название категории <span className="required">*</span>
                </label>
                <input
                  type="text"
                  className="form-input"
                  value={formData.name}
                  onChange={(e) => setFormData({ ...formData, name: e.target.value })}
                  placeholder="Название категории"
                  required
                />
              </div>

              <div className="form-group">
                <label className="form-label">Описание</label>
                <textarea
                  className="form-input form-textarea"
                  value={formData.description}
                  onChange={(e) => setFormData({ ...formData, description: e.target.value })}
                  placeholder="Описание категории"
                  rows={3}
                />
              </div>

              <div className="form-group">
                <label className="form-label">Код</label>
                <input
                  type="text"
                  className="form-input"
                  value={formData.code}
                  onChange={(e) => setFormData({ ...formData, code: e.target.value })}
                  placeholder="Код категории (опционально)"
                />
              </div>

              <div className="form-actions">
                <button
                  type="button"
                  onClick={() => {
                    setShowCreateForm(false);
                    setFormData({ name: '', description: '', code: '', parentId: undefined });
                    setParentCategoryId(null);
                  }}
                  className="btn btn-secondary"
                >
                  Отмена
                </button>
                <button
                  type="submit"
                  className="btn btn-primary"
                  disabled={loading}
                >
                  {loading ? 'Создание...' : 'Создать'}
                </button>
              </div>
            </form>
          </div>
        )}

        <div className="attributes-section">
          <h3>Категории ({categories.length})</h3>

          {categories.length === 0 ? (
            <div className="empty-state">
              <p>В таксономии нет категорий</p>
            </div>
          ) : (
            <div>
              {renderCategoryTree(categories)}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}

export default TaxonomyCategories;
