package com.xiyue.behavior.service.impl;

import com.alibaba.fastjson.JSON;
import com.xiyue.behavior.mapper.ApArticleBehaviorMapper;
import com.xiyue.behavior.service.ApLikesBehaviorService;
import com.xiyue.behavior.service.BehaviorRecordService;
import com.xiyue.common.constants.BehaviorConstants;
import com.xiyue.common.redis.CacheService;
import com.xiyue.model.behavior.dtos.LikesBehaviorDto;
import com.xiyue.model.behavior.pojos.ApArticleBehavior;
import com.xiyue.model.common.dtos.ResponseResult;
import com.xiyue.model.common.enums.AppHttpCodeEnum;
import com.xiyue.model.user.pojos.ApUser;
import com.xiyue.utils.common.thread.AppThreadLocalUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
@Transactional
@Slf4j
public class ApLikesBehaviorServiceImpl implements ApLikesBehaviorService {

    @Autowired
    private CacheService cacheService;

    @Autowired
    private BehaviorRecordService behaviorRecordService;

    @Autowired
    private ApArticleBehaviorMapper behaviorMapper;

    @Override
    public ResponseResult like(LikesBehaviorDto dto) {

        //1.检查参数
        if (dto == null || dto.getArticleId() == null || checkParam(dto)) {
            return ResponseResult.errorResult(AppHttpCodeEnum.PARAM_INVALID);
        }

        //2.是否登录（游客 token 中 id 为 0，不允许写行为）
        ApUser user = AppThreadLocalUtil.getUser();
        if (user == null || user.getId() == null || user.getId() <= 0) {
            return ResponseResult.errorResult(AppHttpCodeEnum.NEED_LOGIN);
        }

        //3.点赞  保存数据
        if (dto.getOperation() == 0) {
            Object obj = cacheService.hGet(
                    BehaviorConstants.LIKE_BEHAVIOR + dto.getArticleId().toString(), user.getId().toString());
            if (obj != null) {
                return ResponseResult.errorResult(AppHttpCodeEnum.PARAM_INVALID, "已点赞");
            }
            // 保存当前key
            log.info("保存当前key:{} ,{}, {}", dto.getArticleId(), user.getId(), dto);
            cacheService.hPut(BehaviorConstants.LIKE_BEHAVIOR + dto.getArticleId().toString(), user.getId().toString(), JSON.toJSONString(dto));

            // 落库 + 同步文章点赞数
            behaviorRecordService.record(user.getId(), dto.getArticleId(), ApArticleBehavior.TYPE_LIKE, (short) 0);
            behaviorMapper.updateArticleLikes(dto.getArticleId(), 1);
        } else {
            // 取消点赞前先校验是否真的点过赞，避免重复取消导致计数被多扣
            Object obj = cacheService.hGet(
                    BehaviorConstants.LIKE_BEHAVIOR + dto.getArticleId().toString(), user.getId().toString());
            if (obj == null) {
                return ResponseResult.errorResult(AppHttpCodeEnum.PARAM_INVALID, "尚未点赞");
            }
            // 删除当前key
            log.info("删除当前key:{}, {}", dto.getArticleId(), user.getId());
            cacheService.hDelete(BehaviorConstants.LIKE_BEHAVIOR + dto.getArticleId().toString(), user.getId().toString());

            behaviorRecordService.record(user.getId(), dto.getArticleId(), ApArticleBehavior.TYPE_LIKE, (short) 1);
            behaviorMapper.updateArticleLikes(dto.getArticleId(), -1);
        }


        return ResponseResult.okResult(AppHttpCodeEnum.SUCCESS);

    }

    /**
     * 检查参数
     *
     * @return
     */
    private boolean checkParam(LikesBehaviorDto dto) {
        if (dto.getType() > 2 || dto.getType() < 0 || dto.getOperation() > 1 || dto.getOperation() < 0) {
            return true;
        }
        return false;
    }
}
