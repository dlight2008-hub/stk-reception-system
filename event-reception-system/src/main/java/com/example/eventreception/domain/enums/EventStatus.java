package com.example.eventreception.domain.enums;

public enum EventStatus {
    DRAFT,
    PUBLISHED,
    IN_PROGRESS,
    FINISHED,
    CANCELLED;

    public String getLabel() {
        return switch (this) {
            case DRAFT -> "草稿";
            case PUBLISHED -> "已发布";
            case IN_PROGRESS -> "进行中";
            case FINISHED -> "已结束";
            case CANCELLED -> "已取消";
        };
    }
}
