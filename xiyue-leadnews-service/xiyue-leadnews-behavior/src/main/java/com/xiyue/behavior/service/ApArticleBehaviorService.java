package com.xiyue.behavior.service;

import com.xiyue.model.behavior.dtos.ForwardBehaviorDto;
import com.xiyue.model.behavior.dtos.ShareBehaviorDto;
import com.xiyue.model.behavior.dtos.ShowBehaviorDto;
import com.xiyue.model.common.dtos.ResponseResult;

/**
 * 文章展现、转发、分享行为
 *
 * @author xiyue
 */
public interface ApArticleBehaviorService {

    /**
     * 列表页文章展现上报（批量）
     */
    ResponseResult showBehavior(ShowBehaviorDto dto);

    /**
     * 文章转发
     */
    ResponseResult forwardBehavior(ForwardBehaviorDto dto);

    /**
     * 文章分享
     */
    ResponseResult shareBehavior(ShareBehaviorDto dto);
}
