package com.bank.method.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Модель для хранения сравнительной аналитики двух методов
 * Демонстрирует превосходство метода Монте-Карло над цепями Маркова
 */
@Entity
@Table(name = "analysis_comparison")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnalysisComparison {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "upload_id", nullable = false)
    private DataUpload dataUpload; // Связь с загрузкой данных

    @Column
    private Double markovAccuracy; // Точность прогноза цепей Маркова (0-1)

    @Column
    private Double monteCarloAccuracy; // Точность прогноза Монте-Карло (0-1)

    @Column
    private Double markovRMSE; // Root Mean Square Error для Маркова

    @Column
    private Double monteCarloRMSE; // Root Mean Square Error для Монте-Карло

    @Column
    private Double markovMAE; // Mean Absolute Error для Маркова

    @Column
    private Double monteCarloMAE; // Mean Absolute Error для Монте-Карло

    @Column
    private Double accuracyImprovement; // Процент улучшения точности (%)

    @Column(columnDefinition = "TEXT")
    private String recommendations; // Рекомендации на основе анализа (JSON формат)

    @Column(nullable = false)
    private LocalDateTime comparisonDate; // Дата сравнения

    @Column(columnDefinition = "TEXT")
    private String summary; // Аналитическая сводка (текстовый формат)
}
