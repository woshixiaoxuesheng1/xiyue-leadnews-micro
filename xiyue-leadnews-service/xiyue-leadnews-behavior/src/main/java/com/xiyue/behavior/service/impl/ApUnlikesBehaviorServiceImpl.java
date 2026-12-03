package com.xiyue.behavior.service.impl;

import com.alibaba.fastjson.JSON;
import com.xiyue.behavior.service.ApUnlikesBehaviorService;
import com.xiyue.behavior.service.BehaviorRecordService;
import com.xiyue.common.constants.BehaviorConstants;
import com.xiyue.common.redis.CacheService;
import com.xiyue.model.behavior.dtos.UnLikesBehaviorDto;
import com.xiyue.model.behavior.pojos.ApArticleBehavior;
import com.xiyue.model.common.dtos.ResponseResult;
import com.xiyue.model.common.enums.AppHttpCodeEnum;
import com.xiyue.model.user.pojos.ApUser;
import com.xiyue.utils.common.thread.AppThreadLocalUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * <p>
 * APP不喜欢行为表 服务实现类
 * </p>
 *
 * @author xiyue
 */
@Slf4j
@Service
public class ApUnlikesBehaviorServiceImpl implements ApUnlikesBehaviorService {

    @Autowired
    private CacheService cacheService;

    @Autowired
    private BehaviorRecordService behaviorRecordService;

    @Override
    public ResponseResult unLike(UnLikesBehaviorDto dto) {

        if (dto == null || dto.getArticleId() == null) {
            return ResponseResult.errorResult(AppHttpCodeEnum.PARAM_INVALID);
        }

        ApUser user = AppThreadLocalUtil.getUser();
        if (user == null || user.getId() == null || user.getId() <= 0) {
            return ResponseResult.errorResult(AppHttpCodeEnum.NEED_LOGIN);
        }

        if (dto.getType() == 0) {
            log.info("保存当前key:{} ,{}, {}", dto.getArticleId(), user.getId(), dto);
            cacheService.hPut(BehaviorConstants.UN_LIKE_BEHAVIOR + dto.getArticleId().toString(), user.getId().toString(), JSON.toJSONString(dto));
            behaviorRecordService.record(user.getId(), dto.getArticleId(), ApArticleBehavior.TYPE_UNLIKE, (short) 0);
        } else {
            log.info("删除当前key:{} ,{}, {}", dto.getArticleId(), user.getId(), dto);
            cacheService.hDelete(BehaviorConstants.UN_LIKE_BEHAVIOR + dto.getArticleId().toString(), user.getId().toString());
            behaviorRecordService.record(user.getId(), dto.getArticleId(), ApArticleBehavior.TYPE_UNLIKE, (short) 1);
        }

        return ResponseResult.okResult(AppHttpCodeEnum.SUCCESS);
    }
}
