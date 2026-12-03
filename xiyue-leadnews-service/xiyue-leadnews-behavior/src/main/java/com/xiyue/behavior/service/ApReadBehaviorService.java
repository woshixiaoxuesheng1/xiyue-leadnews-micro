package com.xiyue.behavior.service;

import com.xiyue.model.behavior.dtos.ReadBehaviorDto;
import com.xiyue.model.common.dtos.ResponseResult;

public interface ApReadBehaviorService {

    /**
     * 保存阅读行为
     * @param dto
     * @return
     */
    public ResponseResult readBehavior(ReadBehaviorDto dto);
}
