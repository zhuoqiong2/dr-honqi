package com.dr.driver.common.common.enums;

import lombok.Getter;

/**
 * 成就计算类型枚举
 */
@Getter
public enum AchievementCalcTypeEnum {

    UNLIMITED("unlimited", "无限制累计", "cumulative"),
    SINGLE("single", "单月", "monthly"),
    CONSECUTIVE("consecutive", "连续N月", "monthly"),
    ANNUAL("annual", "全年", "monthly"),
    DAILY("daily", "按天累计", "daily");

    private final String code;
    private final String desc;
    private final String dataSource; // cumulative-累计, monthly-按月, daily-按天

    AchievementCalcTypeEnum(String code, String desc, String dataSource) {
        this.code = code;
        this.desc = desc;
        this.dataSource = dataSource;
    }

    public static AchievementCalcTypeEnum fromCode(String code) {
        if (code == null) {
            return UNLIMITED;
        }
        for (AchievementCalcTypeEnum anEnum : values()) {
            if (anEnum.code.equals(code)) {
                return anEnum;
            }
        }
        return UNLIMITED;
    }

    /**
     * 是否按天计算
     */
    public boolean isDaily() {
        return "daily".equals(this.dataSource);
    }

    /**
     * 是否按月计算
     */
    public boolean isMonthly() {
        return "monthly".equals(this.dataSource);
    }

    /**
     * 是否累计数据
     */
    public boolean isCumulative() {
        return "cumulative".equals(this.dataSource);
    }

    /**
     * 是否单月类型
     */
    public boolean isSingle() {
        return "single".equals(this.code);
    }

    /**
     * 是否连续类型
     */
    public boolean isConsecutive() {
        return "consecutive".equals(this.code);
    }

    /**
     * 是否年度类型
     */
    public boolean isAnnual() {
        return "annual".equals(this.code);
    }
}
