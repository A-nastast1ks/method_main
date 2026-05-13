package com.bank.method.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * DTO для сравнительной аналитики двух методов
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnalysisComparisonDTO {
    
    private Double markovAccuracy; // Точность Маркова
    
    private Double monteCarloAccuracy; // Точность Монте-Карло
    
    private Double markovRMSE; // RMSE Маркова
    
    private Double monteCarloRMSE; // RMSE Монте-Карло
    
    private Double markovMAE; // MAE Маркова
    
    private Double monteCarloMAE; // MAE Монте-Карло
    
    private Double accuracyImprovement; // Процент улучшения (%)
    
    private Map<String, Object> recommendations; // Рекомендации
    
    private String summary; // Аналитическая сводка
}
