package com.dr.driver.common.common.util;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * 安全工具类
 */
public class SecurityUtil {

    /**
     * 从当前登录用户中获取司机ID
     * @return 司机ID
     */
    public static Long getDriverId() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.getPrincipal() != null) {
                // 这里需要根据实际的用户信息结构来获取driverId
                // 假设用户信息是一个包含driverId的对象
                Object principal = authentication.getPrincipal();
                if (principal instanceof DriverUserDetails) {
                    return ((DriverUserDetails) principal).getDriverId();
                }
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 司机用户详情类
     */
    public static class DriverUserDetails {
        private Long driverId;

        public Long getDriverId() {
            return driverId;
        }

        public void setDriverId(Long driverId) {
            this.driverId = driverId;
        }
    }

}
