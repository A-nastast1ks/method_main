package com.bank.method.repository;

import com.bank.method.model.MonteCarloAnalysis;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository для работы с результатами анализа методом Монте-Карло
 */
@Repository
public interface MonteCarloAnalysisRepository extends JpaRepository<MonteCarloAnalysis, Long> {

    /**
     * Найти анализ по ID загрузки
     */
    Optional<MonteCarloAnalysis> findByDataUploadId(Long uploadId);

    /**
     * Проверить, существует ли анализ для данной загрузки
     */
    boolean existsByDataUploadId(Long uploadId);

    /**
     * Удалить анализ по ID загрузки
     */
    void deleteByDataUploadId(Long uploadId);
}
