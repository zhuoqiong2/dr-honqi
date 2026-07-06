package com.dr.driver.common.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum AchievementCategoryEnum {

    SWAP(1, "SWAP", "换电站使用类"),
    PURE_SWAP(2, "PURE_SWAP", "换电忠诚类"),
    MILEAGE(3, "MILEAGE", "里程类"),
    DIGITAL(4, "DIGITAL", "数码先锋类");

    private final Integer code;
    private final String value;
    private final String desc;

    public static AchievementCategoryEnum fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (AchievementCategoryEnum anEnum : values()) {
            if (anEnum.getCode().equals(code)) {
                return anEnum;
            }
        }
        return null;
    }

    public static AchievementCategoryEnum fromValue(String value) {
        if (value == null) {
            return null;
        }
        for (AchievementCategoryEnum anEnum : values()) {
            if (anEnum.getValue().equals(value)) {
                return anEnum;
            }
        }
        return null;
    }
}
