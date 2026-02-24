import { create } from 'zustand';
import { Node, Edge } from 'reactflow';
import { VisualModelNode, VisualAttributeNode, VisualRelationshipEdge, ValidationError } from '../types';

// ─── Интерфейс состояния ─────────────────────────────────────────────

interface VisualEditorState {
  model: VisualModelNode | null;
  relatedModels: VisualModelNode[];

  nodes: Node[];
  edges: Edge[];

  selectedNode: Node | null;
  selectedEdge: Edge | null;

  mode: 'create' | 'edit';
  modelId: string | null;
  isDirty: boolean;
  isSaving: boolean;
  isLoading: boolean;

  validationErrors: ValidationError[];
  layoutType: 'circular' | 'hierarchical' | 'force-directed';

  // Действия
  setModel: (
    model: VisualModelNode,
    relatedModels?: VisualModelNode[],
    relationships?: VisualRelationshipEdge[],
  ) => void;
  setNodes: (nodes: Node[]) => void;
  setEdges: (edges: Edge[]) => void;
  addAttribute: (attribute: VisualAttributeNode) => void;
  updateAttribute: (id: string, updates: Partial<VisualAttributeNode>) => void;
  deleteAttribute: (id: string) => void;
  selectNode: (node: Node | null) => void;
  selectEdge: (edge: Edge | null) => void;
  setMode: (mode: 'create' | 'edit', modelId?: string | null) => void;
  setDirty: (dirty: boolean) => void;
  setSaving: (saving: boolean) => void;
  setLoading: (loading: boolean) => void;
  setValidationErrors: (errors: ValidationError[]) => void;
  reset: () => void;
}

// ─── Утилиты ─────────────────────────────────────────────────────────

const CENTER = { x: 400, y: 300 };

/** Распределяет атрибуты вокруг центра модели по кругу */
function calcAttributePosition(
  modelPos: { x: number; y: number },
  index: number,
  total: number,
) {
  const radius = 180 + Math.floor(index / 8) * 100;
  const count = Math.max(total, 1);
  const angle = (2 * Math.PI * index) / count - Math.PI / 2;
  return {
    x: modelPos.x + radius * Math.cos(angle),
    y: modelPos.y + radius * Math.sin(angle),
  };
}

// ─── Стили узлов ─────────────────────────────────────────────────────

const MODEL_NODE_STYLE: React.CSSProperties = {
  background: '#4a90e2',
  color: '#fff',
  border: '2px solid #2c5aa0',
  borderRadius: '8px',
  padding: '10px',
  fontWeight: 'bold',
  fontSize: '14px',
  width: 200,
};

const RELATED_MODEL_NODE_STYLE: React.CSSProperties = {
  background: '#f0ad4e',
  color: '#fff',
  border: '2px solid #d68910',
  borderRadius: '8px',
  padding: '10px',
  fontWeight: 'bold',
  fontSize: '14px',
  width: 200,
};

const ATTR_NODE_STYLE: React.CSSProperties = {
  background: '#e8f4f8',
  border: '1px solid #4a90e2',
  borderRadius: '6px',
  fontSize: '12px',
  padding: '6px 10px',
  width: 160,
};

// ─── Store ───────────────────────────────────────────────────────────

export const useVisualEditorStore = create<VisualEditorState>((set, get) => ({
  model: null,
  relatedModels: [],
  nodes: [],
  edges: [],
  selectedNode: null,
  selectedEdge: null,
  mode: 'create',
  modelId: null,
  isDirty: false,
  isSaving: false,
  isLoading: false,
  validationErrors: [],
  layoutType: 'circular',

  // ─── setModel ────────────────────────────────────────────────────────
  setModel: (model, relatedModels = [], relationships = []) => {
    if (!model || !model.id) {
      console.error('setModel: invalid model', model);
      return;
    }

    const nodes: Node[] = [];
    const edges: Edge[] = [];

    const modelId = String(model.id);
    const modelPos = model.position || CENTER;

    // 1. Узел основной модели
    nodes.push({
      id: modelId,
      type: 'default',
      position: modelPos,
      data: { label: model.name || 'Unnamed Model', nodeType: 'model' },
      style: MODEL_NODE_STYLE,
    });

    // 2. Атрибуты основной модели
    const attrs = model.attributes || [];
    attrs.forEach((attr, idx) => {
      if (!attr?.id) return;
      const attrId = String(attr.id);
      const pos =
        attr.position && (attr.position.x !== 960 || attr.position.y !== 540)
          ? attr.position
          : calcAttributePosition(modelPos, idx, attrs.length);

      nodes.push({
        id: attrId,
        type: 'default',
        position: pos,
        data: {
          label: `${attr.name} (${attr.dataType})`,
          nodeType: 'attribute',
          dataType: attr.dataType,
          required: attr.required,
        },
        style: ATTR_NODE_STYLE,
      });

      edges.push({
        id: `e-${modelId}-${attrId}`,
        source: modelId,
        target: attrId,
        type: 'smoothstep',
        style: { stroke: '#4a90e2', strokeWidth: 2 },
      });
    });

    // 3. Связанные модели
    (relatedModels || []).forEach((rm, idx) => {
      if (!rm?.id) return;
      const rmId = String(rm.id);
      const angle = (2 * Math.PI * idx) / Math.max(relatedModels.length, 1);
      const rmPos = rm.position || {
        x: modelPos.x + 450 * Math.cos(angle),
        y: modelPos.y + 350 * Math.sin(angle),
      };

      nodes.push({
        id: rmId,
        type: 'default',
        position: rmPos,
        data: { label: rm.name || 'Unnamed Model', nodeType: 'relatedModel' },
        style: RELATED_MODEL_NODE_STYLE,
      });
    });

    // 4. Рёбра между моделями (relationships)
    (relationships || []).forEach((rel) => {
      if (!rel?.id) return;

      const cardMap: Record<string, string> = {
        ONE_TO_ONE: '1:1',
        ONE_TO_MANY: '1:N',
        MANY_TO_MANY: 'N:M',
      };
      const cardLabel = rel.cardinality ? cardMap[rel.cardinality] || rel.cardinality : '';
      const label = [rel.relationshipTypeName || rel.relationshipType, cardLabel]
        .filter(Boolean)
        .join(' ');

      const strokeColor =
        rel.cardinality === 'ONE_TO_ONE'
          ? '#5cb85c'
          : rel.cardinality === 'ONE_TO_MANY'
            ? '#5bc0de'
            : '#f0ad4e';

      edges.push({
        id: `rel-${rel.id}`,
        source: String(rel.sourceModelId),
        target: String(rel.targetModelId),
        type: 'smoothstep',
        animated: rel.cardinality === 'MANY_TO_MANY',
        label,
        style: { stroke: strokeColor, strokeWidth: 2.5 },
        labelStyle: { fill: strokeColor, fontWeight: 700, fontSize: 12 },
        labelBgStyle: { fill: '#fff', fillOpacity: 0.9 },
      });
    });

    set({
      model,
      relatedModels,
      nodes,
      edges,
      isDirty: false,
      selectedNode: null,
      selectedEdge: null,
    });
  },

  // ─── setNodes / setEdges ─────────────────────────────────────────────
  setNodes: (nodes) => set({ nodes }),
  setEdges: (edges) => set({ edges }),

  // ─── addAttribute ────────────────────────────────────────────────────
  addAttribute: (attribute) => {
    const { nodes, edges, model } = get();
    if (!model) return;

    const attrId = String(attribute.id);
    const modelId = String(model.id);

    const attrNode: Node = {
      id: attrId,
      type: 'default',
      position: attribute.position || CENTER,
      data: {
        label: `${attribute.name} (${attribute.dataType})`,
        nodeType: 'attribute',
        dataType: attribute.dataType,
        required: attribute.required,
      },
      style: ATTR_NODE_STYLE,
    };

    const newEdge: Edge = {
      id: `e-${modelId}-${attrId}`,
      source: modelId,
      target: attrId,
      type: 'smoothstep',
      style: { stroke: '#4a90e2', strokeWidth: 2 },
    };

    const updatedModel: VisualModelNode = {
      ...model,
      attributes: [...(model.attributes || []), attribute],
    };

    set({
      model: updatedModel,
      nodes: [...nodes, attrNode],
      edges: [...edges, newEdge],
      isDirty: true,
    });
  },

  // ─── updateAttribute ────────────────────────────────────────────────
  updateAttribute: (id, updates) => {
    const { nodes } = get();
    set({
      nodes: nodes.map((node) =>
        node.id === id
          ? {
              ...node,
              data: {
                ...node.data,
                ...updates,
                label: updates.name
                  ? `${updates.name} (${updates.dataType || node.data.dataType})`
                  : node.data.label,
              },
            }
          : node,
      ),
      isDirty: true,
    });
  },

  // ─── deleteAttribute ────────────────────────────────────────────────
  deleteAttribute: (id) => {
    const { nodes, edges } = get();
    set({
      nodes: nodes.filter((n) => n.id !== id),
      edges: edges.filter((e) => e.target !== id),
      isDirty: true,
    });
  },

  selectNode: (node) => set({ selectedNode: node, selectedEdge: null }),
  selectEdge: (edge) => set({ selectedEdge: edge, selectedNode: null }),

  setMode: (mode, modelId = null) => set({ mode, modelId }),
  setDirty: (dirty) => set({ isDirty: dirty }),
  setSaving: (saving) => set({ isSaving: saving }),
  setLoading: (loading) => set({ isLoading: loading }),
  setValidationErrors: (errors) => set({ validationErrors: errors }),

  reset: () =>
    set({
      model: null,
      relatedModels: [],
      nodes: [],
      edges: [],
      selectedNode: null,
      selectedEdge: null,
      mode: 'create',
      modelId: null,
      isDirty: false,
      isSaving: false,
      isLoading: false,
      validationErrors: [],
    }),
}));
