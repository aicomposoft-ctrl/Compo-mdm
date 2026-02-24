import { useState, useEffect, useCallback, useImperativeHandle, forwardRef, DragEvent } from 'react';
import { attributeTemplateApi } from '../../services/api';
import { AttributeTemplate } from '../../types';
import '../../styles/AttributeLibrary.css';

/**
 * MIME-тип для шаблонов. В dataTransfer лежит JSON объекта AttributeTemplate.
 */
export const TEMPLATE_DRAG_TYPE = 'application/x-mdm-attribute-template';

const DATA_TYPE_ICONS: Record<string, string> = {
  STRING: 'Aa', INTEGER: '#', FLOAT: '#.#', DATE: 'D', TIME: 'T',
  DATETIME: 'DT', BOOLEAN: '?', COMPOSITE: '{}', REFERENCE: '->',
  REFERENCE_ARRAY: '=>', ENUM: '|',
};

// ─── Draggable шаблон ────────────────────────────────────────────────

function DraggableTemplate({
  template,
  onDelete,
}: {
  template: AttributeTemplate;
  onDelete: (id: string) => void;
}) {
  const onDragStart = (e: DragEvent<HTMLDivElement>) => {
    e.dataTransfer.setData(TEMPLATE_DRAG_TYPE, JSON.stringify(template));
    e.dataTransfer.effectAllowed = 'copy';
  };

  return (
    <div draggable onDragStart={onDragStart} className="attribute-library-item" title={`Перетащите «${template.name}» на холст`}>
      <span className="template-icon">{DATA_TYPE_ICONS[template.dataType] ?? '?'}</span>
      <div className="template-info">
        <span className="template-name">{template.name}</span>
        <span className="template-type">{template.dataType}</span>
        {template.usageCount > 0 && <span className="template-usage">x{template.usageCount}</span>}
      </div>
      <button
        type="button"
        className="template-delete"
        onClick={(e) => { e.stopPropagation(); onDelete(template.id); }}
        title="Удалить шаблон"
      >
        x
      </button>
    </div>
  );
}

// ─── Публичный handle для вызова reload извне ────────────────────────

export interface AttributeLibraryHandle {
  reload: () => void;
}

// ─── Основной компонент ──────────────────────────────────────────────

const AttributeLibrary = forwardRef<AttributeLibraryHandle>(function AttributeLibrary(_props, ref) {
  const [templates, setTemplates] = useState<AttributeTemplate[]>([]);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const loadTemplates = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await attributeTemplateApi.getAll(search.trim() || undefined);
      setTemplates(data);
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Не удалось загрузить шаблоны');
      setTemplates([]);
    } finally {
      setLoading(false);
    }
  }, [search]);

  useEffect(() => {
    loadTemplates();
  }, [loadTemplates]);

  // Экспонируем reload через ref
  useImperativeHandle(ref, () => ({ reload: loadTemplates }), [loadTemplates]);

  const handleDelete = async (id: string) => {
    if (!window.confirm('Удалить этот шаблон атрибута?')) return;
    try {
      await attributeTemplateApi.delete(id);
      setTemplates((prev) => prev.filter((t) => t.id !== id));
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Не удалось удалить шаблон');
    }
  };

  return (
    <div className="attribute-library">
      <h3>Библиотека шаблонов</h3>
      <p style={{ fontSize: '0.7rem', color: '#7f8c8d', margin: '0 0 0.5rem 0' }}>
        Перетащите шаблон на холст для переиспользования
      </p>
      <input
        type="text"
        className="attribute-library-search"
        placeholder="Поиск шаблонов..."
        value={search}
        onChange={(e) => setSearch(e.target.value)}
      />
      {loading && <div className="attribute-library-loading">Загрузка...</div>}
      {error && <div className="attribute-library-error">{error}</div>}
      {!loading && !error && (
        <div className="attribute-library-list">
          {templates.length === 0 ? (
            <div className="attribute-library-empty">
              {search ? 'Шаблоны не найдены' : 'Нет шаблонов. Нажмите «+tpl» на атрибуте чтобы создать.'}
            </div>
          ) : (
            templates.map((t) => (
              <DraggableTemplate key={t.id} template={t} onDelete={handleDelete} />
            ))
          )}
        </div>
      )}
    </div>
  );
});

export default AttributeLibrary;
