package com.bank.method.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * DTO для результатов анализа методом Монте-Карло
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MonteCarloAnalysisDTO {
    
    private Integer simulationCount; // Количество симуляций
    
    private List<Double> simulationResults; // Результаты симуляций
    
    private Double var95; // Value at Risk (95%)
    
    private Double var99; // Value at Risk (99%)
    
    private Double cvar95; // Conditional VaR (95%)
    
    private Double cvar99; // Conditional VaR (99%)
    
    private Map<String, List<Double>> confidenceIntervals; // Доверительные интервалы
    
    private Double meanRisk; // Среднее значение риска
    
    private Double stdDeviation; // Стандартное отклонение
    
    private Map<String, Object> riskAssessment; // Оценка рисков
}
