import { useState, useEffect, useRef } from 'react';
import { recordsApi } from '../services/api';
import { Record } from '../types';
import '../styles/ReferenceArraySelect.css';

interface ReferenceArraySelectProps {
  modelId: string;
  value: string[];
  onChange: (value: string[]) => void;
  onBlur?: () => void;
  placeholder?: string;
  required?: boolean;
  disabled?: boolean;
  error?: boolean;
}

function ReferenceArraySelect({
  modelId,
  value = [],
  onChange,
  onBlur,
  placeholder = 'Выберите записи...',
  required = false,
  disabled = false,
  error = false,
}: ReferenceArraySelectProps) {
  const [options, setOptions] = useState<Record[]>([]);
  const [filteredOptions, setFilteredOptions] = useState<Record[]>([]);
  const [searchTerm, setSearchTerm] = useState('');
  const [isOpen, setIsOpen] = useState(false);
  const [loading, setLoading] = useState(false);
  const [selectedRecords, setSelectedRecords] = useState<Record[]>([]);
  const wrapperRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    loadRecords();
  }, [modelId]);

  useEffect(() => {
    // Обновляем выбранные записи при изменении value
    if (value.length === 0) {
      setSelectedRecords([]);
    } else {
      const selected = options.filter((r) => value.includes(r.id));
      setSelectedRecords(selected);
      
      // Если некоторые записи не найдены в options, загружаем их отдельно
      const missingIds = value.filter((id) => !options.find((r) => r.id === id));
      if (missingIds.length > 0) {
        loadMissingRecords(missingIds);
      }
    }
  }, [value, options]);

  useEffect(() => {
    if (searchTerm.trim() === '') {
      setFilteredOptions(options);
    } else {
      const term = searchTerm.toLowerCase();
      setFilteredOptions(
        options.filter((record) => {
          const header = getHeaderValue(record);
          return header.toLowerCase().includes(term) || record.id.toLowerCase().includes(term);
        })
      );
    }
  }, [searchTerm, options]);

  useEffect(() => {
    function handleClickOutside(event: MouseEvent) {
      if (wrapperRef.current && !wrapperRef.current.contains(event.target as Node)) {
        setIsOpen(false);
      }
    }

    document.addEventListener('mousedown', handleClickOutside);
    return () => {
      document.removeEventListener('mousedown', handleClickOutside);
    };
  }, []);

  const loadRecords = async () => {
    try {
      setLoading(true);
      const records = await recordsApi.getByModelId(modelId);
      // Фильтруем только активные записи (status !== 'deleted')
      const activeRecords = records.filter((r) => r.status !== 'deleted');
      setOptions(activeRecords);
      setFilteredOptions(activeRecords);
    } catch (error) {
      console.error('Error loading reference records:', error);
      setOptions([]);
      setFilteredOptions([]);
    } finally {
      setLoading(false);
    }
  };

  const loadMissingRecords = async (ids: string[]) => {
    try {
      const records = await Promise.all(
        ids.map((id) => recordsApi.getById(modelId, id).catch(() => null))
      );
      const validRecords = records.filter((r): r is Record => r !== null && r.status !== 'deleted');
      setOptions((prev) => [...prev, ...validRecords]);
      setFilteredOptions((prev) => [...prev, ...validRecords]);
    } catch (error) {
      console.error('Error loading missing records:', error);
    }
  };

  const getHeaderValue = (record: Record): string => {
    // Ищем поле header, name, title или первое строковое поле
    const data = record.data || {};
    if (data.header) return String(data.header);
    if (data.name) return String(data.name);
    if (data.title) return String(data.title);
    
    // Берем первое непустое строковое значение
    for (const key in data) {
      const val = data[key];
      if (typeof val === 'string' && val.trim() !== '') {
        return val;
      }
    }
    
    // Если ничего не найдено, показываем ID
    return record.id.substring(0, 8) + '...';
  };

  const handleToggle = (record: Record) => {
    const isSelected = value.includes(record.id);
    let newValue: string[];
    
    if (isSelected) {
      newValue = value.filter((id) => id !== record.id);
    } else {
      newValue = [...value, record.id];
    }
    
    onChange(newValue);
    
    // Обновляем локальное состояние
    if (isSelected) {
      setSelectedRecords((prev) => prev.filter((r) => r.id !== record.id));
    } else {
      setSelectedRecords((prev) => [...prev, record]);
    }
  };

  const handleRemove = (recordId: string) => {
    const newValue = value.filter((id) => id !== recordId);
    onChange(newValue);
    setSelectedRecords((prev) => prev.filter((r) => r.id !== recordId));
  };

  return (
    <div className="reference-array-select-wrapper" ref={wrapperRef}>
      {/* Показываем выбранные записи */}
      {selectedRecords.length > 0 && (
        <div className="reference-array-select-selected">
          {selectedRecords.map((record) => (
            <span key={record.id} className="reference-array-select-tag">
              {getHeaderValue(record)}
              {!disabled && (
                <button
                  className="reference-array-select-tag-remove"
                  onClick={() => handleRemove(record.id)}
                >
                  ×
                </button>
              )}
            </span>
          ))}
        </div>
      )}

      {/* Поле для открытия выпадающего списка */}
      <div
        className={`reference-array-select ${error ? 'reference-array-select-error' : ''} ${disabled ? 'reference-array-select-disabled' : ''}`}
        onClick={() => !disabled && setIsOpen(!isOpen)}
      >
        {loading ? (
          <span className="reference-array-select-placeholder">Загрузка...</span>
        ) : (
          <span className="reference-array-select-placeholder">
            {selectedRecords.length > 0 ? 'Выбрать еще...' : placeholder}
            {required && <span className="required">*</span>}
          </span>
        )}
        <span className="reference-array-select-arrow">▼</span>
      </div>

      {isOpen && !disabled && (
        <div className="reference-array-select-dropdown">
          <div className="reference-array-select-search">
            <input
              type="text"
              className="reference-array-select-search-input"
              placeholder="Поиск..."
              value={searchTerm}
              onChange={(e) => setSearchTerm(e.target.value)}
              onClick={(e) => e.stopPropagation()}
            />
          </div>
          <div className="reference-array-select-options">
            {filteredOptions.length === 0 ? (
              <div className="reference-array-select-empty">
                {loading ? 'Загрузка...' : searchTerm ? 'Ничего не найдено' : 'Нет записей'}
              </div>
            ) : (
              filteredOptions.map((record) => {
                const isSelected = value.includes(record.id);
                return (
                  <label
                    key={record.id}
                    className={`reference-array-select-option ${isSelected ? 'reference-array-select-option-selected' : ''}`}
                    onClick={(e) => e.stopPropagation()}
                  >
                    <input
                      type="checkbox"
                      checked={isSelected}
                      onChange={() => handleToggle(record)}
                    />
                    <span className="reference-array-select-option-text">
                      {getHeaderValue(record)}
                    </span>
                    <span className="reference-array-select-option-id">
                      {record.id.substring(0, 8)}...
                    </span>
                  </label>
                );
              })
            )}
          </div>
        </div>
      )}
    </div>
  );
}

export default ReferenceArraySelect;
