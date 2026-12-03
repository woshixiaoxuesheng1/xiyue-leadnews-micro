package com.xiyue.wemedia.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xiyue.model.common.dtos.ResponseResult;
import com.xiyue.model.wemedia.dtos.WmLoginDto;
import com.xiyue.model.wemedia.pojos.WmUser;



public interface WmUserService extends IService<WmUser> {

    /**
     * 自媒体端登录
     * @param dto
     * @return
     */
    public ResponseResult login(WmLoginDto dto);

}