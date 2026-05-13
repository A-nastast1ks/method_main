package com.bank.method.controller;

import com.bank.method.dto.AnalysisResultDTO;
import com.bank.method.model.DataUpload;
import com.bank.method.service.CsvProcessingService;
import com.bank.method.service.RiskAnalysisService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * REST контроллер для управления загрузкой файлов и запуском анализа
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Slf4j
public class AnalysisController {

    private final CsvProcessingService csvProcessingService;
    private final RiskAnalysisService riskAnalysisService;

    /**
     * Загрузить CSV файл для анализа
     * @param file загружаемый файл
     * @return ID созданной загрузки
     */
    @PostMapping("/upload")
    public ResponseEntity<Map<String, Object>> uploadFile(@RequestParam("file") MultipartFile file) {
        log.info("Получен запрос на загрузку файла: {}", file.getOriginalFilename());

        try {
            Long uploadId = csvProcessingService.processCsvFile(file);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("uploadId", uploadId);
            response.put("message", "Файл успешно загружен");
            response.put("fileName", file.getOriginalFilename());

            log.info("Файл успешно загружен с ID: {}", uploadId);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Ошибка загрузки файла", e);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Ошибка загрузки: " + e.getMessage());

            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * Запустить анализ для загруженных данных
     * @param uploadId ID загрузки
     * @param forecastSteps количество шагов прогноза (опционально, по умолчанию 10)
     * @param simulationCount количество симуляций (опционально, по умолчанию 10000)
     * @return результаты анализа
     */
    @PostMapping("/analyze/{uploadId}")
    public ResponseEntity<Map<String, Object>> analyze(
            @PathVariable Long uploadId,
            @RequestParam(required = false, defaultValue = "10") Integer forecastSteps,
            @RequestParam(required = false, defaultValue = "10000") Integer simulationCount) {
        
        log.info("Запрос на анализ для uploadId={}, steps={}, simulations={}", 
                uploadId, forecastSteps, simulationCount);

        try {
            AnalysisResultDTO results = riskAnalysisService.performAnalysis(
                    uploadId, forecastSteps, simulationCount);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Анализ успешно выполнен");
            response.put("data", results);

            log.info("Анализ успешно выполнен для uploadId: {}", uploadId);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Ошибка выполнения анализа", e);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Ошибка анализа: " + e.getMessage());

            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * Получить результаты анализа по ID загрузки
     * @param uploadId ID загрузки
     * @return результаты анализа
     */
    @GetMapping("/results/{uploadId}")
    public ResponseEntity<Map<String, Object>> getResults(@PathVariable Long uploadId) {
        log.info("Запрос на получение результатов для uploadId: {}", uploadId);

        try {
            AnalysisResultDTO results = riskAnalysisService.getAnalysisResults(uploadId);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", results);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Ошибка получения результатов", e);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Ошибка: " + e.getMessage());

            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * Получить список всех загрузок
     * @return список загрузок
     */
    @GetMapping("/uploads")
    public ResponseEntity<Map<String, Object>> getAllUploads() {
        log.info("Запрос на получение списка всех загрузок");

        try {
            List<DataUpload> uploads = riskAnalysisService.getAllUploads();
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("count", uploads.size());
            response.put("data", uploads);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Ошибка получения списка загрузок", e);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Ошибка: " + e.getMessage());

            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * Удалить загрузку и все связанные данные
     * @param uploadId ID загрузки
     * @return статус операции
     */
    @DeleteMapping("/uploads/{uploadId}")
    public ResponseEntity<Map<String, Object>> deleteUpload(@PathVariable Long uploadId) {
        log.info("Запрос на удаление загрузки: {}", uploadId);

        try {
            riskAnalysisService.deleteUpload(uploadId);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Загрузка успешно удалена");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Ошибка удаления загрузки", e);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Ошибка: " + e.getMessage());

            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * Получить отчет о качестве данных
     * @param uploadId ID загрузки
     * @return отчет о качестве данных
     */
    @GetMapping("/quality/{uploadId}")
    public ResponseEntity<Map<String, Object>> getDataQuality(@PathVariable Long uploadId) {
        log.info("Запрос на получение отчета о качестве данных для uploadId: {}", uploadId);

        try {
            Map<String, Object> report = riskAnalysisService.getDataQualityReport(uploadId);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", report);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Ошибка получения отчета о качестве", e);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Ошибка: " + e.getMessage());

            return ResponseEntity.badRequest().body(response);
        }
    }
}
