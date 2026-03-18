package com.example.eventreception.domain.enums;

public enum RoomGenderPolicy {
    MALE_ONLY,
    FEMALE_ONLY;

    public String getLabel() {
        return switch (this) {
            case MALE_ONLY -> "男生房";
            case FEMALE_ONLY -> "女生房";
        };
    }
}
