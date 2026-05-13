package com.bank.method.repository;

import com.bank.method.model.MarkovAnalysis;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository для работы с результатами анализа цепями Маркова
 */
@Repository
public interface MarkovAnalysisRepository extends JpaRepository<MarkovAnalysis, Long> {

    /**
     * Найти анализ по ID загрузки
     */
    Optional<MarkovAnalysis> findByDataUploadId(Long uploadId);

    /**
     * Проверить, существует ли анализ для данной загрузки
     */
    boolean existsByDataUploadId(Long uploadId);

    /**
     * Удалить анализ по ID загрузки
     */
    void deleteByDataUploadId(Long uploadId);
}
