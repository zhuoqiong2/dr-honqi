package com.dr.driver.common.common.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * LocalDateTime 工具类 - 用于安全高效地处理日期时间操作
 *
 * <p>特性:
 * <ul>
 *   <li>线程安全</li>
 *   <li>全面的异常处理</li>
 *   <li>支持多种常用格式</li>
 *   <li>内置缓存提高性能</li>
 *   <li>详细的日志记录</li>
 * </ul>
 *
 * @author Your Company
 * @since 1.0
 */
public final class LocalDateTimeUtils {

    private static final Logger log = LoggerFactory.getLogger(LocalDateTimeUtils.class);

    // 常用格式化器
    public static final DateTimeFormatter ISO_LOCAL_DATE_TIME = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
    public static final DateTimeFormatter ISO_DATE_TIME = DateTimeFormatter.ISO_DATE_TIME;
    public static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ISO_DATE;
    public static final DateTimeFormatter BASIC_ISO_DATE = DateTimeFormatter.BASIC_ISO_DATE;

    // 自定义常用格式
    public static final DateTimeFormatter YYYY_MM_DD_HH_MM_SS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    public static final DateTimeFormatter YYYY_MM_DD = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    public static final DateTimeFormatter YYYYMMDD = DateTimeFormatter.ofPattern("yyyyMMdd");
    public static final DateTimeFormatter YYYYMMDDHHMMSS = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    public static final DateTimeFormatter HH_MM_SS = DateTimeFormatter.ofPattern("HH:mm:ss");

    // 格式化器缓存 - 提高性能
    private static final Map<String, DateTimeFormatter> FORMATTER_CACHE = new ConcurrentHashMap<>();

    // 私有构造函数防止实例化
    private LocalDateTimeUtils() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * 安全解析字符串为 LocalDateTime
     *
     * @param dateTimeStr 日期时间字符串
     * @return 解析后的 LocalDateTime，如果解析失败返回 null
     */
    public static LocalDateTime parse(String dateTimeStr) {
        return parse(dateTimeStr, (DateTimeFormatter[]) null);
    }

    /**
     * 使用指定格式安全解析字符串为 LocalDateTime
     *
     * @param dateTimeStr 日期时间字符串
     * @param pattern 日期时间格式模式
     * @return 解析后的 LocalDateTime，如果解析失败返回 null
     */
    public static LocalDateTime parse(String dateTimeStr, String pattern) {
        if (dateTimeStr == null || pattern == null) {
            return null;
        }

        try {
            DateTimeFormatter formatter = getFormatter(pattern);
            return LocalDateTime.parse(dateTimeStr.trim(), formatter);
        } catch (DateTimeParseException e) {
            log.warn("Failed to parse datetime string '{}' with pattern '{}': {}",
                    dateTimeStr, pattern, e.getMessage());
            return null;
        }
    }

    /**
     * 使用多个格式安全解析字符串为 LocalDateTime（按顺序尝试）
     *
     * @param dateTimeStr 日期时间字符串
     * @param patterns 日期时间格式模式数组
     * @return 解析后的 LocalDateTime，如果所有格式都解析失败返回 null
     */
    public static LocalDateTime parse(String dateTimeStr, String... patterns) {
        if (dateTimeStr == null || dateTimeStr.trim().isEmpty()) {
            return null;
        }

        String trimmed = dateTimeStr.trim();

        // 如果没有提供格式，使用默认格式
        if (patterns == null || patterns.length == 0) {
            return parseWithDefaultFormatters(trimmed);
        }

        // 按顺序尝试每个格式
        for (String pattern : patterns) {
            if (pattern == null) continue;

            try {
                DateTimeFormatter formatter = getFormatter(pattern);
                return LocalDateTime.parse(trimmed, formatter);
            } catch (DateTimeParseException ignored) {
                // 继续尝试下一个格式
            }
        }

        log.warn("Failed to parse datetime string '{}' with any provided patterns", dateTimeStr);
        return null;
    }

    /**
     * 使用多个格式化器安全解析字符串为 LocalDateTime（按顺序尝试）
     *
     * @param dateTimeStr 日期时间字符串
     * @param formatters 日期时间格式化器数组
     * @return 解析后的 LocalDateTime，如果所有格式化器都解析失败返回 null
     */
    public static LocalDateTime parse(String dateTimeStr, DateTimeFormatter... formatters) {
        if (dateTimeStr == null || dateTimeStr.trim().isEmpty()) {
            return null;
        }

        String trimmed = dateTimeStr.trim();

        // 如果没有提供格式化器，使用默认格式
        if (formatters == null || formatters.length == 0) {
            return parseWithDefaultFormatters(trimmed);
        }

        // 按顺序尝试每个格式化器
        for (DateTimeFormatter formatter : formatters) {
            if (formatter == null) continue;

            try {
                return LocalDateTime.parse(trimmed, formatter);
            } catch (DateTimeParseException ignored) {
                // 继续尝试下一个格式化器
            }
        }

        log.warn("Failed to parse datetime string '{}' with any provided formatters", dateTimeStr);
        return null;
    }

    /**
     * 使用默认格式化器解析字符串
     */
    private static LocalDateTime parseWithDefaultFormatters(String dateTimeStr) {
        DateTimeFormatter[] defaultFormatters = {
                ISO_LOCAL_DATE_TIME,
                YYYY_MM_DD_HH_MM_SS,
                DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"),
                DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss"),
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
                DateTimeFormatter.ofPattern("yyyy-MM-dd")
        };

        for (DateTimeFormatter formatter : defaultFormatters) {
            try {
                if (formatter == YYYY_MM_DD) {
                    // 特殊处理只有日期的情况
                    LocalDate date = LocalDate.parse(dateTimeStr, formatter);
                    return date.atStartOfDay();
                }
                return LocalDateTime.parse(dateTimeStr, formatter);
            } catch (DateTimeParseException ignored) {
                // 继续尝试下一个格式化器
            }
        }

        log.warn("Failed to parse datetime string '{}' with any default formatters", dateTimeStr);
        return null;
    }

    /**
     * 格式化 LocalDateTime 为字符串
     *
     * @param dateTime 要格式化的日期时间
     * @param pattern 日期时间格式模式
     * @return 格式化后的字符串，如果输入为 null 返回 null
     */
    public static String format(LocalDateTime dateTime, String pattern) {
        if (dateTime == null || pattern == null) {
            return null;
        }

        try {
            DateTimeFormatter formatter = getFormatter(pattern);
            return dateTime.format(formatter);
        } catch (Exception e) {
            log.warn("Failed to format datetime with pattern '{}': {}", pattern, e.getMessage());
            return null;
        }
    }

    /**
     * 格式化 LocalDateTime 为字符串（使用预定义格式）
     *
     * @param dateTime 要格式化的日期时间
     * @return 格式化后的字符串，如果输入为 null 返回 null
     */
    public static String format(LocalDateTime dateTime) {
        if (dateTime == null) {
            return null;
        }

        try {
            return dateTime.format(YYYY_MM_DD_HH_MM_SS);
        } catch (Exception e) {
            log.warn("Failed to format datetime: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 获取或创建 DateTimeFormatter（带缓存）
     */
    private static DateTimeFormatter getFormatter(String pattern) {
        return FORMATTER_CACHE.computeIfAbsent(pattern, DateTimeFormatter::ofPattern);
    }

    /**
     * 将 Date 转换为 LocalDateTime（系统默认时区）
     *
     * @param date 要转换的 Date
     * @return 转换后的 LocalDateTime，如果输入为 null 返回 null
     */
    public static LocalDateTime fromDate(Date date) {
        if (date == null) {
            return null;
        }
        return LocalDateTime.ofInstant(date.toInstant(), ZoneId.systemDefault());
    }

    /**
     * 将 LocalDateTime 转换为 Date（系统默认时区）
     *
     * @param dateTime 要转换的 LocalDateTime
     * @return 转换后的 Date，如果输入为 null 返回 null
     */
    public static Date toDate(LocalDateTime dateTime) {
        if (dateTime == null) {
            return null;
        }
        return Date.from(dateTime.atZone(ZoneId.systemDefault()).toInstant());
    }

    /**
     * 将 Instant 转换为 LocalDateTime（系统默认时区）
     *
     * @param instant 要转换的 Instant
     * @return 转换后的 LocalDateTime，如果输入为 null 返回 null
     */
    public static LocalDateTime fromInstant(Instant instant) {
        if (instant == null) {
            return null;
        }
        return LocalDateTime.ofInstant(instant, ZoneId.systemDefault());
    }

    /**
     * 将 LocalDateTime 转换为 Instant（系统默认时区）
     *
     * @param dateTime 要转换的 LocalDateTime
     * @return 转换后的 Instant，如果输入为 null 返回 null
     */
    public static Instant toInstant(LocalDateTime dateTime) {
        if (dateTime == null) {
            return null;
        }
        return dateTime.atZone(ZoneId.systemDefault()).toInstant();
    }

    /**
     * 计算两个 LocalDateTime 之间的天数差
     *
     * @param start 开始时间
     * @param end 结束时间
     * @return 天数差（end - start），如果任一参数为 null 返回 0
     */
    public static long daysBetween(LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null) {
            return 0;
        }
        return ChronoUnit.DAYS.between(start, end);
    }

    /**
     * 计算两个 LocalDateTime 之间的小时数差
     *
     * @param start 开始时间
     * @param end 结束时间
     * @return 小时数差（end - start），如果任一参数为 null 返回 0
     */
    public static long hoursBetween(LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null) {
            return 0;
        }
        return ChronoUnit.HOURS.between(start, end);
    }

    /**
     * 计算两个 LocalDateTime 之间的分钟数差
     *
     * @param start 开始时间
     * @param end 结束时间
     * @return 分钟数差（end - start），如果任一参数为 null 返回 0
     */
    public static long minutesBetween(LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null) {
            return 0;
        }
        return ChronoUnit.MINUTES.between(start, end);
    }

    /**
     * 判断是否为今天
     *
     * @param dateTime 要检查的日期时间
     * @return 如果是今天返回 true，否则返回 false
     */
    public static boolean isToday(LocalDateTime dateTime) {
        if (dateTime == null) {
            return false;
        }
        return dateTime.toLocalDate().equals(LocalDate.now());
    }

    /**
     * 判断是否为本周
     *
     * @param dateTime 要检查的日期时间
     * @return 如果是本周返回 true，否则返回 false
     */
    public static boolean isThisWeek(LocalDateTime dateTime) {
        if (dateTime == null) {
            return false;
        }
        LocalDate date = dateTime.toLocalDate();
        LocalDate now = LocalDate.now();
        return date.getYear() == now.getYear() &&
                date.getDayOfYear() / 7 == now.getDayOfYear() / 7;
    }

    /**
     * 判断是否为本月
     *
     * @param dateTime 要检查的日期时间
     * @return 如果是本月返回 true，否则返回 false
     */
    public static boolean isThisMonth(LocalDateTime dateTime) {
        if (dateTime == null) {
            return false;
        }
        return dateTime.getMonth() == LocalDateTime.now().getMonth() &&
                dateTime.getYear() == LocalDateTime.now().getYear();
    }

    /**
     * 获取当天开始时间（00:00:00）
     *
     * @param dateTime 日期时间
     * @return 当天开始时间，如果输入为 null 返回 null
     */
    public static LocalDateTime startOfDay(LocalDateTime dateTime) {
        if (dateTime == null) {
            return null;
        }
        return dateTime.toLocalDate().atStartOfDay();
    }

    /**
     * 获取当天结束时间（23:59:59.999999999）
     *
     * @param dateTime 日期时间
     * @return 当天结束时间，如果输入为 null 返回 null
     */
    public static LocalDateTime endOfDay(LocalDateTime dateTime) {
        if (dateTime == null) {
            return null;
        }
        return dateTime.toLocalDate().atTime(LocalTime.MAX);
    }

    /**
     * 验证日期时间字符串是否有效
     *
     * @param dateTimeStr 日期时间字符串
     * @param pattern 日期时间格式模式
     * @return 如果有效返回 true，否则返回 false
     */
    public static boolean isValid(String dateTimeStr, String pattern) {
        if (dateTimeStr == null || pattern == null) {
            return false;
        }

        try {
            DateTimeFormatter formatter = getFormatter(pattern);
            LocalDateTime.parse(dateTimeStr.trim(), formatter);
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    /**
     * 验证日期时间字符串是否有效（使用默认格式）
     *
     * @param dateTimeStr 日期时间字符串
     * @return 如果有效返回 true，否则返回 false
     */
    public static boolean isValid(String dateTimeStr) {
        return parse(dateTimeStr) != null;
    }
}