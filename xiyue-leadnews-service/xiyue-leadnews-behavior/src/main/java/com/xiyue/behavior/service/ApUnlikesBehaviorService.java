package com.xiyue.behavior.service;

import com.xiyue.model.behavior.dtos.UnLikesBehaviorDto;
import com.xiyue.model.common.dtos.ResponseResult;

/**
 * <p>
 * APP不喜欢行为表 服务类
 * </p>
 *
 * @author xiyue
 */
public interface ApUnlikesBehaviorService {

    /**
     * 不喜欢
     * @param dto
     * @return
     */
    public ResponseResult unLike(UnLikesBehaviorDto dto);

}