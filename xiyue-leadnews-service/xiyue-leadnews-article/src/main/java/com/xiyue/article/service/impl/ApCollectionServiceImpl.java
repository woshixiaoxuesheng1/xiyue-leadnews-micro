package com.xiyue.article.service.impl;

import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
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
        //查询
        String collectionJson = (String) cacheService.hGet(BehaviorConstants.COLLECTION_BEHAVIOR + user.getId(), articleId.toString());
        if (dto.getOperation() == 0 && collectionJson != null) {
            return ResponseResult.errorResult(AppHttpCodeEnum.PARAM_INVALID, "已收藏");
        }
        if (dto.getOperation() == 1 && collectionJson == null) {
            return ResponseResult.errorResult(AppHttpCodeEnum.PARAM_INVALID, "尚未收藏");
        }

        ApArticleBehavior exist = behaviorMapper.selectOne(new LambdaQueryWrapper<ApArticleBehavior>()
                .eq(ApArticleBehavior::getUserId, user.getId())
                .eq(ApArticleBehavior::getArticleId, articleId)
                .eq(ApArticleBehavior::getBehaviorType, ApArticleBehavior.TYPE_COLLECTION)
                .last("limit 1"));

        if(dto.getOperation() == 0){
            log.info("文章收藏，保存key:{},{},{}", articleId, user.getId(), JSON.toJSONString(dto));
            cacheService.hPut(BehaviorConstants.COLLECTION_BEHAVIOR + user.getId(), articleId.toString(), JSON.toJSONString(dto));

            Date now = new Date();
            if (exist == null) {
                ApArticleBehavior behavior = new ApArticleBehavior();
                behavior.setUserId(user.getId());
                behavior.setArticleId(articleId);
                behavior.setBehaviorType(ApArticleBehavior.TYPE_COLLECTION);
                behavior.setOperation((short) 0);
                behavior.setCount(1);
                behavior.setCreatedTime(now);
                behavior.setUpdatedTime(now);
                behaviorMapper.insert(behavior);
            } else {
                ApArticleBehavior update = new ApArticleBehavior();
                update.setOperation((short) 0);
                update.setUpdatedTime(now);
                behaviorMapper.update(update, new LambdaQueryWrapper<ApArticleBehavior>()
                        .eq(ApArticleBehavior::getId, exist.getId()));
            }
            behaviorMapper.updateArticleCollection(articleId, 1);
        }else {
            log.info("文章取消收藏，删除key:{},{}", articleId, user.getId());
            cacheService.hDelete(BehaviorConstants.COLLECTION_BEHAVIOR + user.getId(), articleId.toString());

            if (exist != null) {
                ApArticleBehavior update = new ApArticleBehavior();
                update.setOperation((short) 1);
                update.setUpdatedTime(new Date());
                behaviorMapper.update(update, new LambdaQueryWrapper<ApArticleBehavior>()
                        .eq(ApArticleBehavior::getId, exist.getId()));
            }
            behaviorMapper.updateArticleCollection(articleId, -1);
        }

        return ResponseResult.okResult(AppHttpCodeEnum.SUCCESS);
    }
}
