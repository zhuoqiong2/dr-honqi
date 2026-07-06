package com.dr.honqi.service.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dr.honqi.service.entity.admin.SysUser;

public interface SysUserService extends IService<SysUser> {

    SysUser getByUsername(String username);

    void updateLastLogin(Long userId, String ip);
}
