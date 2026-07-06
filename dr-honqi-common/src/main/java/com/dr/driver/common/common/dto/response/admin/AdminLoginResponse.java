package com.dr.driver.common.common.dto.response.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "后台管理员登录响应")
public class AdminLoginResponse {

    @Schema(description = "管理员ID")
    private Long userId;

    @Schema(description = "用户名")
    private String username;

    @Schema(description = "真实姓名")
    private String realName;

    @Schema(description = "访问令牌")
    private String token;

    @Schema(description = "角色列表")
    private List<String> roles;

    @Schema(description = "权限列表")
    private List<String> permissions;

    @Schema(description = "菜单列表")
    private List<?> menus;
}

