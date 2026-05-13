package com.bank.method.service;

import com.bank.method.model.DataUpload;
import com.bank.method.model.RiskData;
import com.bank.method.model.RiskStatus;
import com.bank.method.repository.DataUploadRepository;
import com.bank.method.repository.RiskDataRepository;
import com.bank.method.util.DataProcessingException;
import com.bank.method.util.DataValidator;
import com.bank.method.util.DataNormalizer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Сервис для обработки и парсинга CSV файлов
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CsvProcessingService {

    private final DataUploadRepository uploadRepository;
    private final RiskDataRepository riskDataRepository;
    private final DataValidator dataValidator;
    private final DataNormalizer dataNormalizer;

    private static final List<DateTimeFormatter> DATE_FORMATTERS = List.of(
            DateTimeFormatter.ofPattern("yyyy-MM-dd"),
            DateTimeFormatter.ofPattern("dd.MM.yyyy"),
            DateTimeFormatter.ofPattern("MM/dd/yyyy"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
            DateTimeFormatter.ISO_LOCAL_DATE
    );

    /**
     * Обработать загруженный CSV файл
     * @param file загруженный файл
     * @return ID созданной загрузки
     */
    @Transactional
    public Long processCsvFile(MultipartFile file) {
        log.info("Начало обработки CSV файла: {}", file.getOriginalFilename());

        // Валидация файла
        validateFile(file);

        try {
            // Создание записи о загрузке
            DataUpload upload = new DataUpload();
            upload.setFileName(file.getOriginalFilename());
            upload.setUploadDate(LocalDateTime.now());
            upload.setRecordCount(0L);
            
            upload = uploadRepository.save(upload);
            log.info("Создана запись о загрузке с ID: {}", upload.getId());

            // Парсинг CSV
            List<RiskData> riskDataList = parseCsv(file, upload);
            
            // Сохранение данных
            riskDataRepository.saveAll(riskDataList);
            
            // Обновление количества записей
            upload.setRecordCount((long) riskDataList.size());
            uploadRepository.save(upload);

            log.info("Обработка файла завершена. Записей сохранено: {}", riskDataList.size());
            return upload.getId();

        } catch (Exception e) {
            log.error("Ошибка обработки CSV файла", e);
            throw new DataProcessingException("Ошибка обработки файла: " + e.getMessage(), e);
        }
    }

    /**
     * Валидация загруженного файла
     */
    private void validateFile(MultipartFile file) {
        // Проверка расширения
        DataValidator.ValidationResult extResult = dataValidator.validateFileExtension(
                file.getOriginalFilename()
        );
        if (!extResult.isSuccess()) {
            throw new DataProcessingException(extResult.getErrorMessage());
        }

        // Проверка размера
        DataValidator.ValidationResult sizeResult = dataValidator.validateFileSize(
                file.getSize(), 
                10 * 1024 * 1024 // 10 MB
        );
        if (!sizeResult.isSuccess()) {
            throw new DataProcessingException(sizeResult.getErrorMessage());
        }
    }

    /**
     * Распарсить CSV файл
     */
    private List<RiskData> parseCsv(MultipartFile file, DataUpload upload) {
        List<RiskData> riskDataList = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8));
             CSVParser csvParser = CSVParser.parse(reader,
                     CSVFormat.DEFAULT.withFirstRecordAsHeader().withTrim())) {

            // Проверка наличия необходимых колонок
            validateHeaders(csvParser.getHeaderNames());

            int lineNumber = 0;
            int errorCount = 0;

            for (CSVRecord record : csvParser) {
                lineNumber++;
                try {
                    RiskData riskData = parseRecord(record, upload);
                    riskDataList.add(riskData);
                } catch (Exception e) {
                    errorCount++;
                    log.warn("Ошибка в строке {}: {}", lineNumber, e.getMessage());
                    
                    // Пропускаем некорректные строки, но продолжаем обработку
                    if (errorCount > 100) {
                        throw new DataProcessingException(
                                "Слишком много ошибок в файле (более 100). Проверьте формат файла.");
                    }
                }
            }

            if (riskDataList.isEmpty()) {
                throw new DataProcessingException("Не удалось распарсить ни одной корректной записи");
            }

            log.info("Распарсено {} записей, ошибок: {}", riskDataList.size(), errorCount);

        } catch (DataProcessingException e) {
            throw e;
        } catch (Exception e) {
            log.error("Ошибка чтения CSV файла", e);
            throw new DataProcessingException("Ошибка чтения файла: " + e.getMessage(), e);
        }

        return riskDataList;
    }

    /**
     * Проверка заголовков CSV
     */
    private void validateHeaders(List<String> headers) {
        List<String> requiredHeaders = List.of("date", "category", "value", "status");
        
        List<String> missingHeaders = requiredHeaders.stream()
                .filter(h -> !headers.contains(h))
                .toList();

        if (!missingHeaders.isEmpty()) {
            throw new DataProcessingException(
                    "Отсутствуют обязательные колонки: " + String.join(", ", missingHeaders));
        }
    }

    /**
     * Распарсить одну запись CSV
     */
    private RiskData parseRecord(CSVRecord record, DataUpload upload) {
        RiskData riskData = new RiskData();

        // Парсинг и валидация даты
        String dateStr = record.get("date").trim();
        DataValidator.ValidationResult dateResult = dataValidator.validateDate(dateStr);
        if (!dateResult.isSuccess()) {
            throw new IllegalArgumentException(dateResult.getErrorMessage());
        }
        riskData.setDate(dateResult.getValue());

        // Валидация и нормализация категории риска
        String category = record.get("category").trim();
        DataValidator.ValidationResult categoryResult = dataValidator.validateCategory(category);
        if (!categoryResult.isSuccess()) {
            throw new IllegalArgumentException(categoryResult.getErrorMessage());
        }
        riskData.setRiskCategory(dataNormalizer.normalizeCategory(category));

        // Валидация и очистка значения
        String valueStr = record.get("value").trim();
        DataValidator.ValidationResult valueResult = dataValidator.validateValue(valueStr);
        if (!valueResult.isSuccess()) {
            throw new IllegalArgumentException(valueResult.getErrorMessage());
        }
        Double value = valueResult.getValue();
        riskData.setValue(value);

        // Валидация и нормализация статуса
        String status = record.get("status").trim();
        DataValidator.ValidationResult statusResult = dataValidator.validateStatus(status);
        if (!statusResult.isSuccess()) {
            log.warn("Предупреждение о статусе: {}", statusResult.getErrorMessage());
        }
        
        // Нормализуем статус или определяем автоматически
        String normalizedStatus = dataNormalizer.normalizeStatus(
                statusResult.getValue(), 
                value
        );
        riskData.setStatus(normalizedStatus);

        riskData.setUpload(upload);

        return riskData;
    }

}
