/**
 * DragOverlay для отображения перетаскиваемого элемента вне панели.
 * Решает проблему "застревания" при перетаскивании из toolbar.
 */
import { DragOverlay } from '@dnd-kit/core';
import { AttributeType } from '../../types';

const ATTRIBUTE_LABELS: Record<string, string> = {
  STRING: 'String',
  INTEGER: 'Integer',
  FLOAT: 'Float',
  DATE: 'Date',
  TIME: 'Time',
  DATETIME: 'DateTime',
  BOOLEAN: 'Boolean',
  COMPOSITE: 'Composite',
  REFERENCE: 'Reference',
  REFERENCE_ARRAY: 'Reference Array',
  ENUM: 'Enum',
};

const ATTRIBUTE_ICONS: Record<string, string> = {
  STRING: '📝',
  INTEGER: '🔢',
  FLOAT: '🔢',
  DATE: '📅',
  TIME: '🕐',
  DATETIME: '📆',
  BOOLEAN: '☑️',
  COMPOSITE: '📦',
  REFERENCE: '🔗',
  REFERENCE_ARRAY: '🔗🔗',
  ENUM: '📋',
};

interface ToolboxDragOverlayProps {
  activeId: string | null;
}

export default function ToolboxDragOverlay({ activeId }: ToolboxDragOverlayProps) {
  if (!activeId || !activeId.startsWith('toolbox-')) return null;

  const attributeType = activeId.replace('toolbox-', '') as AttributeType;
  const label = ATTRIBUTE_LABELS[attributeType] ?? attributeType;
  const icon = ATTRIBUTE_ICONS[attributeType] ?? '📌';

  return (
    <DragOverlay dropAnimation={null}>
      <div className="draggable-attribute-type draggable-attribute-type-overlay">
        <span className="attribute-icon">{icon}</span>
        <span className="attribute-label">{label}</span>
      </div>
    </DragOverlay>
  );
}
