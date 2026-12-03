package com.xiyue.behavior.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiyue.behavior.mapper.ApArticleBehaviorMapper;
import com.xiyue.behavior.service.BehaviorRecordService;
import com.xiyue.model.behavior.pojos.ApArticleBehavior;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.Date;

/**
 * 行为持久化实现：DB 失败不影响主流程（Redis 侧已记录）
 *
 * @author xiyue
 */
@Service
@Slf4j
public class BehaviorRecordServiceImpl implements BehaviorRecordService {

    @Autowired
    private ApArticleBehaviorMapper behaviorMapper;

    @Override
    public void record(Integer userId, Long articleId, short behaviorType, short operation) {
        if (userId == null || articleId == null) {
            return;
        }
        try {
            ApArticleBehavior exist = findOne(userId, articleId, behaviorType);
            if (exist == null) {
                ApArticleBehavior behavior = new ApArticleBehavior();
                behavior.setUserId(userId);
                behavior.setArticleId(articleId);
                behavior.setBehaviorType(behaviorType);
                behavior.setOperation(operation);
                behavior.setCount(1);
                behavior.setCreatedTime(new Date());
                behavior.setUpdatedTime(new Date());
                try {
                    behaviorMapper.insert(behavior);
                } catch (DuplicateKeyException e) {
                    // 并发插入，转为更新
                    updateOperation(userId, articleId, behaviorType, operation);
                }
            } else {
                updateOperation(userId, articleId, behaviorType, operation);
            }
        } catch (Exception e) {
            log.warn("保存文章行为失败，userId={}, articleId={}, type={}", userId, articleId, behaviorType, e);
        }
    }

    @Override
    public void increase(Integer userId, Long articleId, short behaviorType, int count) {
        if (userId == null || articleId == null || count <= 0) {
            return;
        }
        try {
            ApArticleBehavior exist = findOne(userId, articleId, behaviorType);
            if (exist == null) {
                ApArticleBehavior behavior = new ApArticleBehavior();
                behavior.setUserId(userId);
                behavior.setArticleId(articleId);
                behavior.setBehaviorType(behaviorType);
                behavior.setOperation((short) 0);
                behavior.setCount(count);
                behavior.setCreatedTime(new Date());
                behavior.setUpdatedTime(new Date());
                try {
                    behaviorMapper.insert(behavior);
                } catch (DuplicateKeyException e) {
                    addCount(userId, articleId, behaviorType, count);
                }
            } else {
                addCount(userId, articleId, behaviorType, count);
            }
        } catch (Exception e) {
            log.warn("累加文章行为失败，userId={}, articleId={}, type={}", userId, articleId, behaviorType, e);
        }
    }

    @Override
    public boolean exists(Integer userId, Long articleId, short behaviorType) {
        if (userId == null || articleId == null) {
            return false;
        }
        try {
            ApArticleBehavior exist = findOne(userId, articleId, behaviorType);
            return exist != null && exist.getOperation() != null && exist.getOperation() == 0;
        } catch (Exception e) {
            log.warn("查询文章行为失败，userId={}, articleId={}, type={}", userId, articleId, behaviorType, e);
            return false;
        }
    }

    private ApArticleBehavior findOne(Integer userId, Long articleId, short behaviorType) {
        return behaviorMapper.selectOne(new LambdaQueryWrapper<ApArticleBehavior>()
                .eq(ApArticleBehavior::getUserId, userId)
                .eq(ApArticleBehavior::getArticleId, articleId)
                .eq(ApArticleBehavior::getBehaviorType, behaviorType)
                .last("limit 1"));
    }

    private void updateOperation(Integer userId, Long articleId, short behaviorType, short operation) {
        ApArticleBehavior update = new ApArticleBehavior();
        update.setOperation(operation);
        update.setUpdatedTime(new Date());
        behaviorMapper.update(update, new LambdaQueryWrapper<ApArticleBehavior>()
                .eq(ApArticleBehavior::getUserId, userId)
                .eq(ApArticleBehavior::getArticleId, articleId)
                .eq(ApArticleBehavior::getBehaviorType, behaviorType));
    }

    private void addCount(Integer userId, Long articleId, short behaviorType, int count) {
        behaviorMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<ApArticleBehavior>()
                .setSql("count = count + " + count)
                .eq("user_id", userId)
                .eq("article_id", articleId)
                .eq("behavior_type", behaviorType));
    }
}
