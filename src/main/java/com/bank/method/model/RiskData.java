package com.bank.method.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Модель для хранения исходных данных из CSV файла
 * Представляет собой одну запись статистики бизнес-рисков
 */
@Entity
@Table(name = "risk_data")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RiskData {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate date;

    @Column(nullable = false)
    private String riskCategory; // Категория риска (например: "финансовый", "операционный", "рыночный")

    @Column(name = "risk_value", nullable = false)
    private Double value; // Значение показателя риска

    @Column(nullable = false)
    private String status; // Состояние системы (например: "низкий риск", "средний риск", "высокий риск")

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "upload_id")
    private DataUpload upload; // Связь с загрузкой файла
}
