package com.money.moneytrack_be.enums;

public enum BudgetStatus {
    OK,
    WARNING,   // spent >= warningThreshold %
    EXCEEDED   // spent >= 100 %
}
