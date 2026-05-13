package com.bank.method.service;

import com.bank.method.model.RiskData;
import com.bank.method.util.DataNormalizer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Сервис для предобработки и улучшения качества данных
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DataPreprocessingService {

    private final DataNormalizer dataNormalizer;

    /**
     * Выполнить полную предобработку данных
     */
    public List<RiskData> preprocessData(List<RiskData> rawData) {
        log.info("Начало предобработки данных. Записей: {}", rawData.size());

        // Шаг 1: Удаление дубликатов
        List<RiskData> deduplicated = removeDuplicates(rawData);
        log.info("После удаления дубликатов: {} записей", deduplicated.size());

        // Шаг 2: Сортировка по дате
        List<RiskData> sorted = sortByDate(deduplicated);
        log.info("Данные отсортированы по дате");

        // Шаг 3: Обработка пропущенных значений
        List<RiskData> cleaned = handleMissingValues(sorted);
        log.info("Обработаны пропущенные значения");

        // Шаг 4: Удаление выбросов (опционально)
        // List<RiskData> noOutliers = removeOutliers(cleaned);
        
        log.info("Предобработка данных завершена");
        return cleaned;
    }

    /**
     * Удалить дубликаты (по дате и категории)
     */
    private List<RiskData> removeDuplicates(List<RiskData> data) {
        Set<String> seen = new HashSet<>();
        
        return data.stream()
                .filter(record -> {
                    String key = record.getDate() + "_" + record.getRiskCategory();
                    return seen.add(key);
                })
                .collect(Collectors.toList());
    }

    /**
     * Отсортировать данные по дате
     */
    private List<RiskData> sortByDate(List<RiskData> data) {
        return data.stream()
                .sorted(Comparator.comparing(RiskData::getDate))
                .collect(Collectors.toList());
    }

    /**
     * Обработать пропущенные значения
     */
    private List<RiskData> handleMissingValues(List<RiskData> data) {
        // Извлекаем все значения
        List<Double> values = data.stream()
                .map(RiskData::getValue)
                .collect(Collectors.toList());

        // Обрабатываем пропуски
        List<Double> filledValues = dataNormalizer.handleMissingValues(values);

        // Обновляем записи
        for (int i = 0; i < data.size(); i++) {
            if (data.get(i).getValue() == null) {
                data.get(i).setValue(filledValues.get(i));
                log.debug("Заполнено пропущенное значение на позиции {}: {}", 
                        i, filledValues.get(i));
            }
        }

        return data;
    }

    /**
     * Удалить выбросы методом IQR
     */
    private List<RiskData> removeOutliers(List<RiskData> data) {
        List<Double> values = data.stream()
                .map(RiskData::getValue)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        List<Double> cleanedValues = dataNormalizer.removeOutliers(values);
        
        log.info("Удалено выбросов: {}", values.size() - cleanedValues.size());

        // Создаем новый список без выбросов
        Set<Double> outlierSet = new HashSet<>(values);
        outlierSet.removeAll(cleanedValues);

        return data.stream()
                .filter(record -> !outlierSet.contains(record.getValue()))
                .collect(Collectors.toList());
    }

    /**
     * Получить отчет о качестве данных
     */
    public Map<String, Object> generateDataQualityReport(List<RiskData> data) {
        Map<String, Object> report = new LinkedHashMap<>();

        // Общая статистика
        report.put("totalRecords", data.size());

        // Пропущенные значения
        long missingValues = data.stream()
                .filter(r -> r.getValue() == null)
                .count();
        report.put("missingValues", missingValues);
        report.put("missingPercentage", Math.round((double) missingValues / data.size() * 10000) / 100.0);

        // Дубликаты
        Set<String> uniqueKeys = data.stream()
                .map(r -> r.getDate() + "_" + r.getRiskCategory())
                .collect(Collectors.toSet());
        long duplicates = data.size() - uniqueKeys.size();
        report.put("duplicates", duplicates);

        // Статистика значений
        List<Double> values = data.stream()
                .map(RiskData::getValue)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        if (!values.isEmpty()) {
            Map<String, Double> stats = dataNormalizer.getStatistics(values);
            report.put("statistics", stats);
        }

        // Распределение по категориям
        Map<String, Long> categoryDistribution = data.stream()
                .collect(Collectors.groupingBy(
                        RiskData::getRiskCategory,
                        Collectors.counting()
                ));
        report.put("categoryDistribution", categoryDistribution);

        // Распределение по статусам
        Map<String, Long> statusDistribution = data.stream()
                .collect(Collectors.groupingBy(
                        RiskData::getStatus,
                        Collectors.counting()
                ));
        report.put("statusDistribution", statusDistribution);

        return report;
    }

    /**
     * Сгладить данные скользящим средним
     */
    public List<RiskData> smoothData(List<RiskData> data, int windowSize) {
        List<Double> values = data.stream()
                .map(RiskData::getValue)
                .collect(Collectors.toList());

        List<Double> smoothed = dataNormalizer.movingAverage(values, windowSize);

        // Обновляем значения
        for (int i = 0; i < data.size(); i++) {
            data.get(i).setValue(smoothed.get(i));
        }

        return data;
    }
}
