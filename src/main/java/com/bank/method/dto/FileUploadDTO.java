package com.bank.method.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.web.multipart.MultipartFile;

/**
 * DTO для загрузки CSV файла
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FileUploadDTO {
    
    private MultipartFile file; // Загружаемый файл
    
    private Integer forecastSteps; // Количество шагов прогноза (по умолчанию 10)
    
    private Integer simulationCount; // Количество симуляций Монте-Карло (по умолчанию 10000)
}
