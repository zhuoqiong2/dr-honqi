package com.dr.driver.common.common.util;

import javax.servlet.http.HttpServletRequest;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.regex.Pattern;

/**
 * IP 工具类：获取客户端真实IP、IP脱敏、IP格式校验等
 */
public class IpUtil {

    // 私有构造器（禁止实例化）
    private IpUtil() {
    }

    // 私有静态内部类（单例模式，按需加载）
    private static class SingletonHolder {
        private static final IpUtil INSTANCE = new IpUtil();
    }

    // 获取单例实例
    public static IpUtil getInstance() {
        return SingletonHolder.INSTANCE;
    }

    /**
     * 获取客户端真实IP地址（兼容代理、CDN等场景）
     *
     * @param request HttpServletRequest
     * @return 客户端真实IP（如 127.0.0.1）
     */
    public static String getClientIp(HttpServletRequest request) {
        if (request == null) {
            return "unknown";
        }

        // 可能的IP来源头（按优先级排序）
        String[] ipHeaders = {
                "X-Forwarded-For",    // 多层代理时，记录经过的所有IP（逗号分隔，第一个为真实IP）
                "Proxy-Client-IP",    // 代理服务器IP
                "WL-Proxy-Client-IP", // WebLogic代理
                "HTTP_CLIENT_IP",     // 部分代理
                "HTTP_X_FORWARDED_FOR"// 部分代理
        };

        String ip = null;
        for (String header : ipHeaders) {
            ip = request.getHeader(header);
            // 过滤无效IP（null、空字符串、unknown）
            if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip.trim())) {
                // 处理多层代理（取第一个有效IP）
                if (ip.contains(",")) {
                    ip = ip.split(",")[0].trim();
                }
                break;
            }
        }

        // 如果以上头都没有，则取请求的远程地址
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip.trim())) {
            ip = request.getRemoteAddr();
            // 处理本地地址（如 0:0:0:0:0:0:0:1 转为 127.0.0.1）
            if ("0:0:0:0:0:0:0:1".equals(ip)) {
                ip = "127.0.0.1";
            }
        }

        return ip;
    }

    /**
     * 校验IP地址格式是否合法（IPv4）
     *
     * @param ip IP地址
     * @return 是否合法
     */
    public boolean isValidIpv4(String ip) {
        if (ip == null || ip.isEmpty()) {
            return false;
        }

        // IPv4正则：xxx.xxx.xxx.xxx（每个段0-255）
        String regex = "^((25[0-5]|2[0-4]\\d|[01]?\\d\\d?)\\.){3}(25[0-5]|2[0-4]\\d|[01]?\\d\\d?)$";
        return Pattern.matches(regex, ip);
    }

    /**
     * IP地址脱敏（如 192.168.1.1 → 192.168.***.1）
     *
     * @param ip IP地址
     * @return 脱敏后的IP
     */
    public String desensitizeIp(String ip) {
        if (ip == null || !isValidIpv4(ip)) {
            return ip; // 非有效IPv4不脱敏
        }

        String[] parts = ip.split("\\.");
        if (parts.length != 4) {
            return ip;
        }

        // 保留前两段和最后一段，中间段脱敏
        return parts[0] + "." + parts[1] + ".***." + parts[3];
    }

    /**
     * 获取服务器IP地址
     *
     * @return 服务器IP（如 192.168.1.100）
     */
    public String getServerIp() {
        try {
            InetAddress localHost = InetAddress.getLocalHost();
            return localHost.getHostAddress();
        } catch (UnknownHostException e) {
            return "unknown";
        }
    }

    /**
     * 获取服务器主机名
     *
     * @return 服务器主机名
     */
    public String getServerHostName() {
        try {
            InetAddress localHost = InetAddress.getLocalHost();
            return localHost.getHostName();
        } catch (UnknownHostException e) {
            return "unknown";
        }
    }
}
