package com.bank.method.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * DTO для результатов анализа цепями Маркова
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MarkovAnalysisDTO {
    
    private List<List<Double>> transitionMatrix; // Матрица переходных вероятностей
    
    private Map<String, Double> stationaryDistribution; // Стационарное распределение
    
    private Map<String, List<Double>> stateProbabilities; // Вероятности состояний по шагам
    
    private Integer stepsForecast; // Количество шагов прогноза
    
    private Map<String, Object> riskAssessment; // Оценка рисков
}
