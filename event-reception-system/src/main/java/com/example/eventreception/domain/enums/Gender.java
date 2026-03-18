package com.example.eventreception.domain.enums;

public enum Gender {
    MALE,
    FEMALE;

    public String getLabel() {
        return switch (this) {
            case MALE -> "男";
            case FEMALE -> "女";
        };
    }
}
