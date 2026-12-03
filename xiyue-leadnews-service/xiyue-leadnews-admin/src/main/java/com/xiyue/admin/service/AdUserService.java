package com.xiyue.admin.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xiyue.model.admin.dtos.AdUserDto;
import com.xiyue.model.admin.pojos.AdUser;
import com.xiyue.model.common.dtos.ResponseResult;

public interface AdUserService extends IService<AdUser> {

    /**
     * 管理端登录
     * @param dto
     * @return
     */
    public ResponseResult login(AdUserDto dto);
}
