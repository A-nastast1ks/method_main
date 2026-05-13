package com.bank.method.service;

import com.bank.method.dto.MonteCarloAnalysisDTO;
import com.bank.method.model.RiskData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Сервис для анализа данных методом Монте-Карло
 * Реализует улучшенный метод прогнозирования рисков с симуляциями
 */
@Service
@Slf4j
public class MonteCarloService {

    private static final Random RANDOM = new Random();

    /**
     * Выполнить анализ методом Монте-Карло
     * @param riskDataList список данных о рисках
     * @param simulationCount количество симуляций
     * @return результаты анализа
     */
    public MonteCarloAnalysisDTO analyze(List<RiskData> riskDataList, int simulationCount) {
        log.info("Начало анализа методом Монте-Карло. Записей: {}, симуляций: {}", 
                riskDataList.size(), simulationCount);

        // Шаг 1: Расчет статистик исторических данных
        Map<String, Object> statistics = calculateStatistics(riskDataList);
        log.info("Рассчитаны статистики: среднее={}, отклонение={}", 
                statistics.get("mean"), statistics.get("stdDev"));

        // Шаг 2: Генерация симуляций
        List<Double> simulations = runSimulations(statistics, simulationCount);
        log.info("Выполнено {} симуляций", simulations.size());

        // Шаг 3: Расчет метрик риска (VaR, CVaR)
        double var95 = calculateVaR(simulations, 0.95);
        double var99 = calculateVaR(simulations, 0.99);
        double cvar95 = calculateCVaR(simulations, 0.95);
        double cvar99 = calculateCVaR(simulations, 0.99);
        
        log.info("Метрики риска - VaR95: {}, VaR99: {}, CVaR95: {}, CVaR99: {}", 
                var95, var99, cvar95, cvar99);

        // Шаг 4: Расчет доверительных интервалов
        Map<String, List<Double>> confidenceIntervals = calculateConfidenceIntervals(simulations);
        log.info("Рассчитаны доверительные интервалы");

        // Шаг 5: Оценка рисков
        Map<String, Object> riskAssessment = assessRisks(simulations, statistics);
        log.info("Завершена оценка рисков");

        // Создание DTO с результатами
        MonteCarloAnalysisDTO result = new MonteCarloAnalysisDTO();
        result.setSimulationCount(simulationCount);
        result.setSimulationResults(simulations.subList(0, Math.min(1000, simulations.size()))); // Ограничиваем для производительности
        result.setVar95(var95);
        result.setVar99(var99);
        result.setCvar95(cvar95);
        result.setCvar99(cvar99);
        result.setConfidenceIntervals(confidenceIntervals);
        result.setMeanRisk((Double) statistics.get("mean"));
        result.setStdDeviation((Double) statistics.get("stdDev"));
        result.setRiskAssessment(riskAssessment);

        log.info("Анализ методом Монте-Карло завершен успешно");
        return result;
    }

    /**
     * Рассчитать статистики исторических данных
     */
    private Map<String, Object> calculateStatistics(List<RiskData> riskDataList) {
        List<Double> values = riskDataList.stream()
                .map(RiskData::getValue)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        if (values.isEmpty()) {
            throw new IllegalArgumentException("Нет данных для анализа");
        }

        // Среднее значение
        double mean = values.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);

        // Стандартное отклонение
        double variance = values.stream()
                .mapToDouble(v -> Math.pow(v - mean, 2))
                .average()
                .orElse(0.0);
        double stdDev = Math.sqrt(variance);

        // Минимум и максимум
        double min = Collections.min(values);
        double max = Collections.max(values);

        // Процентили
        Collections.sort(values);
        double percentile25 = getPercentile(values, 25);
        double percentile75 = getPercentile(values, 75);

        Map<String, Object> stats = new HashMap<>();
        stats.put("mean", mean);
        stats.put("stdDev", stdDev);
        stats.put("min", min);
        stats.put("max", max);
        stats.put("percentile25", percentile25);
        stats.put("percentile75", percentile75);
        stats.put("count", values.size());

        return stats;
    }

    /**
     * Получить процентиль из отсортированного списка
     */
    private double getPercentile(List<Double> sortedValues, double percentile) {
        if (sortedValues.isEmpty()) {
            return 0;
        }
        
        int index = (int) Math.ceil(percentile / 100.0 * sortedValues.size()) - 1;
        index = Math.max(0, Math.min(index, sortedValues.size() - 1));
        return sortedValues.get(index);
    }

    /**
     * Запустить симуляции Монте-Карло
     * Использует метод случайных блужданий с нормальным распределением
     */
    private List<Double> runSimulations(Map<String, Object> statistics, int count) {
        double mean = (Double) statistics.get("mean");
        double stdDev = (Double) statistics.get("stdDev");
        
        List<Double> results = new ArrayList<>(count);
        
        for (int i = 0; i < count; i++) {
            // Генерация случайного значения по нормальному распределению
            double simulatedValue = mean + stdDev * generateNormalRandom();
            results.add(simulatedValue);
        }

        return results;
    }

    /**
     * Сгенерировать случайное число с нормальным распределением N(0,1)
     * Используем метод Бокса-Мюллера
     */
    private double generateNormalRandom() {
        double u1 = RANDOM.nextDouble();
        double u2 = RANDOM.nextDouble();
        
        // Избегаем log(0)
        while (u1 == 0) {
            u1 = RANDOM.nextDouble();
        }
        
        return Math.sqrt(-2.0 * Math.log(u1)) * Math.cos(2.0 * Math.PI * u2);
    }

    /**
     * Рассчитать Value at Risk (VaR)
     * VaR показывает максимальную потерю с заданной вероятностью
     */
    private double calculateVaR(List<Double> simulations, double confidenceLevel) {
        List<Double> sorted = new ArrayList<>(simulations);
        Collections.sort(sorted);
        
        // Индекс для заданного уровня доверия
        int index = (int) Math.floor((1 - confidenceLevel) * sorted.size());
        index = Math.max(0, Math.min(index, sorted.size() - 1));
        
        return Math.round(sorted.get(index) * 10000.0) / 10000.0;
    }

    /**
     * Рассчитать Conditional VaR (CVaR)
     * CVaR - среднее значение потерь beyond VaR
     */
    private double calculateCVaR(List<Double> simulations, double confidenceLevel) {
        List<Double> sorted = new ArrayList<>(simulations);
        Collections.sort(sorted);
        
        int varIndex = (int) Math.floor((1 - confidenceLevel) * sorted.size());
        varIndex = Math.max(0, Math.min(varIndex, sorted.size() - 1));
        
        // Среднее всех значений ниже VaR
        double sum = 0;
        int count = 0;
        for (int i = 0; i <= varIndex; i++) {
            sum += sorted.get(i);
            count++;
        }
        
        return count > 0 ? Math.round((sum / count) * 10000.0) / 10000.0 : 0;
    }

    /**
     * Рассчитать доверительные интервалы
     */
    private Map<String, List<Double>> calculateConfidenceIntervals(List<Double> simulations) {
        List<Double> sorted = new ArrayList<>(simulations);
        Collections.sort(sorted);
        
        Map<String, List<Double>> intervals = new HashMap<>();
        
        // 90% доверительный интервал
        intervals.put("ci90", Arrays.asList(
                getPercentile(sorted, 5),
                getPercentile(sorted, 95)
        ));
        
        // 95% доверительный интервал
        intervals.put("ci95", Arrays.asList(
                getPercentile(sorted, 2.5),
                getPercentile(sorted, 97.5)
        ));
        
        // 99% доверительный интервал
        intervals.put("ci99", Arrays.asList(
                getPercentile(sorted, 0.5),
                getPercentile(sorted, 99.5)
        ));
        
        return intervals;
    }

    /**
     * Оценка рисков на основе результатов симуляций
     */
    private Map<String, Object> assessRisks(List<Double> simulations, Map<String, Object> statistics) {
        Map<String, Object> assessment = new HashMap<>();
        
        double mean = (Double) statistics.get("mean");
        double stdDev = (Double) statistics.get("stdDev");
        
        // Коэффициент вариации (мера относительного риска)
        double coefficientOfVariation = mean != 0 ? Math.abs(stdDev / mean) : 0;
        
        // Вероятность превышения порога риска (например, среднего + 2*stdDev)
        double riskThreshold = mean + 2 * stdDev;
        long highRiskCount = simulations.stream()
                .filter(v -> v > riskThreshold)
                .count();
        double highRiskProbability = (double) highRiskCount / simulations.size();
        
        // Категоризация риска
        String riskCategory = categorizeRisk(coefficientOfVariation, highRiskProbability);
        
        assessment.put("coefficientOfVariation", Math.round(coefficientOfVariation * 10000.0) / 10000.0);
        assessment.put("highRiskProbability", Math.round(highRiskProbability * 10000.0) / 10000.0);
        assessment.put("riskCategory", riskCategory);
        assessment.put("simulationCount", simulations.size());
        assessment.put("meanValue", Math.round(mean * 10000.0) / 10000.0);
        assessment.put("volatility", Math.round(stdDev * 10000.0) / 10000.0);
        
        return assessment;
    }

    /**
     * Категоризировать уровень риска
     */
    private String categorizeRisk(double cv, double highRiskProb) {
        if (cv < 0.2 && highRiskProb < 0.05) {
            return "Низкий";
        } else if (cv < 0.4 && highRiskProb < 0.10) {
            return "Средний";
        } else if (cv < 0.6 && highRiskProb < 0.20) {
            return "Высокий";
        } else {
            return "Критический";
        }
    }
}
