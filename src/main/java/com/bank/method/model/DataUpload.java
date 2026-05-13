package com.bank.method.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Модель для отслеживания загрузок файлов
 * Содержит метаданные о загруженном CSV файле и связанных данных
 */
@Entity
@Table(name = "data_uploads")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DataUpload {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String fileName; // Имя оригинального файла

    @Column(nullable = false)
    private LocalDateTime uploadDate; // Дата и время загрузки

    @Column(nullable = false)
    private Long recordCount; // Количество записей в файле

    @OneToMany(mappedBy = "upload", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<RiskData> riskDataList = new ArrayList<>(); // Связанные данные рисков

    @OneToOne(mappedBy = "dataUpload", cascade = CascadeType.ALL)
    private MarkovAnalysis markovAnalysis; // Результат анализа цепями Маркова

    @OneToOne(mappedBy = "dataUpload", cascade = CascadeType.ALL)
    private MonteCarloAnalysis monteCarloAnalysis; // Результат анализа Монте-Карло
}
