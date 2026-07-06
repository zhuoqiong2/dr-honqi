package com.dr.driver.common.common.dto.request.app;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.Size;

@Data
@Schema(description = "修改用户信息请求")
public class UpdateUserInfoRequest {

    @Schema(description = "昵称")
    private String nickName;

    @Schema(description = "头像URL（上传头像后返回的avatarUrl）")
    private String avatar;

}
