package com.example.eventreception.domain.enums;

public enum ParticipantCategory {
    CATEGORY_A,
    CATEGORY_B;

    public String getLabel() {
        return switch (this) {
            case CATEGORY_A -> "甲类";
            case CATEGORY_B -> "乙类";
        };
    }
}
