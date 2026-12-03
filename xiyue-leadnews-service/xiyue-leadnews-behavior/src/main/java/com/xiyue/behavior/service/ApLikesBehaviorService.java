package com.xiyue.behavior.service;

import com.xiyue.model.behavior.dtos.LikesBehaviorDto;
import com.xiyue.model.common.dtos.ResponseResult;

public interface ApLikesBehaviorService {

    /**
     * 存储喜欢数据
     * @param dto
     * @return
     */
    public ResponseResult like(LikesBehaviorDto dto);
}
