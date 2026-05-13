package com.bank.method.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Модель для хранения результатов анализа цепями Маркова
 * Содержит матрицу переходных вероятностей и прогнозы
 */
@Entity
@Table(name = "markov_analysis")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MarkovAnalysis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "upload_id", nullable = false)
    private DataUpload dataUpload; // Связь с загрузкой данных

    @Column(columnDefinition = "TEXT")
    private String transitionMatrix; // Матрица переходных вероятностей (JSON формат)

    @Column(columnDefinition = "TEXT")
    private String stationaryDistribution; // Стационарное распределение (JSON формат)

    @Column(columnDefinition = "TEXT")
    private String stateProbabilities; // Вероятности состояний через N шагов (JSON формат)

    @Column(nullable = false)
    private Integer stepsForecast; // Количество шагов прогноза

    @Column(nullable = false)
    private LocalDateTime analysisDate; // Дата проведения анализа

    @Column(columnDefinition = "TEXT")
    private String riskAssessment; // Оценка рисков (JSON формат)
}
