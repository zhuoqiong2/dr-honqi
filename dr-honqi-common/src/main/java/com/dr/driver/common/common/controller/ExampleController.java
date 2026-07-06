package com.dr.driver.common.common.controller;

import com.dr.driver.common.common.annotation.TokenRequired;
import com.dr.driver.common.common.context.AppUserContext;
import com.dr.driver.common.common.dto.request.app.AppResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/example")
public class ExampleController {

    @GetMapping("/protected")
    @TokenRequired
    public AppResult<String> protectedEndpoint() {
        Long userId = AppUserContext.getCurrentUserId();
        return AppResult.success("访问成功！用户ID: " + userId);
    }

    @GetMapping("/public")
    public AppResult<String> publicEndpoint() {
        return AppResult.success("这是一个公开接口，不需要Token");
    }
}
