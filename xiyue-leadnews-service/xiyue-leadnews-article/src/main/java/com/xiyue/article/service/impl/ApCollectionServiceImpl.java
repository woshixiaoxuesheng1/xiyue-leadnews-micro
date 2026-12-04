package com.xiyue.article.service.impl;

import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.xiyue.article.mapper.ApArticleBehaviorMapper;
import com.xiyue.article.service.ApCollectionService;
import com.xiyue.common.constants.BehaviorConstants;
import com.xiyue.common.redis.CacheService;
import com.xiyue.model.article.dtos.CollectionBehaviorDto;
import com.xiyue.model.behavior.pojos.ApArticleBehavior;
import com.xiyue.model.common.dtos.ResponseResult;
import com.xiyue.model.common.enums.AppHttpCodeEnum;
import com.xiyue.model.user.pojos.ApUser;
import com.xiyue.utils.common.thread.AppThreadLocalUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;

@Service
@Slf4j
public class ApCollectionServiceImpl implements ApCollectionService {

    @Autowired
    private CacheService cacheService;

    @Autowired
    private ApArticleBehaviorMapper behaviorMapper;

    /**
     * 文章收藏与取消：Redis 做快判，DB 做持久，并同步文章收藏数
     * @param dto
     * @return
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResponseResult collection(CollectionBehaviorDto dto) {
        //条件判断
        if(dto == null || dto.getEntryId() == null){
            return ResponseResult.errorResult(AppHttpCodeEnum.PARAM_INVALID);
        }

        //判断是否登录
        ApUser user = AppThreadLocalUtil.getUser();
        if(user == null || user.getId() == null || user.getId() <= 0){
            return ResponseResult.errorResult(AppHttpCodeEnum.NEED_LOGIN);
        }

        Long articleId = dto.getEntryId();
        short operation = dto.getOperation() == null ? (short) 0 : dto.getOperation().shortValue();

        // 以唯一索引 (user_id, article_id, behavior_type) 为准切换状态，Redis 仅作加速缓存
        boolean changed = switchState(user.getId(), articleId, operation);
        if (!changed) {
            return ResponseResult.errorResult(
                    AppHttpCodeEnum.PARAM_INVALID, operation == 0 ? "已收藏" : "尚未收藏");
        }

        try {
            if (operation == 0) {
                log.info("文章收藏，保存key:{},{},{}", articleId, user.getId(), JSON.toJSONString(dto));
                cacheService.hPut(BehaviorConstants.COLLECTION_BEHAVIOR + user.getId(),
                        articleId.toString(), JSON.toJSONString(dto));
            } else {
                log.info("文章取消收藏，删除key:{},{}", articleId, user.getId());
                cacheService.hDelete(BehaviorConstants.COLLECTION_BEHAVIOR + user.getId(), articleId.toString());
            }
        } catch (Exception e) {
            // 缓存异常不影响已经落库的行为与计数
            log.warn("同步收藏缓存失败，articleId={}, userId={}", articleId, user.getId(), e);
        }

        behaviorMapper.updateArticleCollection(articleId, operation == 0 ? 1 : -1);

        return ResponseResult.okResult(AppHttpCodeEnum.SUCCESS);
    }

    /**
     * 切换收藏状态并返回是否真的发生了变化。
     * 依赖唯一索引保证并发安全：重复收藏/重复取消都不会命中更新行，从而不会重复计数。
     */
    private boolean switchState(Integer userId, Long articleId, short operation) {
        Date now = new Date();
        if (operation == 0) {
            // 先把已取消(1)的记录翻回有效(0)
            int rows = behaviorMapper.update(null, new UpdateWrapper<ApArticleBehavior>()
                    .set("operation", 0)
                    .set("updated_time", now)
                    .eq("user_id", userId)
                    .eq("article_id", articleId)
                    .eq("behavior_type", ApArticleBehavior.TYPE_COLLECTION)
                    .eq("operation", 1));
            if (rows > 0) {
                return true;
            }
            ApArticleBehavior behavior = new ApArticleBehavior();
            behavior.setUserId(userId);
            behavior.setArticleId(articleId);
            behavior.setBehaviorType(ApArticleBehavior.TYPE_COLLECTION);
            behavior.setOperation((short) 0);
            behavior.setCount(1);
            behavior.setCreatedTime(now);
            behavior.setUpdatedTime(now);
            try {
                behaviorMapper.insert(behavior);
                return true;
            } catch (DuplicateKeyException e) {
                // 唯一索引拦下，说明已收藏
                return false;
            }
        }

        int rows = behaviorMapper.update(null, new UpdateWrapper<ApArticleBehavior>()
                .set("operation", 1)
                .set("updated_time", now)
                .eq("user_id", userId)
                .eq("article_id", articleId)
                .eq("behavior_type", ApArticleBehavior.TYPE_COLLECTION)
                .eq("operation", 0));
        return rows > 0;
    }
}
