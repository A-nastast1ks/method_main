package com.bank.method.service;

import com.bank.method.dto.AnalysisResultDTO;
import com.bank.method.dto.MarkovAnalysisDTO;
import com.bank.method.dto.MonteCarloAnalysisDTO;
import com.bank.method.model.*;
import com.bank.method.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Главный сервис для управления процессом анализа рисков
 * Координирует работу всех компонентов системы
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RiskAnalysisService {

    private final DataUploadRepository uploadRepository;
    private final RiskDataRepository riskDataRepository;
    private final MarkovAnalysisRepository markovRepository;
    private final MonteCarloAnalysisRepository monteCarloRepository;
    private final AnalysisComparisonRepository comparisonRepository;
    
    private final MarkovChainService markovService;
    private final MonteCarloService monteCarloService;
    private final ComparisonService comparisonService;
    private final DataPreprocessingService preprocessingService;

    /**
     * Выполнить полный цикл анализа для загруженных данных
     * @param uploadId ID загрузки данных
     * @param forecastSteps количество шагов прогноза для Маркова
     * @param simulationCount количество симуляций для Монте-Карло
     * @return результаты полного анализа
     */
    @Transactional
    public AnalysisResultDTO performAnalysis(Long uploadId, int forecastSteps, int simulationCount) {
        log.info("Начало полного анализа для uploadId={}, steps={}, simulations={}", 
                uploadId, forecastSteps, simulationCount);

        // Получаем данные загрузки
        DataUpload upload = uploadRepository.findById(uploadId)
                .orElseThrow(() -> new RuntimeException("Загрузка не найдена: " + uploadId));

        List<RiskData> riskDataList = upload.getRiskDataList();
        
        if (riskDataList == null || riskDataList.isEmpty()) {
            throw new RuntimeException("Нет данных для анализа");
        }

        log.info("Загружено {} записей для анализа", riskDataList.size());

        // Предобработка данных
        log.info("Выполнение предобработки данных...");
        List<RiskData> preprocessedData = preprocessingService.preprocessData(riskDataList);
        log.info("Предобработка завершена. Записей после обработки: {}", preprocessedData.size());

        // Шаг 1: Анализ цепями Маркова
        log.info("Шаг 1: Запуск анализа цепями Маркова...");
        MarkovAnalysisDTO markovResults = markovService.analyze(preprocessedData, forecastSteps);
        
        // Сохраняем результаты Маркова
        MarkovAnalysis markovAnalysis = saveMarkovAnalysis(upload, markovResults, forecastSteps);
        log.info("Результаты Маркова сохранены");

        // Шаг 2: Анализ методом Монте-Карло
        log.info("Шаг 2: Запуск анализа методом Монте-Карло...");
        MonteCarloAnalysisDTO monteCarloResults = monteCarloService.analyze(preprocessedData, simulationCount);
        
        // Сохраняем результаты Монте-Карло
        MonteCarloAnalysis monteCarloAnalysis = saveMonteCarloAnalysis(upload, monteCarloResults, simulationCount);
        log.info("Результаты Монте-Карло сохранены");

        // Шаг 3: Сравнительный анализ
        log.info("Шаг 3: Выполнение сравнительного анализа...");
        var comparisonResults = comparisonService.compareMethods(
                riskDataList, markovResults, monteCarloResults);
        
        // Сохраняем результаты сравнения
        var comparison = saveComparison(upload, comparisonResults);
        log.info("Результаты сравнения сохранены");

        // Шаг 4: Формирование итогового результата
        AnalysisResultDTO result = buildAnalysisResult(upload, markovResults, monteCarloResults, comparisonResults);
        
        log.info("Полный анализ завершен успешно");
        return result;
    }

    /**
     * Сохранить результаты анализа Маркова
     */
    private MarkovAnalysis saveMarkovAnalysis(DataUpload upload, MarkovAnalysisDTO dto, int steps) {
        MarkovAnalysis analysis = new MarkovAnalysis();
        analysis.setDataUpload(upload);
        analysis.setTransitionMatrix(convertToJson(dto.getTransitionMatrix()));
        analysis.setStationaryDistribution(convertToJson(dto.getStationaryDistribution()));
        analysis.setStateProbabilities(convertToJson(dto.getStateProbabilities()));
        analysis.setStepsForecast(steps);
        analysis.setAnalysisDate(LocalDateTime.now());
        analysis.setRiskAssessment(convertToJson(dto.getRiskAssessment()));

        return markovRepository.save(analysis);
    }

    /**
     * Сохранить результаты анализа Монте-Карло
     */
    private MonteCarloAnalysis saveMonteCarloAnalysis(DataUpload upload, MonteCarloAnalysisDTO dto, int simCount) {
        MonteCarloAnalysis analysis = new MonteCarloAnalysis();
        analysis.setDataUpload(upload);
        analysis.setSimulationCount(simCount);
        analysis.setSimulationResults(convertToJson(dto.getSimulationResults()));
        analysis.setVar95(dto.getVar95());
        analysis.setVar99(dto.getVar99());
        analysis.setCvar95(dto.getCvar95());
        analysis.setCvar99(dto.getCvar99());
        analysis.setConfidenceIntervals(convertToJson(dto.getConfidenceIntervals()));
        analysis.setMeanRisk(dto.getMeanRisk());
        analysis.setStdDeviation(dto.getStdDeviation());
        analysis.setAnalysisDate(LocalDateTime.now());
        analysis.setRiskAssessment(convertToJson(dto.getRiskAssessment()));

        return monteCarloRepository.save(analysis);
    }

    /**
     * Сохранить результаты сравнения
     */
    private AnalysisComparison saveComparison(DataUpload upload, com.bank.method.dto.AnalysisComparisonDTO dto) {
        AnalysisComparison comparison = new AnalysisComparison();
        comparison.setDataUpload(upload);
        comparison.setMarkovAccuracy(dto.getMarkovAccuracy());
        comparison.setMonteCarloAccuracy(dto.getMonteCarloAccuracy());
        comparison.setMarkovRMSE(dto.getMarkovRMSE());
        comparison.setMonteCarloRMSE(dto.getMonteCarloRMSE());
        comparison.setMarkovMAE(dto.getMarkovMAE());
        comparison.setMonteCarloMAE(dto.getMonteCarloMAE());
        comparison.setAccuracyImprovement(dto.getAccuracyImprovement());
        comparison.setRecommendations(convertToJson(dto.getRecommendations()));
        comparison.setComparisonDate(LocalDateTime.now());
        comparison.setSummary(dto.getSummary());

        return comparisonRepository.save(comparison);
    }

    /**
     * Построить итоговый DTO с результатами анализа
     */
    private AnalysisResultDTO buildAnalysisResult(
            DataUpload upload,
            MarkovAnalysisDTO markovResults,
            MonteCarloAnalysisDTO monteCarloResults,
            com.bank.method.dto.AnalysisComparisonDTO comparisonResults) {
        
        AnalysisResultDTO result = new AnalysisResultDTO();
        result.setUploadId(upload.getId());
        result.setFileName(upload.getFileName());
        result.setUploadDateObject(upload.getUploadDate()); // Convert LocalDateTime to String
        result.setRecordCount(upload.getRecordCount());
        result.setMarkovResults(markovResults);
        result.setMonteCarloResults(monteCarloResults);
        result.setComparison(comparisonResults);
        
        // Добавляем пример данных (первые 10 записей)
        List<RiskData> sampleData = upload.getRiskDataList().stream()
                .limit(10)
                .collect(Collectors.toList());
        
        result.setSampleData(convertToDTO(sampleData));

        return result;
    }

    /**
     * Преобразовать Entity в DTO
     */
    private List<com.bank.method.dto.RiskDataDTO> convertToDTO(List<RiskData> entities) {
        return entities.stream()
                .map(entity -> {
                    com.bank.method.dto.RiskDataDTO dto = new com.bank.method.dto.RiskDataDTO();
                    dto.setDateObject(entity.getDate());
                    dto.setRiskCategory(entity.getRiskCategory());
                    dto.setValue(entity.getValue());
                    dto.setStatus(entity.getStatus());
                    return dto;
                })
                .collect(Collectors.toList());
    }

    /**
     * Преобразовать объект в JSON строку
     */
    private String convertToJson(Object object) {
        try {
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            return mapper.writeValueAsString(object);
        } catch (Exception e) {
            log.error("Ошибка сериализации в JSON", e);
            return "{}";
        }
    }

    /**
     * Получить результаты анализа по ID загрузки
     */
    @Transactional(readOnly = true)
    public AnalysisResultDTO getAnalysisResults(Long uploadId) {
        DataUpload upload = uploadRepository.findById(uploadId)
                .orElseThrow(() -> new RuntimeException("Загрузка не найдена: " + uploadId));

        MarkovAnalysis markovAnalysis = markovRepository.findByDataUploadId(uploadId)
                .orElseThrow(() -> new RuntimeException("Анализ Маркова не найден"));

        MonteCarloAnalysis monteCarloAnalysis = monteCarloRepository.findByDataUploadId(uploadId)
                .orElseThrow(() -> new RuntimeException("Анализ Монте-Карло не найден"));

        AnalysisComparison comparison = comparisonRepository.findByDataUploadId(uploadId)
                .orElseThrow(() -> new RuntimeException("Сравнение не найдено"));

        // Десериализация JSON в DTO
        MarkovAnalysisDTO markovDTO = new MarkovAnalysisDTO();
        markovDTO.setTransitionMatrix(convertFromJson(markovAnalysis.getTransitionMatrix(), List.class));
        markovDTO.setStationaryDistribution(convertFromJson(markovAnalysis.getStationaryDistribution(), Map.class));
        markovDTO.setStateProbabilities(convertFromJson(markovAnalysis.getStateProbabilities(), Map.class));
        markovDTO.setStepsForecast(markovAnalysis.getStepsForecast());
        markovDTO.setRiskAssessment(convertFromJson(markovAnalysis.getRiskAssessment(), Map.class));

        MonteCarloAnalysisDTO monteCarloDTO = new MonteCarloAnalysisDTO();
        monteCarloDTO.setSimulationCount(monteCarloAnalysis.getSimulationCount());
        monteCarloDTO.setSimulationResults(convertFromJson(monteCarloAnalysis.getSimulationResults(), List.class));
        monteCarloDTO.setVar95(monteCarloAnalysis.getVar95());
        monteCarloDTO.setVar99(monteCarloAnalysis.getVar99());
        monteCarloDTO.setCvar95(monteCarloAnalysis.getCvar95());
        monteCarloDTO.setCvar99(monteCarloAnalysis.getCvar99());
        monteCarloDTO.setConfidenceIntervals(convertFromJson(monteCarloAnalysis.getConfidenceIntervals(), Map.class));
        monteCarloDTO.setMeanRisk(monteCarloAnalysis.getMeanRisk());
        monteCarloDTO.setStdDeviation(monteCarloAnalysis.getStdDeviation());
        monteCarloDTO.setRiskAssessment(convertFromJson(monteCarloAnalysis.getRiskAssessment(), Map.class));

        com.bank.method.dto.AnalysisComparisonDTO comparisonDTO = new com.bank.method.dto.AnalysisComparisonDTO();
        comparisonDTO.setMarkovAccuracy(comparison.getMarkovAccuracy());
        comparisonDTO.setMonteCarloAccuracy(comparison.getMonteCarloAccuracy());
        comparisonDTO.setMarkovRMSE(comparison.getMarkovRMSE());
        comparisonDTO.setMonteCarloRMSE(comparison.getMonteCarloRMSE());
        comparisonDTO.setMarkovMAE(comparison.getMarkovMAE());
        comparisonDTO.setMonteCarloMAE(comparison.getMonteCarloMAE());
        comparisonDTO.setAccuracyImprovement(comparison.getAccuracyImprovement());
        comparisonDTO.setRecommendations(convertFromJson(comparison.getRecommendations(), Map.class));
        comparisonDTO.setSummary(comparison.getSummary());

        // Построение результата
        AnalysisResultDTO result = new AnalysisResultDTO();
        result.setUploadId(upload.getId());
        result.setFileName(upload.getFileName());
        result.setUploadDateObject(upload.getUploadDate()); // Convert LocalDateTime to String
        result.setRecordCount(upload.getRecordCount());
        result.setMarkovResults(markovDTO);
        result.setMonteCarloResults(monteCarloDTO);
        result.setComparison(comparisonDTO);
        
        // Добавляем пример данных (первые 10 записей)
        List<RiskData> sampleData = upload.getRiskDataList().stream()
                .limit(10)
                .collect(Collectors.toList());
        
        result.setSampleData(convertToDTO(sampleData));

        return result;
    }

    /**
     * Преобразовать JSON строку обратно в объект
     */
    private <T> T convertFromJson(String json, Class<T> clazz) {
        try {
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            return mapper.readValue(json, clazz);
        } catch (Exception e) {
            log.error("Ошибка десериализации из JSON", e);
            return null;
        }
    }

    /**
     * Получить список всех загрузок
     */
    @Transactional(readOnly = true)
    public List<DataUpload> getAllUploads() {
        return uploadRepository.findAllByOrderByUploadDateDesc();
    }

    /**
     * Удалить загрузку и все связанные данные
     */
    @Transactional
    public void deleteUpload(Long uploadId) {
        log.info("Удаление загрузки и связанных данных: {}", uploadId);
        uploadRepository.deleteById(uploadId);
        log.info("Загрузка удалена успешно");
    }

    /**
     * Получить отчет о качестве данных
     */
    @Transactional(readOnly = true)
    public Map<String, Object> getDataQualityReport(Long uploadId) {
        DataUpload upload = uploadRepository.findById(uploadId)
                .orElseThrow(() -> new RuntimeException("Загрузка не найдена: " + uploadId));

        List<RiskData> riskDataList = upload.getRiskDataList();
        
        if (riskDataList == null || riskDataList.isEmpty()) {
            throw new RuntimeException("Нет данных для анализа");
        }

        return preprocessingService.generateDataQualityReport(riskDataList);
    }
}
