package com.bank.method.repository;

import com.bank.method.model.RiskData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

/**
 * Repository для работы с данными о рисках
 * Предоставляет методы для сохранения, поиска и агрегации данных
 */
@Repository
public interface RiskDataRepository extends JpaRepository<RiskData, Long> {

    /**
     * Найти все записи по ID загрузки
     */
    List<RiskData> findByUploadId(Long uploadId);

    /**
     * Найти записи по категории риска
     */
    List<RiskData> findByRiskCategory(String riskCategory);

    /**
     * Найти записи по статусу риска
     */
    List<RiskData> findByStatus(String status);

    /**
     * Найти записи в диапазоне дат
     */
    List<RiskData> findByDateBetween(LocalDate startDate, LocalDate endDate);

    /**
     * Найти записи по категории и диапазону дат
     */
    List<RiskData> findByRiskCategoryAndDateBetween(String riskCategory, LocalDate startDate, LocalDate endDate);

    /**
     * Получить уникальные категории рисков
     */
    @Query("SELECT DISTINCT r.riskCategory FROM RiskData r")
    List<String> findDistinctRiskCategories();

    /**
     * Получить уникальные статусы рисков
     */
    @Query("SELECT DISTINCT r.status FROM RiskData r")
    List<String> findDistinctStatuses();

    /**
     * Подсчитать количество записей по статусу
     */
    @Query("SELECT COUNT(r) FROM RiskData r WHERE r.status = :status")
    Long countByStatus(@Param("status") String status);

    /**
     * Получить среднее значение показателя риска
     */
    @Query("SELECT AVG(r.value) FROM RiskData r")
    Double getAverageValue();

    /**
     * Получить среднее значение по категории риска
     */
    @Query("SELECT AVG(r.value) FROM RiskData r WHERE r.riskCategory = :category")
    Double getAverageValueByCategory(@Param("category") String category);

    /**
     * Найти записи с максимальным значением риска
     */
    List<RiskData> findTop10ByOrderByValueDesc();

    /**
     * Группировка по датам и подсчет количества записей
     */
    @Query("SELECT r.date, COUNT(r) FROM RiskData r GROUP BY r.date ORDER BY r.date")
    List<Object[]> countByDateGrouped();
}
