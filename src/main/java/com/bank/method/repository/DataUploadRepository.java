package com.bank.method.repository;

import com.bank.method.model.DataUpload;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository для работы с загрузками файлов
 */
@Repository
public interface DataUploadRepository extends JpaRepository<DataUpload, Long> {

    /**
     * Найти загрузку по имени файла
     */
    Optional<DataUpload> findByFileName(String fileName);

    /**
     * Найти все загрузки, отсортированные по дате (новые сначала)
     */
    List<DataUpload> findAllByOrderByUploadDateDesc();

    /**
     * Найти загрузки в диапазоне дат
     */
    List<DataUpload> findByUploadDateBetween(LocalDateTime startDate, LocalDateTime endDate);

    /**
     * Удалить загрузку и все связанные данные (каскадное удаление настроено в модели)
     */
    void deleteById(Long id);

    /**
     * Подсчитать общее количество загрузок
     */
    long count();
}
