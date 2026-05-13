package com.bank.method.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * DTO для представления одной записи данных о рисках
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RiskDataDTO {
    
    private String date; // Дата (as String for JSON serialization)
    
    private String riskCategory; // Категория риска
    
    private Double value; // Значение показателя
    
    private String status; // Состояние системы
    
    // Custom setter to convert LocalDate to String
    public void setDateObject(LocalDate date) {
        if (date != null) {
            this.date = date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"));
        }
    }
}
