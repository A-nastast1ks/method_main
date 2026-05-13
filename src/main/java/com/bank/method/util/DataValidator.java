package com.bank.method.util;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Утилитарный класс для валидации данных
 */
@Component
@Slf4j
public class DataValidator {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@(.+)$");
    
    // Поддерживаемые форматы дат
    private static final List<DateTimeFormatter> DATE_FORMATTERS = List.of(
            DateTimeFormatter.ofPattern("yyyy-MM-dd"),
            DateTimeFormatter.ofPattern("dd.MM.yyyy"),
            DateTimeFormatter.ofPattern("MM/dd/yyyy"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
            DateTimeFormatter.ISO_LOCAL_DATE
    );

    /**
     * Валидировать дату
     */
    public ValidationResult validateDate(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) {
            return ValidationResult.error("Дата не может быть пустой");
        }

        try {
            LocalDate date = parseDate(dateStr.trim());
            return ValidationResult.success(date);
        } catch (Exception e) {
            return ValidationResult.error(
                    "Неверный формат даты: " + dateStr + ". Используйте YYYY-MM-DD или DD.MM.YYYY"
            );
        }
    }

    /**
     * Распарсить дату из строки (пробует несколько форматов)
     */
    public LocalDate parseDate(String dateStr) {
        String trimmed = dateStr.trim();
        
        for (DateTimeFormatter formatter : DATE_FORMATTERS) {
            try {
                return LocalDate.parse(trimmed, formatter);
            } catch (DateTimeParseException e) {
                // Пробуем следующий формат
            }
        }
        
        throw new DateTimeParseException(
                "Не удалось распознать дату: " + dateStr, 
                dateStr, 
                0
        );
    }

    /**
     * Валидировать числовое значение
     */
    public ValidationResult validateValue(String valueStr) {
        if (valueStr == null || valueStr.trim().isEmpty()) {
            return ValidationResult.error("Значение не может быть пустым");
        }

        try {
            // Заменяем запятую на точку для десятичных чисел
            String normalized = valueStr.trim().replace(',', '.');
            Double value = Double.parseDouble(normalized);
            
            if (value.isNaN() || value.isInfinite()) {
                return ValidationResult.error("Некорректное числовое значение");
            }
            
            return ValidationResult.success(value);
        } catch (NumberFormatException e) {
            return ValidationResult.error("Неверный формат числа: " + valueStr);
        }
    }

    /**
     * Валидировать категорию риска
     */
    public ValidationResult validateCategory(String category) {
        if (category == null || category.trim().isEmpty()) {
            return ValidationResult.error("Категория риска не может быть пустой");
        }

        String trimmed = category.trim();
        
        if (trimmed.length() < 2) {
            return ValidationResult.error("Категория слишком короткая");
        }

        if (trimmed.length() > 50) {
            return ValidationResult.error("Категория слишком длинная (максимум 50 символов)");
        }

        return ValidationResult.success(trimmed);
    }

    /**
     * Валидировать статус риска
     */
    public ValidationResult validateStatus(String status) {
        if (status == null || status.trim().isEmpty()) {
            // Статус опционален - может быть определен автоматически
            return ValidationResult.success(null);
        }

        String trimmed = status.trim().toLowerCase();
        
        // Проверка на стандартные значения
        List<String> validStatuses = List.of(
                "низкий риск", "средний риск", "высокий риск", "критический риск",
                "low", "medium", "high", "critical"
        );

        if (!validStatuses.contains(trimmed)) {
            log.warn("Нестандартный статус риска: {}", status);
            // Не ошибкa, просто предупреждение
        }

        return ValidationResult.success(trimmed);
    }

    /**
     * Валидировать размер файла
     */
    public ValidationResult validateFileSize(long fileSize, long maxSize) {
        if (fileSize <= 0) {
            return ValidationResult.error("Файл пустой");
        }

        if (fileSize > maxSize) {
            double sizeMB = fileSize / (1024.0 * 1024.0);
            double maxMB = maxSize / (1024.0 * 1024.0);
            return ValidationResult.error(
                    String.format("Файл слишком большой: %.2f MB (максимум %.2f MB)", sizeMB, maxMB)
            );
        }

        return ValidationResult.success(true);
    }

    /**
     * Валидировать расширение файла
     */
    public ValidationResult validateFileExtension(String fileName) {
        if (fileName == null || fileName.isEmpty()) {
            return ValidationResult.error("Имя файла не может быть пустым");
        }

        if (!fileName.toLowerCase().endsWith(".csv")) {
            return ValidationResult.error("Файл должен быть в формате CSV");
        }

        return ValidationResult.success(true);
    }

    /**
     * Класс для результата валидации
     */
    public static class ValidationResult {
        private final boolean success;
        private final String errorMessage;
        private final Object value;

        private ValidationResult(boolean success, String errorMessage, Object value) {
            this.success = success;
            this.errorMessage = errorMessage;
            this.value = value;
        }

        public static ValidationResult success(Object value) {
            return new ValidationResult(true, null, value);
        }

        public static ValidationResult error(String message) {
            return new ValidationResult(false, message, null);
        }

        public boolean isSuccess() {
            return success;
        }

        public String getErrorMessage() {
            return errorMessage;
        }

        @SuppressWarnings("unchecked")
        public <T> T getValue() {
            return (T) value;
        }
    }
}
