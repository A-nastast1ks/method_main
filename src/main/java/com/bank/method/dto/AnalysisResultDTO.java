package com.bank.method.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * DTO для полного результата анализа
 * Содержит все данные для отображения на странице результатов
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnalysisResultDTO {
    
    private Long uploadId; // ID загрузки
    
    private String fileName; // Имя файла
    
    private String uploadDate; // Дата загрузки (as String for JSON serialization)
    
    private Long recordCount; // Количество записей
    
    private MarkovAnalysisDTO markovResults; // Результаты Маркова
    
    private MonteCarloAnalysisDTO monteCarloResults; // Результаты Монте-Карло
    
    private AnalysisComparisonDTO comparison; // Сравнительная аналитика
    
    private List<RiskDataDTO> sampleData; // Пример данных (первые 10 записей)
    
    // Custom setter to convert LocalDateTime to String
    public void setUploadDateObject(LocalDateTime date) {
        if (date != null) {
            this.uploadDate = date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"));
        }
    }
}
