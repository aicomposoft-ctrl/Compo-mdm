export interface ValidationError {
  field: string;
  message: string;
}

export interface ValidationResult {
  isValid: boolean;
  errors: ValidationError[];
}

export const validateModel = (formData: {
  name: string;
  description?: string;
  attributes: any[];
}): ValidationResult => {
  const errors: ValidationError[] = [];

  // Валидация названия модели
  if (!formData.name || !formData.name.trim()) {
    errors.push({
      field: 'name',
      message: 'Название модели обязательно для заполнения',
    });
  } else if (formData.name.trim().length < 2) {
    errors.push({
      field: 'name',
      message: 'Название модели должно содержать минимум 2 символа',
    });
  } else if (formData.name.trim().length > 255) {
    errors.push({
      field: 'name',
      message: 'Название модели не должно превышать 255 символов',
    });
  }

  // Валидация атрибутов
  if (formData.attributes && formData.attributes.length > 0) {
    formData.attributes.forEach((attr, index) => {
      const attrErrors = validateAttribute(attr, index);
      errors.push(...attrErrors);
    });
  }

  return {
    isValid: errors.length === 0,
    errors,
  };
};

export const validateAttribute = (
  attribute: any,
  index: number
): ValidationError[] => {
  const errors: ValidationError[] = [];
  const prefix = `attributes[${index}]`;

  // Валидация названия атрибута
  if (!attribute.name || !attribute.name.trim()) {
    errors.push({
      field: `${prefix}.name`,
      message: 'Название атрибута обязательно для заполнения',
    });
  } else if (attribute.name.trim().length < 1) {
    errors.push({
      field: `${prefix}.name`,
      message: 'Название атрибута не может быть пустым',
    });
  } else if (attribute.name.trim().length > 255) {
    errors.push({
      field: `${prefix}.name`,
      message: 'Название атрибута не должно превышать 255 символов',
    });
  }

  // Валидация типа
  if (!attribute.type) {
    errors.push({
      field: `${prefix}.type`,
      message: 'Тип атрибута обязателен для выбора',
    });
  }

  // Валидация для REFERENCE и REFERENCE_ARRAY
  if (
    (attribute.type === 'REFERENCE' || attribute.type === 'REFERENCE_ARRAY') &&
    !attribute.referenceModelId
  ) {
    errors.push({
      field: `${prefix}.referenceModelId`,
      message: 'Для типа Reference необходимо указать ID модели',
    });
  } else if (
    attribute.referenceModelId &&
    !isValidUUID(attribute.referenceModelId)
  ) {
    errors.push({
      field: `${prefix}.referenceModelId`,
      message: 'ID модели должен быть валидным UUID',
    });
  }

  // Валидация для ENUM
  if (attribute.type === 'ENUM') {
    if (!attribute.enumValues || !attribute.enumValues.trim()) {
      errors.push({
        field: `${prefix}.enumValues`,
        message: 'Для типа ENUM необходимо указать значения (JSON массив)',
      });
    } else {
      try {
        const parsed = JSON.parse(attribute.enumValues);
        if (!Array.isArray(parsed)) {
          errors.push({
            field: `${prefix}.enumValues`,
            message: 'Значения enum должны быть массивом',
          });
        } else if (parsed.length === 0) {
          errors.push({
            field: `${prefix}.enumValues`,
            message: 'Массив enum должен содержать хотя бы одно значение',
          });
        }
      } catch (e) {
        errors.push({
          field: `${prefix}.enumValues`,
          message: 'Неверный формат JSON. Ожидается массив: ["value1", "value2"]',
        });
      }
    }
  }

  // Валидация для COMPOSITE
  if (attribute.type === 'COMPOSITE') {
    if (!attribute.compositeSchema || !attribute.compositeSchema.trim()) {
      errors.push({
        field: `${prefix}.compositeSchema`,
        message: 'Для типа COMPOSITE необходимо указать схему (JSON объект)',
      });
    } else {
      try {
        const parsed = JSON.parse(attribute.compositeSchema);
        if (typeof parsed !== 'object' || Array.isArray(parsed)) {
          errors.push({
            field: `${prefix}.compositeSchema`,
            message: 'Схема composite должна быть объектом',
          });
        }
      } catch (e) {
        errors.push({
          field: `${prefix}.compositeSchema`,
          message: 'Неверный формат JSON. Ожидается объект: {"field1": "string"}',
        });
      }
    }
  }

  return errors;
};

export const isValidUUID = (str: string): boolean => {
  const uuidRegex =
    /^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i;
  return uuidRegex.test(str);
};

export const getFieldError = (
  errors: ValidationError[],
  fieldPath: string
): string | null => {
  const error = errors.find((e) => e.field === fieldPath);
  return error ? error.message : null;
};
