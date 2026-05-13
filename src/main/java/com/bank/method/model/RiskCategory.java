package com.bank.method.model;

/**
 * Enum для определения категорий бизнес-рисков
 */
public enum RiskCategory {
    
    FINANCIAL("финансовый"),
    OPERATIONAL("операционный"),
    MARKET("рыночный"),
    CREDIT("кредитный"),
    LIQUIDITY("ликвидность"),
    STRATEGIC("стратегический"),
    COMPLIANCE("соответствие требованиям"),
    REPUTATIONAL("репутационный");
    
    private final String displayName;
    
    RiskCategory(String displayName) {
        this.displayName = displayName;
    }
    
    public String getDisplayName() {
        return displayName;
    }
}
