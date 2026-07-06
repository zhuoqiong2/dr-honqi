package com.dr.driver.service.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dr.driver.service.entity.admin.SysUser;

public interface SysUserService extends IService<SysUser> {

    SysUser getByUsername(String username);

    void updateLastLogin(Long userId, String ip);
}
