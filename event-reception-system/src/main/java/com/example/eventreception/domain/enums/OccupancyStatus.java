package com.example.eventreception.domain.enums;

public enum OccupancyStatus {
    RESERVED,
    CHECKED_IN,
    CHECKED_OUT,
    CANCELLED;

    public String getLabel() {
        return switch (this) {
            case RESERVED -> "已预留";
            case CHECKED_IN -> "已入住";
            case CHECKED_OUT -> "已退房";
            case CANCELLED -> "已取消";
        };
    }
}
