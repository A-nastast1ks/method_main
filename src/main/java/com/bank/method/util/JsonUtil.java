package com.bank.method.util;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Утилитарный класс для работы с JSON
 * Используется для сериализации и десериализации данных анализа
 */
@Component
@Slf4j
public class JsonUtil {

    private final ObjectMapper objectMapper;

    public JsonUtil() {
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Преобразовать объект в JSON строку
     */
    public String toJson(Object object) {
        try {
            return objectMapper.writeValueAsString(object);
        } catch (JsonProcessingException e) {
            log.error("Ошибка сериализации объекта в JSON", e);
            throw new RuntimeException("Ошибка сериализации в JSON", e);
        }
    }

    /**
     * Преобразовать JSON строку в объект
     */
    public <T> T fromJson(String json, Class<T> clazz) {
        try {
            return objectMapper.readValue(json, clazz);
        } catch (JsonProcessingException e) {
            log.error("Ошибка десериализации JSON в объект", e);
            throw new RuntimeException("Ошибка десериализации из JSON", e);
        }
    }

    /**
     * Преобразовать JSON строку в Map
     */
    public Map<String, Object> jsonToMap(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (JsonProcessingException e) {
            log.error("Ошибка десериализации JSON в Map", e);
            throw new RuntimeException("Ошибка десериализации из JSON", e);
        }
    }

    /**
     * Преобразовать JSON строку в List
     */
    public <T> List<T> jsonToList(String json, Class<T> clazz) {
        try {
            return objectMapper.readValue(json, 
                objectMapper.getTypeFactory().constructCollectionType(List.class, clazz));
        } catch (JsonProcessingException e) {
            log.error("Ошибка десериализации JSON в List", e);
            throw new RuntimeException("Ошибка десериализации из JSON", e);
        }
    }

    /**
     * Преобразовать JSON строку в List<List<Double>> (для матриц)
     */
    public List<List<Double>> jsonToMatrix(String json) {
        try {
            return objectMapper.readValue(json, 
                new TypeReference<List<List<Double>>>() {});
        } catch (JsonProcessingException e) {
            log.error("Ошибка десериализации JSON в матрицу", e);
            throw new RuntimeException("Ошибка десериализации из JSON", e);
        }
    }
}
