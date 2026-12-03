package com.xiyue.wemedia.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xiyue.model.common.dtos.ResponseResult;
import com.xiyue.model.wemedia.pojos.WmChannel;

public interface WmChannelService extends IService<WmChannel> {

    /**
     * 查询所有频道
     * @return
     */
    public ResponseResult findAll();


}