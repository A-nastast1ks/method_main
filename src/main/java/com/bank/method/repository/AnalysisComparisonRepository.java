package com.bank.method.repository;

import com.bank.method.model.AnalysisComparison;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository для работы с сравнительной аналитикой
 */
@Repository
public interface AnalysisComparisonRepository extends JpaRepository<AnalysisComparison, Long> {

    /**
     * Найти сравнение по ID загрузки
     */
    Optional<AnalysisComparison> findByDataUploadId(Long uploadId);

    /**
     * Проверить, существует ли сравнение для данной загрузки
     */
    boolean existsByDataUploadId(Long uploadId);

    /**
     * Удалить сравнение по ID загрузки
     */
    void deleteByDataUploadId(Long uploadId);
}
