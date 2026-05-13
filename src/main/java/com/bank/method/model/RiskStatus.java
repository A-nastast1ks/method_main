package com.bank.method.model;

/**
 * Enum для определения состояний риска
 * Используется для классификации уровней рисков в системе
 */
public enum RiskStatus {
    
    LOW("низкий риск"),
    MEDIUM("средний риск"),
    HIGH("высокий риск"),
    CRITICAL("критический риск");
    
    private final String displayName;
    
    RiskStatus(String displayName) {
        this.displayName = displayName;
    }
    
    public String getDisplayName() {
        return displayName;
    }
    
    /**
     * Определяет статус риска на основе числового значения
     * @param value значение показателя риска
     * @return соответствующий статус
     */
    public static RiskStatus fromValue(Double value) {
        if (value == null) {
            return MEDIUM;
        }
        
        if (value < 25.0) {
            return LOW;
        } else if (value < 50.0) {
            return MEDIUM;
        } else if (value < 75.0) {
            return HIGH;
        } else {
            return CRITICAL;
        }
    }
}
