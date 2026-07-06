package com.dr.driver.common.common.util;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 多区号手机号正则验证工具类
 * 支持：中国(+86)、中国香港(+852)、中国台湾(+886)、美国(+1)、新加坡(+65)等主流地区
 */
public class PhoneRegexUtil {

    // 预编译正则表达式（避免重复编译，提高性能）
    private static final Map<String, Pattern> PHONE_PATTERNS = new HashMap<>();

    // 初始化支持的区号-正则映射（可扩展）
    static {
        // 中国内地 (+86)：11位手机号，以13/14/15/16/17/18/19开头
        PHONE_PATTERNS.put("+86", Pattern.compile("^1[3-9]\\d{9}$"));
        // 中国香港 (+852)：8位数字，无开头限制
        PHONE_PATTERNS.put("+852", Pattern.compile("^\\d{8}$"));
        // 中国台湾 (+886)：10位数字，以09开头（不含区号时）或9开头（含区号时需去掉0）
        PHONE_PATTERNS.put("+886", Pattern.compile("^(09|9)\\d{8}$"));
        // 美国/加拿大 (+1)：10位数字，格式支持 xxx-xxx-xxxx 或 xxxxxxxxxx
        PHONE_PATTERNS.put("+1", Pattern.compile("^\\d{3}[-]?\\d{3}[-]?\\d{4}$"));
        // 新加坡 (+65)：8位数字，以8或9开头
        PHONE_PATTERNS.put("+65", Pattern.compile("^[89]\\d{7}$"));
        // 英国 (+44)：11位数字，以07开头（不含区号）或7开头（含区号）
        PHONE_PATTERNS.put("+44", Pattern.compile("^(07|7)\\d{9}$"));
        // 澳大利亚 (+61)：10位数字，以04开头（不含区号）或4开头（含区号）
        PHONE_PATTERNS.put("+61", Pattern.compile("^(04|4)\\d{8}$"));
        // 澳门（+853）：8位数字，以6开头
        PHONE_PATTERNS.put("+853", Pattern.compile("^6\\d{7}$"));
    }

    /**
     * 验证手机号格式（根据区号匹配对应正则）
     *
     * @param areaCode 区号（如 +86、+852，必须带 + 号）
     * @param phone    手机号（可含区号前缀，也可不含，需与正则匹配）
     * @return 是否验证通过
     */
    public static boolean validate(String areaCode, String phone) {
        // 校验入参非空
        if (areaCode == null || areaCode.trim().isEmpty() || phone == null || phone.trim().isEmpty()) {
            return false;
        }
        // 去除手机号中的空格、横杠等分隔符（可选，根据需求调整）
        String cleanPhone = phone.replaceAll("[\\s\\-\\(\\)]", "");
        // 获取对应区号的正则表达式
        Pattern pattern = PHONE_PATTERNS.get(areaCode.trim());
        if (pattern == null) {
            // 不支持的区号，返回false而不是抛出异常
            return false;
        }
        // 执行匹配
        return pattern.matcher(cleanPhone).matches();
    }


    /**
     * 新增/修改区号对应的正则规则（支持自定义扩展）
     *
     * @param areaCode 区号（如 +91 印度）
     * @param regex    对应的手机号正则表达式
     */
    public static void addAreaCodeRule(String areaCode, String regex) {
        if (areaCode == null || areaCode.trim().isEmpty() || regex == null || regex.trim().isEmpty()) {
            throw new IllegalArgumentException("区号和正则表达式不能为空");
        }
        PHONE_PATTERNS.put(areaCode.trim(), Pattern.compile(regex.trim()));
    }

    /**
     * 移除指定区号的规则
     *
     * @param areaCode 区号（如 +1）
     */
    public static void removeAreaCodeRule(String areaCode) {
        if (areaCode != null) {
            PHONE_PATTERNS.remove(areaCode.trim());
        }
    }

    /**
     * 大中华区手机号统一验证（支持内地、香港、台湾、澳门）
     *
     * @param phone 手机号（可含区号前缀，如 +85212345678）
     * @return 是否属于大中华区有效手机号
     */
    public static boolean validateGreaterChina(String phone) {
        if (phone == null) {
            return false;
        }
        String cleanPhone = phone.replaceAll("[\\s\\-\\(\\)]", "");

        //不带区号的情况（自动匹配地区规则）
        return validateChinaMainland(cleanPhone)    // 内地（11位）
                || validateHongKong(cleanPhone)     // 香港（8位）
                || validateTaiwan(cleanPhone)       // 台湾（9-10位）
                || validateMacau(cleanPhone);    // 澳门（8位，6开头）
    }

    /**
     * 中国内地手机号快捷验证（默认区号 +86）
     *
     * @param phone 中国手机号（11位数字）
     * @return 是否验证通过
     */
    public static boolean validateChinaMainland(String phone) {
        return validate("+86", phone);
    }

    /**
     * 中国香港手机号验证（+852）
     */
    public static boolean validateHongKong(String phone) {
        return validate("+852", phone);
    }

    /**
     * 中国台湾手机号验证（+886）
     */
    public static boolean validateTaiwan(String phone) {
        return validate("+886", phone);
    }

    public static boolean validateMacau(String phone) {
        return validate("+853", phone);
    }
}