import { useState, useEffect, useRef } from 'react';
import { recordsApi } from '../services/api';
import { Record } from '../types';
import '../styles/ReferenceSelect.css';

interface ReferenceSelectProps {
  modelId: string;
  value: string;
  onChange: (value: string) => void;
  onBlur?: () => void;
  placeholder?: string;
  required?: boolean;
  disabled?: boolean;
  error?: boolean;
}

function ReferenceSelect({
  modelId,
  value,
  onChange,
  onBlur,
  placeholder = 'Выберите запись...',
  required = false,
  disabled = false,
  error = false,
}: ReferenceSelectProps) {
  const [options, setOptions] = useState<Record[]>([]);
  const [filteredOptions, setFilteredOptions] = useState<Record[]>([]);
  const [searchTerm, setSearchTerm] = useState('');
  const [isOpen, setIsOpen] = useState(false);
  const [loading, setLoading] = useState(false);
  const [selectedRecord, setSelectedRecord] = useState<Record | null>(null);
  const wrapperRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    loadRecords();
  }, [modelId]);

  useEffect(() => {
    // Загружаем выбранную запись, если есть value
    if (value && options.length === 0) {
      loadSelectedRecord();
    } else if (value) {
      const found = options.find((r) => r.id === value);
      setSelectedRecord(found || null);
    } else {
      setSelectedRecord(null);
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

  const loadSelectedRecord = async () => {
    if (!value) return;
    try {
      const record = await recordsApi.getById(modelId, value);
      if (record.status !== 'deleted') {
        setSelectedRecord(record);
        setOptions([record]);
        setFilteredOptions([record]);
      }
    } catch (error) {
      console.error('Error loading selected record:', error);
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

  const handleSelect = (record: Record) => {
    onChange(record.id);
    setSelectedRecord(record);
    setIsOpen(false);
    setSearchTerm('');
    if (onBlur) onBlur();
  };

  const handleClear = () => {
    onChange('');
    setSelectedRecord(null);
    setSearchTerm('');
  };

  return (
    <div className="reference-select-wrapper" ref={wrapperRef}>
      <div
        className={`reference-select ${error ? 'reference-select-error' : ''} ${disabled ? 'reference-select-disabled' : ''}`}
        onClick={() => !disabled && setIsOpen(!isOpen)}
      >
        {loading ? (
          <span className="reference-select-placeholder">Загрузка...</span>
        ) : selectedRecord ? (
          <div className="reference-select-value">
            <span>{getHeaderValue(selectedRecord)}</span>
            {!disabled && (
              <button
                className="reference-select-clear"
                onClick={(e) => {
                  e.stopPropagation();
                  handleClear();
                }}
              >
                ×
              </button>
            )}
          </div>
        ) : (
          <span className="reference-select-placeholder">
            {placeholder} {required && <span className="required">*</span>}
          </span>
        )}
        <span className="reference-select-arrow">▼</span>
      </div>

      {isOpen && !disabled && (
        <div className="reference-select-dropdown">
          <div className="reference-select-search">
            <input
              type="text"
              className="reference-select-search-input"
              placeholder="Поиск..."
              value={searchTerm}
              onChange={(e) => setSearchTerm(e.target.value)}
              onClick={(e) => e.stopPropagation()}
            />
          </div>
          <div className="reference-select-options">
            {filteredOptions.length === 0 ? (
              <div className="reference-select-empty">
                {loading ? 'Загрузка...' : searchTerm ? 'Ничего не найдено' : 'Нет записей'}
              </div>
            ) : (
              filteredOptions.map((record) => (
                <div
                  key={record.id}
                  className={`reference-select-option ${selectedRecord?.id === record.id ? 'reference-select-option-selected' : ''}`}
                  onClick={() => handleSelect(record)}
                >
                  <span className="reference-select-option-text">
                    {getHeaderValue(record)}
                  </span>
                  <span className="reference-select-option-id">
                    {record.id.substring(0, 8)}...
                  </span>
                </div>
              ))
            )}
          </div>
        </div>
      )}
    </div>
  );
}

export default ReferenceSelect;
