import { DragEvent } from 'react';
import { AttributeType } from '../../types';
import '../../styles/AttributeToolbox.css';

/**
 * MIME-тип, используемый для передачи типа атрибута через HTML5 dataTransfer.
 * Этот же тип проверяется в обработчике onDrop в VisualModelEditor.
 */
export const TOOLBOX_DRAG_TYPE = 'application/x-mdm-attribute-type';

interface DraggableAttributeTypeProps {
  type: AttributeType;
  icon: string;
  label: string;
}

function DraggableAttributeType({ type, icon, label }: DraggableAttributeTypeProps) {
  const onDragStart = (e: DragEvent<HTMLDivElement>) => {
    // Записываем тип атрибута в dataTransfer
    e.dataTransfer.setData(TOOLBOX_DRAG_TYPE, type);
    e.dataTransfer.effectAllowed = 'copy';
  };

  return (
    <div
      draggable
      onDragStart={onDragStart}
      className="draggable-attribute-type"
      title={`Перетащите на холст чтобы добавить ${label}`}
    >
      <span className="attribute-icon">{icon}</span>
      <span className="attribute-label">{label}</span>
    </div>
  );
}

const ATTRIBUTE_TYPES: Array<{ type: AttributeType; icon: string; label: string }> = [
  { type: AttributeType.STRING, icon: 'Aa', label: 'String' },
  { type: AttributeType.INTEGER, icon: '#', label: 'Integer' },
  { type: AttributeType.FLOAT, icon: '#.#', label: 'Float' },
  { type: AttributeType.DATE, icon: 'D', label: 'Date' },
  { type: AttributeType.TIME, icon: 'T', label: 'Time' },
  { type: AttributeType.DATETIME, icon: 'DT', label: 'DateTime' },
  { type: AttributeType.BOOLEAN, icon: '?', label: 'Boolean' },
  { type: AttributeType.COMPOSITE, icon: '{}', label: 'Composite' },
  { type: AttributeType.REFERENCE, icon: '->', label: 'Reference' },
  { type: AttributeType.REFERENCE_ARRAY, icon: '=>', label: 'Ref Array' },
  { type: AttributeType.ENUM, icon: '|', label: 'Enum' },
];

export default function AttributeToolbox() {
  return (
    <div className="attribute-toolbox">
      <h3>Атрибуты</h3>
      <p style={{ fontSize: '0.75rem', color: '#7f8c8d', margin: '0 0 0.75rem 0' }}>
        Перетащите на холст
      </p>
      <div className="toolbox-sections">
        <Section title="Простые типы" items={ATTRIBUTE_TYPES.slice(0, 7)} />
        <Section title="Составные" items={ATTRIBUTE_TYPES.slice(7, 8)} />
        <Section title="Ссылочные" items={ATTRIBUTE_TYPES.slice(8, 10)} />
        <Section title="Перечислимые" items={ATTRIBUTE_TYPES.slice(10)} />
      </div>
    </div>
  );
}

function Section({
  title,
  items,
}: {
  title: string;
  items: Array<{ type: AttributeType; icon: string; label: string }>;
}) {
  return (
    <div className="toolbox-section">
      <h4>{title}</h4>
      <div className="attribute-types">
        {items.map((attr) => (
          <DraggableAttributeType
            key={attr.type}
            type={attr.type}
            icon={attr.icon}
            label={attr.label}
          />
        ))}
      </div>
    </div>
  );
}
