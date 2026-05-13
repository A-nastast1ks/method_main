package com.bank.method.util;

import com.bank.method.model.RiskStatus;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Утилитарный класс для нормализации и очистки данных
 */
@Component
@Slf4j
public class DataNormalizer {

    /**
     * Нормализовать статус риска
     * Приводит различные варианты написания к стандартным значениям
     */
    public String normalizeStatus(String status, Double value) {
        if (status == null || status.trim().isEmpty()) {
            // Автоматическое определение статуса на основе значения
            return RiskStatus.fromValue(value).getDisplayName();
        }

        String normalized = status.trim().toLowerCase();

        // Маппинг различных вариантов написания
        // Используем contains для проверки, содержит ли входная строка ключевое слово
        Map<String, String> statusMapping = new LinkedHashMap<>();
        
        statusMapping.put("низкий риск", "низкий риск");
        statusMapping.put("низкий", "низкий риск");
        statusMapping.put("low", "низкий риск");
        statusMapping.put("l", "низкий риск");
        statusMapping.put("минимальный", "низкий риск");
        
        statusMapping.put("средний риск", "средний риск");
        statusMapping.put("средний", "средний риск");
        statusMapping.put("medium", "средний риск");
        statusMapping.put("m", "средний риск");
        statusMapping.put("нормальный", "средний риск");
        
        statusMapping.put("высокий риск", "высокий риск");
        statusMapping.put("высокий", "высокий риск");
        statusMapping.put("high", "высокий риск");
        statusMapping.put("h", "высокий риск");
        
        statusMapping.put("критический риск", "критический риск");
        statusMapping.put("критический", "критический риск");
        statusMapping.put("critical", "критический риск");
        statusMapping.put("crit", "критический риск");
        statusMapping.put("c", "критический риск");
        statusMapping.put("максимальный", "критический риск");

        // Сначала проверяем точное совпадение
        if (statusMapping.containsKey(normalized)) {
            return statusMapping.get(normalized);
        }
        
        // Затем проверяем, содержит ли входная строка ключевое слово
        for (Map.Entry<String, String> entry : statusMapping.entrySet()) {
            String keyword = entry.getKey();
            // Проверяем в обе стороны: "низкий риск" содержит "низкий" И "низкий" содержится в "низкий риск"
            if (normalized.contains(keyword) || keyword.contains(normalized)) {
                return entry.getValue();
            }
        }

        // Если не нашли соответствие, используем автоматическое определение
        log.warn("Неизвестный статус риска: '{}', используем автоматическое определение по значению {}", status, value);
        return RiskStatus.fromValue(value).getDisplayName();
    }

    /**
     * Нормализовать категорию риска
     */
    public String normalizeCategory(String category) {
        if (category == null || category.trim().isEmpty()) {
            return "не определено";
        }

        String normalized = category.trim().toLowerCase();

        // Маппинг категорий
        Map<List<String>, String> categoryMapping = new HashMap<>();
        
        categoryMapping.put(Arrays.asList("финансовый", "finance", "financial"), "финансовый");
        categoryMapping.put(Arrays.asList("операционный", "operational", "ops"), "операционный");
        categoryMapping.put(Arrays.asList("рыночный", "market"), "рыночный");
        categoryMapping.put(Arrays.asList("кредитный", "credit"), "кредитный");
        categoryMapping.put(Arrays.asList("ликвидность", "liquidity"), "ликвидность");
        categoryMapping.put(Arrays.asList("стратегический", "strategic"), "стратегический");
        categoryMapping.put(Arrays.asList("соответствие", "compliance", "регуляторный"), "соответствие требованиям");
        categoryMapping.put(Arrays.asList("репутационный", "reputational"), "репутационный");

        for (Map.Entry<List<String>, String> entry : categoryMapping.entrySet()) {
            if (entry.getKey().contains(normalized)) {
                return entry.getValue();
            }
        }

        // Возвращаем оригинальное значение с капитализацией
        return category.trim();
    }

    /**
     * Очистить числовое значение
     */
    public Double cleanValue(String valueStr) {
        if (valueStr == null || valueStr.trim().isEmpty()) {
            return null;
        }

        try {
            // Удаляем пробелы и заменяем запятую на точку
            String cleaned = valueStr.trim()
                    .replace(" ", "")
                    .replace(",", ".");
            
            // Удаляем символы валют
            cleaned = cleaned.replaceAll("[₽$€£¥]", "");
            
            return Double.parseDouble(cleaned);
        } catch (NumberFormatException e) {
            log.warn("Не удалось очистить значение: {}", valueStr);
            return null;
        }
    }

    /**
     * Обработать пропущенные значения (imputation)
     * Заменяет null средним значением
     */
    public List<Double> handleMissingValues(List<Double> values) {
        if (values == null || values.isEmpty()) {
            return values;
        }

        // Вычисляем среднее значение только из non-null значений
        List<Double> nonNullValues = values.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        if (nonNullValues.isEmpty()) {
            return values.stream().map(v -> v != null ? v : 0.0).collect(Collectors.toList());
        }

        double mean = nonNullValues.stream()
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(0.0);

        // Заменяем null средним значением
        return values.stream()
                .map(v -> v != null ? v : mean)
                .collect(Collectors.toList());
    }

    /**
     * Удалить выбросы (outliers) методом IQR
     */
    public List<Double> removeOutliers(List<Double> values) {
        if (values == null || values.size() < 4) {
            return values;
        }

        List<Double> sorted = values.stream()
                .sorted()
                .collect(Collectors.toList());

        int q1Index = sorted.size() / 4;
        int q3Index = (sorted.size() * 3) / 4;

        double q1 = sorted.get(q1Index);
        double q3 = sorted.get(q3Index);
        double iqr = q3 - q1;

        double lowerBound = q1 - 1.5 * iqr;
        double upperBound = q3 + 1.5 * iqr;

        return values.stream()
                .filter(v -> v >= lowerBound && v <= upperBound)
                .collect(Collectors.toList());
    }

    /**
     * Масштабировать значения в диапазон [0, 1] (Min-Max normalization)
     */
    public List<Double> minMaxNormalize(List<Double> values) {
        if (values == null || values.isEmpty()) {
            return values;
        }

        double min = values.stream().mapToDouble(Double::doubleValue).min().orElse(0.0);
        double max = values.stream().mapToDouble(Double::doubleValue).max().orElse(1.0);

        if (max == min) {
            return values.stream().map(v -> 0.5).collect(Collectors.toList());
        }

        double range = max - min;

        return values.stream()
                .map(v -> (v - min) / range)
                .collect(Collectors.toList());
    }

    /**
     * Стандартизировать значения (Z-score normalization)
     */
    public List<Double> zScoreNormalize(List<Double> values) {
        if (values == null || values.isEmpty()) {
            return values;
        }

        double mean = values.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        double stdDev = Math.sqrt(
                values.stream()
                        .mapToDouble(v -> Math.pow(v - mean, 2))
                        .average()
                        .orElse(1.0)
        );

        if (stdDev == 0) {
            return values.stream().map(v -> 0.0).collect(Collectors.toList());
        }

        return values.stream()
                .map(v -> (v - mean) / stdDev)
                .collect(Collectors.toList());
    }

    /**
     * Сгладить данные скользящим средним
     */
    public List<Double> movingAverage(List<Double> values, int windowSize) {
        if (values == null || values.isEmpty() || windowSize <= 0) {
            return values;
        }

        List<Double> smoothed = new ArrayList<>();
        
        for (int i = 0; i < values.size(); i++) {
            int start = Math.max(0, i - windowSize / 2);
            int end = Math.min(values.size(), i + windowSize / 2 + 1);
            
            double sum = 0;
            int count = 0;
            
            for (int j = start; j < end; j++) {
                if (values.get(j) != null) {
                    sum += values.get(j);
                    count++;
                }
            }
            
            smoothed.add(count > 0 ? sum / count : 0.0);
        }

        return smoothed;
    }

    /**
     * Получить статистику по данным
     */
    public Map<String, Double> getStatistics(List<Double> values) {
        Map<String, Double> stats = new LinkedHashMap<>();

        if (values == null || values.isEmpty()) {
            return stats;
        }

        List<Double> nonNull = values.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        if (nonNull.isEmpty()) {
            return stats;
        }

        double min = Collections.min(nonNull);
        double max = Collections.max(nonNull);
        double mean = nonNull.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        
        double variance = nonNull.stream()
                .mapToDouble(v -> Math.pow(v - mean, 2))
                .average()
                .orElse(0.0);
        double stdDev = Math.sqrt(variance);

        stats.put("min", min);
        stats.put("max", max);
        stats.put("mean", mean);
        stats.put("stdDev", stdDev);
        stats.put("count", (double) nonNull.size());

        return stats;
    }
}
