package com.bank.method.service;

import com.bank.method.dto.MarkovAnalysisDTO;
import com.bank.method.model.RiskData;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.math3.linear.Array2DRowRealMatrix;
import org.apache.commons.math3.linear.RealMatrix;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Сервис для анализа данных цепями Маркова
 * Реализует классический метод прогнозирования рисков
 */
@Service
@Slf4j
public class MarkovChainService {

    /**
     * Выполнить анализ цепями Маркова
     * @param riskDataList список данных о рисках
     * @param stepsForecast количество шагов прогноза
     * @return результаты анализа
     */
    public MarkovAnalysisDTO analyze(List<RiskData> riskDataList, int stepsForecast) {
        log.info("Начало анализа цепями Маркова. Количество записей: {}, шаги прогноза: {}", 
                riskDataList.size(), stepsForecast);

        // Шаг 1: Определение состояний системы
        List<String> states = extractStates(riskDataList);
        log.info("Определены состояния: {}", states);

        // Шаг 2: Построение матрицы переходных вероятностей
        RealMatrix transitionMatrix = buildTransitionMatrix(riskDataList, states);
        log.info("Построена матрица переходных вероятностей размером: {}x{}", 
                transitionMatrix.getRowDimension(), transitionMatrix.getColumnDimension());

        // Шаг 3: Вычисление стационарного распределения
        Map<String, Double> stationaryDistribution = calculateStationaryDistribution(transitionMatrix, states);
        log.info("Вычислено стационарное распределение");

        // Шаг 4: Прогнозирование вероятностей состояний на N шагов вперед
        Map<String, List<Double>> stateProbabilities = forecastStateProbabilities(
                transitionMatrix, states, stepsForecast);
        log.info("Выполнен прогноз на {} шагов", stepsForecast);

        // Шаг 5: Оценка рисков
        Map<String, Object> riskAssessment = assessRisks(stationaryDistribution, states);
        log.info("Завершена оценка рисков");

        // Создание DTO с результатами
        MarkovAnalysisDTO result = new MarkovAnalysisDTO();
        result.setTransitionMatrix(matrixToList(transitionMatrix));
        result.setStationaryDistribution(stationaryDistribution);
        result.setStateProbabilities(stateProbabilities);
        result.setStepsForecast(stepsForecast);
        result.setRiskAssessment(riskAssessment);

        log.info("Анализ цепями Маркова завершен успешно");
        return result;
    }

    /**
     * Извлечь уникальные состояния из данных
     */
    private List<String> extractStates(List<RiskData> riskDataList) {
        return riskDataList.stream()
                .map(RiskData::getStatus)
                .distinct()
                .sorted()
                .collect(Collectors.toList());
    }

    /**
     * Построить матрицу переходных вероятностей
     * Подсчитывает частоты переходов между состояниями
     */
    private RealMatrix buildTransitionMatrix(List<RiskData> riskDataList, List<String> states) {
        int n = states.size();
        double[][] matrix = new double[n][n];
        
        // Сортируем данные по дате
        List<RiskData> sortedData = riskDataList.stream()
                .sorted(Comparator.comparing(RiskData::getDate))
                .collect(Collectors.toList());

        // Подсчет переходов между состояниями
        for (int i = 0; i < sortedData.size() - 1; i++) {
            String currentState = sortedData.get(i).getStatus();
            String nextState = sortedData.get(i + 1).getStatus();
            
            int fromIndex = states.indexOf(currentState);
            int toIndex = states.indexOf(nextState);
            
            if (fromIndex != -1 && toIndex != -1) {
                matrix[fromIndex][toIndex]++;
            }
        }

        // Нормализация строк (преобразование в вероятности)
        RealMatrix transitionMatrix = new Array2DRowRealMatrix(matrix);
        for (int i = 0; i < n; i++) {
            double rowSum = 0;
            for (int j = 0; j < n; j++) {
                rowSum += matrix[i][j];
            }
            
            if (rowSum > 0) {
                for (int j = 0; j < n; j++) {
                    matrix[i][j] /= rowSum;
                }
            }
        }

        return new Array2DRowRealMatrix(matrix);
    }

    /**
     * Вычислить стационарное распределение методом степенной итерации
     */
    private Map<String, Double> calculateStationaryDistribution(RealMatrix transitionMatrix, List<String> states) {
        int n = states.size();
        
        // Начальное распределение (равномерное)
        double[] distribution = new double[n];
        Arrays.fill(distribution, 1.0 / n);

        // Итеративное вычисление (метод степенной итерации)
        RealMatrix matrix = transitionMatrix;
        for (int iter = 0; iter < 1000; iter++) {
            double[] newDistribution = new double[n];
            
            for (int j = 0; j < n; j++) {
                for (int i = 0; i < n; i++) {
                    newDistribution[j] += distribution[i] * matrix.getEntry(i, j);
                }
            }
            
            // Проверка сходимости
            double diff = 0;
            for (int i = 0; i < n; i++) {
                diff += Math.abs(newDistribution[i] - distribution[i]);
            }
            
            distribution = newDistribution;
            
            if (diff < 1e-10) {
                log.debug("Стационарное распределение сошлось за {} итераций", iter + 1);
                break;
            }
        }

        // Преобразование в Map
        Map<String, Double> result = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            result.put(states.get(i), distribution[i]);
        }

        return result;
    }

    /**
     * Прогнозирование вероятностей состояний на N шагов вперед
     */
    private Map<String, List<Double>> forecastStateProbabilities(
            RealMatrix transitionMatrix, List<String> states, int steps) {
        
        int n = states.size();
        Map<String, List<Double>> probabilities = new LinkedHashMap<>();
        
        // Инициализация списков для каждого состояния
        for (String state : states) {
            probabilities.put(state, new ArrayList<>());
        }

        // Начальное распределение (используем последнее известное состояние)
        double[] currentDistribution = new double[n];
        Arrays.fill(currentDistribution, 1.0 / n);

        // Прогноз на каждый шаг
        for (int step = 0; step <= steps; step++) {
            for (int i = 0; i < n; i++) {
                probabilities.get(states.get(i)).add(currentDistribution[i]);
            }

            // Переход к следующему шагу
            if (step < steps) {
                double[] nextDistribution = new double[n];
                for (int j = 0; j < n; j++) {
                    for (int i = 0; i < n; i++) {
                        nextDistribution[j] += currentDistribution[i] * transitionMatrix.getEntry(i, j);
                    }
                }
                currentDistribution = nextDistribution;
            }
        }

        return probabilities;
    }

    /**
     * Оценка рисков на основе стационарного распределения
     */
    private Map<String, Object> assessRisks(Map<String, Double> stationaryDistribution, List<String> states) {
        Map<String, Object> assessment = new HashMap<>();
        
        // Нахождение состояния с наибольшей вероятностью
        String mostLikelyState = Collections.max(stationaryDistribution.entrySet(), 
                Map.Entry.comparingByValue()).getKey();
        
        // Расчет уровня риска (взвешенная сумма)
        double riskLevel = 0;
        for (Map.Entry<String, Double> entry : stationaryDistribution.entrySet()) {
            String state = entry.getKey();
            double probability = entry.getValue();
            
            // Назначаем веса рискам
            double weight = getRiskWeight(state);
            riskLevel += probability * weight;
        }

        assessment.put("mostLikelyState", mostLikelyState);
        assessment.put("riskLevel", Math.round(riskLevel * 100.0) / 100.0);
        assessment.put("riskCategory", categorizeRisk(riskLevel));
        assessment.put("statesCount", states.size());
        
        return assessment;
    }

    /**
     * Получить вес риска для состояния
     */
    private double getRiskWeight(String state) {
        String lowerState = state.toLowerCase();
        if (lowerState.contains("низк") || lowerState.contains("low")) {
            return 0.25;
        } else if (lowerState.contains("средн") || lowerState.contains("medium")) {
            return 0.50;
        } else if (lowerState.contains("высок") || lowerState.contains("high")) {
            return 0.75;
        } else if (lowerState.contains("критич") || lowerState.contains("critical")) {
            return 1.0;
        }
        return 0.5; // По умолчанию
    }

    /**
     * Категоризировать уровень риска
     */
    private String categorizeRisk(double riskLevel) {
        if (riskLevel < 0.3) {
            return "Низкий";
        } else if (riskLevel < 0.5) {
            return "Средний";
        } else if (riskLevel < 0.7) {
            return "Высокий";
        } else {
            return "Критический";
        }
    }

    /**
     * Преобразовать матрицу в список списков для JSON сериализации
     */
    private List<List<Double>> matrixToList(RealMatrix matrix) {
        List<List<Double>> result = new ArrayList<>();
        for (int i = 0; i < matrix.getRowDimension(); i++) {
            List<Double> row = new ArrayList<>();
            for (int j = 0; j < matrix.getColumnDimension(); j++) {
                row.add(Math.round(matrix.getEntry(i, j) * 10000.0) / 10000.0);
            }
            result.add(row);
        }
        return result;
    }
}
