package com.bank.method.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Модель для хранения результатов анализа методом Монте-Карло
 * Содержит симуляции, метрики VaR/CVaR и статистические данные
 */
@Entity
@Table(name = "monte_carlo_analysis")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MonteCarloAnalysis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "upload_id", nullable = false)
    private DataUpload dataUpload; // Связь с загрузкой данных

    @Column(nullable = false)
    private Integer simulationCount; // Количество симуляций

    @Column(columnDefinition = "TEXT")
    private String simulationResults; // Результаты симуляций (JSON формат)

    @Column
    private Double var95; // Value at Risk (95% доверительный уровень)

    @Column
    private Double var99; // Value at Risk (99% доверительный уровень)

    @Column
    private Double cvar95; // Conditional VaR (95%)

    @Column
    private Double cvar99; // Conditional VaR (99%)

    @Column(columnDefinition = "TEXT")
    private String confidenceIntervals; // Доверительные интервалы (JSON формат)

    @Column
    private Double meanRisk; // Среднее значение риска

    @Column
    private Double stdDeviation; // Стандартное отклонение

    @Column(nullable = false)
    private LocalDateTime analysisDate; // Дата проведения анализа

    @Column(columnDefinition = "TEXT")
    private String riskAssessment; // Оценка рисков (JSON формат)
}
