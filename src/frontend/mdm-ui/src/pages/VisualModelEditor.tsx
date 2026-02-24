import { useEffect, useState, useCallback, useRef, DragEvent } from 'react'
import { useParams, Link } from 'react-router-dom'
import ReactFlow, {
  ReactFlowProvider,
  useReactFlow,
  Background,
  Controls,
  MiniMap,
  type NodeChange,
  type EdgeChange,
  applyNodeChanges,
  applyEdgeChanges,
} from 'reactflow'
import 'reactflow/dist/style.css'

import { visualEditorApi, modelsApi, attributeTemplateApi } from '../services/api'
import {
  AttributeType,
  VisualAttributeNode,
  VisualModelStructure,
  UpdateModelRequest,
  AttributeTemplate,
  CreateAttributeTemplateRequest,
} from '../types'
import { useVisualEditorStore } from '../stores/visualEditorStore'
import AttributeToolbox, { TOOLBOX_DRAG_TYPE } from '../components/visual-editor/AttributeToolbox'
import AttributeLibrary, {
  TEMPLATE_DRAG_TYPE,
  type AttributeLibraryHandle,
} from '../components/visual-editor/AttributeLibrary'

// ─── Вспомогательный тип для вкладок sidebar ─────────────────────────
type SidebarTab = 'types' | 'library'

/**
 * Внутренний компонент, обёрнутый в ReactFlowProvider.
 */
function VisualModelEditorInner() {
  const { id } = useParams<{ id: string }>()
  const [error, setError] = useState<string | null>(null)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [saveMessage, setSaveMessage] = useState<string | null>(null)
  const [sidebarTab, setSidebarTab] = useState<SidebarTab>('types')

  const wrapperRef = useRef<HTMLDivElement>(null)
  const libraryRef = useRef<AttributeLibraryHandle>(null)
  const reactFlowInstance = useReactFlow()

  const {
    model,
    nodes,
    edges,
    isDirty,
    setModel,
    setNodes,
    setEdges,
    setMode,
    addAttribute,
    setDirty,
  } = useVisualEditorStore()

  // ─── Загрузка данных ────────────────────────────────────────────────
  useEffect(() => {
    if (!id) return
    let cancelled = false

    const load = async () => {
      try {
        setLoading(true)
        setError(null)

        const data: VisualModelStructure = await visualEditorApi.getVisualStructure(id, true)
        if (cancelled) return
        if (!data || !data.model) throw new Error('Не удалось получить данные модели')

        setMode('edit', id)
        setModel(data.model, data.relatedModels || [], data.relationships || [])
      } catch (err: any) {
        if (cancelled) return
        console.error('Error loading visual model structure:', err)
        setError(
          err?.response?.data?.message || err?.response?.data?.error || err?.message || 'Ошибка загрузки',
        )
      } finally {
        if (!cancelled) setLoading(false)
      }
    }

    load()
    return () => { cancelled = true }
  }, [id, setModel, setMode])

  // ─── Сохранение модели ──────────────────────────────────────────────
  const handleSave = useCallback(async () => {
    if (!id || !model) return
    setSaving(true)
    setSaveMessage(null)

    try {
      const attributes = (model.attributes || []).map((attr) => ({
        id: attr.isNew ? undefined : attr.id,
        name: attr.name,
        type: attr.dataType as AttributeType,
        required: attr.required || false,
        uniqueConstraint: attr.uniqueConstraint || false,
        unit: attr.unit || undefined,
        description: attr.description || undefined,
        validationRules: attr.validationRules
          ? typeof attr.validationRules === 'string'
            ? attr.validationRules
            : JSON.stringify(attr.validationRules)
          : undefined,
      }))

      const request: UpdateModelRequest = { name: model.name, description: model.description, attributes }
      await modelsApi.update(id, request)

      setDirty(false)
      setSaveMessage('Сохранено!')

      // Перезагружаем для получения реальных ID
      const data = await visualEditorApi.getVisualStructure(id, true)
      if (data?.model) setModel(data.model, data.relatedModels || [], data.relationships || [])

      setTimeout(() => setSaveMessage(null), 3000)
    } catch (err: any) {
      console.error('Error saving model:', err)
      setSaveMessage(`Ошибка: ${err?.response?.data?.message || err?.message || 'Не удалось сохранить'}`)
      setTimeout(() => setSaveMessage(null), 5000)
    } finally {
      setSaving(false)
    }
  }, [id, model, setDirty, setModel])

  // ─── Сохранить атрибут как шаблон ───────────────────────────────────
  const handleSaveAsTemplate = useCallback(async (attr: VisualAttributeNode) => {
    try {
      const request: CreateAttributeTemplateRequest = {
        name: attr.name,
        dataType: attr.dataType,
        description: attr.description || undefined,
        validationRules: attr.validationRules || undefined,
        unit: attr.unit || undefined,
      }
      await attributeTemplateApi.create(request)
      setSaveMessage(`Шаблон «${attr.name}» сохранён!`)
      setTimeout(() => setSaveMessage(null), 3000)
      // Перезагружаем библиотеку шаблонов
      libraryRef.current?.reload()
    } catch (err: any) {
      console.error('Error saving template:', err)
      setSaveMessage(`Ошибка: ${err?.response?.data?.message || err?.message || 'Не удалось сохранить шаблон'}`)
      setTimeout(() => setSaveMessage(null), 5000)
    }
  }, [])

  // ─── Drag-and-drop ──────────────────────────────────────────────────
  const onDragOver = useCallback((e: DragEvent<HTMLDivElement>) => {
    e.preventDefault()
    e.dataTransfer.dropEffect = 'copy'
  }, [])

  const onDrop = useCallback(
    (e: DragEvent<HTMLDivElement>) => {
      e.preventDefault()
      if (!model) return

      const position = reactFlowInstance.screenToFlowPosition({
        x: e.clientX,
        y: e.clientY,
      })

      // Вариант 1: Drop типа атрибута из Toolbox
      const attrType = e.dataTransfer.getData(TOOLBOX_DRAG_TYPE) as AttributeType
      if (attrType) {
        const newAttribute: VisualAttributeNode = {
          id: crypto.randomUUID(),
          name: `attr_${(model.attributes?.length ?? 0) + 1}`,
          dataType: attrType,
          required: false,
          uniqueConstraint: false,
          validationRules: {},
          unit: undefined,
          description: '',
          position,
          parentModelId: model.id,
          isNew: true,
        }
        addAttribute(newAttribute)
        return
      }

      // Вариант 2: Drop шаблона из библиотеки
      const templateJson = e.dataTransfer.getData(TEMPLATE_DRAG_TYPE)
      if (templateJson) {
        try {
          const template: AttributeTemplate = JSON.parse(templateJson)
          const newAttribute: VisualAttributeNode = {
            id: crypto.randomUUID(),
            name: template.name,
            dataType: template.dataType,
            required: false,
            uniqueConstraint: false,
            validationRules: template.validationRules || {},
            unit: template.unit || undefined,
            description: template.description || '',
            position,
            parentModelId: model.id,
            isNew: true,
          }
          addAttribute(newAttribute)

          // Инкрементируем счётчик использования шаблона
          attributeTemplateApi.incrementUsage(template.id).catch(() => {})
          libraryRef.current?.reload()
        } catch (err) {
          console.error('Failed to parse template:', err)
        }
      }
    },
    [model, addAttribute, reactFlowInstance],
  )

  // ─── React Flow change handlers ─────────────────────────────────────
  const onNodesChange = useCallback(
    (changes: NodeChange[]) => setNodes(applyNodeChanges(changes, nodes)),
    [nodes, setNodes],
  )

  const onEdgesChange = useCallback(
    (changes: EdgeChange[]) => setEdges(applyEdgeChanges(changes, edges)),
    [edges, setEdges],
  )

  // ─── Удаление атрибута ──────────────────────────────────────────────
  const handleDeleteAttribute = useCallback(
    (attrId: string) => {
      if (!model) return
      const { deleteAttribute } = useVisualEditorStore.getState()
      deleteAttribute(attrId)
      useVisualEditorStore.setState({
        model: { ...model, attributes: (model.attributes || []).filter((a) => String(a.id) !== attrId) },
        isDirty: true,
      })
    },
    [model],
  )

  // ─── Рендеринг состояний ────────────────────────────────────────────
  if (!id) {
    return (
      <div style={{ padding: '2rem' }}>
        <div className="error">ID модели не указан</div>
        <Link to="/" className="btn btn-primary">К списку моделей</Link>
      </div>
    )
  }

  if (loading) return <div className="loading" style={{ padding: '2rem' }}>Загрузка структуры модели...</div>

  if (error) {
    return (
      <div className="visual-editor-page" style={{ padding: '2rem' }}>
        <div className="card" style={{ padding: '1.5rem' }}>
          <div style={{ padding: '1rem', marginBottom: '1rem', background: '#fee', border: '1px solid #fcc', borderRadius: '4px', color: '#c00' }}>
            <strong>Ошибка:</strong> {error}
          </div>
          <Link to={`/models/${id}`} className="btn btn-secondary">Вернуться к модели</Link>
        </div>
      </div>
    )
  }

  if (!model) {
    return (
      <div className="visual-editor-page" style={{ padding: '2rem' }}>
        <div className="card" style={{ padding: '1.5rem' }}>
          <div style={{ padding: '1rem', marginBottom: '1rem' }}>Модель не найдена</div>
          <Link to={`/models/${id}`} className="btn btn-secondary">Вернуться к модели</Link>
        </div>
      </div>
    )
  }

  // ─── Основной UI ────────────────────────────────────────────────────
  return (
    <div className="visual-editor-page">
      {/* Заголовок */}
      <div className="card" style={{ marginBottom: '1rem' }}>
        <div className="card-header">
          <div>
            <h2 className="card-title">
              Визуальный редактор: {model.name}
              {isDirty && <span style={{ color: '#e67e22', fontSize: '0.8rem', marginLeft: '0.5rem' }}>(не сохранено)</span>}
            </h2>
            {model.description && (
              <p style={{ marginTop: '0.25rem', color: '#7f8c8d', fontSize: '0.9rem' }}>{model.description}</p>
            )}
          </div>
          <div style={{ display: 'flex', gap: '0.5rem', alignItems: 'center' }}>
            {saveMessage && (
              <span style={{ fontSize: '0.85rem', color: saveMessage.startsWith('Ошибка') ? '#c00' : '#27ae60', fontWeight: 500 }}>
                {saveMessage}
              </span>
            )}
            <button className="btn btn-primary" onClick={handleSave} disabled={saving || !isDirty} style={{ opacity: saving || !isDirty ? 0.6 : 1 }}>
              {saving ? 'Сохранение...' : 'Сохранить'}
            </button>
            <Link to={`/models/${id}`} className="btn btn-secondary">Назад к модели</Link>
          </div>
        </div>
      </div>

      {/* Sidebar + Canvas */}
      <div className="visual-editor-layout">
        {/* ── Sidebar ── */}
        <div className="visual-editor-sidebar">
          {/* Вкладки: Типы / Библиотека */}
          <div style={{ display: 'flex', gap: 0, marginBottom: '0.75rem', borderBottom: '2px solid #dee2e6' }}>
            <TabButton active={sidebarTab === 'types'} onClick={() => setSidebarTab('types')}>
              Типы
            </TabButton>
            <TabButton active={sidebarTab === 'library'} onClick={() => setSidebarTab('library')}>
              Библиотека
            </TabButton>
          </div>

          {sidebarTab === 'types' && <AttributeToolbox />}
          {sidebarTab === 'library' && <AttributeLibrary ref={libraryRef} />}

          {/* Список атрибутов модели */}
          <div style={{ marginTop: '0.75rem', padding: '0.75rem', background: '#f8f9fa', borderRadius: '8px', border: '1px solid #dee2e6' }}>
            <h4 style={{ margin: '0 0 0.5rem 0', fontSize: '0.9rem', color: '#2c3e50' }}>
              Атрибуты модели ({(model.attributes || []).length})
            </h4>
            <div style={{ display: 'flex', flexDirection: 'column', gap: '0.25rem', maxHeight: '250px', overflowY: 'auto' }}>
              {(model.attributes || []).map((attr) => (
                <div
                  key={attr.id}
                  style={{
                    display: 'flex',
                    justifyContent: 'space-between',
                    alignItems: 'center',
                    padding: '0.25rem 0.5rem',
                    background: attr.isNew ? '#fff8e1' : '#fff',
                    borderRadius: '4px',
                    border: `1px solid ${attr.isNew ? '#ffe082' : '#eee'}`,
                    fontSize: '0.8rem',
                  }}
                >
                  <span style={{ flex: 1, minWidth: 0, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                    <strong>{attr.name}</strong>{' '}
                    <span style={{ color: '#7f8c8d' }}>({attr.dataType})</span>
                  </span>
                  <div style={{ display: 'flex', gap: '0.25rem', flexShrink: 0 }}>
                    <button
                      onClick={() => handleSaveAsTemplate(attr)}
                      style={{ background: 'none', border: 'none', color: '#3498db', cursor: 'pointer', fontSize: '0.75rem', padding: '0 0.2rem' }}
                      title="Сохранить как шаблон"
                    >
                      +tpl
                    </button>
                    <button
                      onClick={() => handleDeleteAttribute(String(attr.id))}
                      style={{ background: 'none', border: 'none', color: '#e74c3c', cursor: 'pointer', fontSize: '1rem', lineHeight: 1, padding: '0 0.2rem' }}
                      title="Удалить атрибут"
                    >
                      x
                    </button>
                  </div>
                </div>
              ))}
              {(model.attributes || []).length === 0 && (
                <div style={{ color: '#aaa', fontSize: '0.8rem', textAlign: 'center', padding: '0.5rem' }}>
                  Перетащите атрибуты на холст
                </div>
              )}
            </div>
          </div>
        </div>

        {/* ── Canvas ── */}
        <div ref={wrapperRef} className="visual-editor-canvas" onDragOver={onDragOver} onDrop={onDrop}>
          <ReactFlow
            nodes={nodes}
            edges={edges}
            onNodesChange={onNodesChange}
            onEdgesChange={onEdgesChange}
            fitView
            style={{ width: '100%', height: '100%' }}
          >
            <Background />
            <Controls />
            <MiniMap nodeStrokeWidth={3} zoomable pannable style={{ height: 100, width: 140 }} />
          </ReactFlow>
        </div>
      </div>
    </div>
  )
}

// ─── Tab Button ──────────────────────────────────────────────────────
function TabButton({ active, onClick, children }: { active: boolean; onClick: () => void; children: React.ReactNode }) {
  return (
    <button
      onClick={onClick}
      style={{
        flex: 1,
        padding: '0.5rem',
        border: 'none',
        borderBottom: active ? '2px solid #4a90e2' : '2px solid transparent',
        background: active ? '#fff' : '#f8f9fa',
        color: active ? '#4a90e2' : '#7f8c8d',
        fontWeight: active ? 600 : 400,
        fontSize: '0.85rem',
        cursor: 'pointer',
        transition: 'all 0.15s ease',
      }}
    >
      {children}
    </button>
  )
}

// ─── Обёртка с ReactFlowProvider ─────────────────────────────────────
export default function VisualModelEditor() {
  return (
    <ReactFlowProvider>
      <VisualModelEditorInner />
    </ReactFlowProvider>
  )
}
