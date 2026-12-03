package com.xiyue.behavior.service.impl;

import com.xiyue.behavior.service.ApArticleBehaviorService;
import com.xiyue.behavior.service.BehaviorRecordService;
import com.xiyue.model.behavior.dtos.ForwardBehaviorDto;
import com.xiyue.model.behavior.dtos.ShareBehaviorDto;
import com.xiyue.model.behavior.dtos.ShowBehaviorDto;
import com.xiyue.model.behavior.pojos.ApArticleBehavior;
import com.xiyue.model.common.dtos.ResponseResult;
import com.xiyue.model.common.enums.AppHttpCodeEnum;
import com.xiyue.model.user.pojos.ApUser;
import com.xiyue.utils.common.thread.AppThreadLocalUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 展现、转发、分享行为实现
 *
 * @author xiyue
 */
@Service
@Slf4j
public class ApArticleBehaviorServiceImpl implements ApArticleBehaviorService {

    /** 单次上报的展现上限，防止异常客户端刷接口 */
    private static final int MAX_SHOW_SIZE = 50;

    @Autowired
    private BehaviorRecordService behaviorRecordService;

    @Override
    public ResponseResult showBehavior(ShowBehaviorDto dto) {
        if (dto == null || dto.getArticleIds() == null || dto.getArticleIds().isEmpty()) {
            return ResponseResult.errorResult(AppHttpCodeEnum.PARAM_INVALID, "展现文章不能为空");
        }
        Integer userId = currentUserId(dto.getEquipmentId());
        if (userId == null) {
            return ResponseResult.errorResult(AppHttpCodeEnum.PARAM_INVALID, "缺少用户或设备标识");
        }
        List<ShowBehaviorDto.ArticleId> ids = dto.getArticleIds();
        int size = Math.min(ids.size(), MAX_SHOW_SIZE);
        for (int i = 0; i < size; i++) {
            ShowBehaviorDto.ArticleId item = ids.get(i);
            if (item == null || item.getId() == null) {
                continue;
            }
            behaviorRecordService.increase(userId, item.getId(), ApArticleBehavior.TYPE_SHOW, 1);
        }
        log.info("展现行为上报：userId={}, count={}", userId, size);
        return ResponseResult.okResult(AppHttpCodeEnum.SUCCESS);
    }

    @Override
    public ResponseResult forwardBehavior(ForwardBehaviorDto dto) {
        if (dto == null || dto.getArticleId() == null) {
            return ResponseResult.errorResult(AppHttpCodeEnum.PARAM_INVALID);
        }
        Integer userId = currentUserId(dto.getEquipmentId());
        if (userId == null || userId <= 0) {
            return ResponseResult.errorResult(AppHttpCodeEnum.NEED_LOGIN);
        }
        behaviorRecordService.record(userId, dto.getArticleId(), ApArticleBehavior.TYPE_FORWARD, (short) 0);
        log.info("转发行为：userId={}, articleId={}", userId, dto.getArticleId());
        return ResponseResult.okResult(AppHttpCodeEnum.SUCCESS);
    }

    @Override
    public ResponseResult shareBehavior(ShareBehaviorDto dto) {
        if (dto == null || dto.getArticleId() == null) {
            return ResponseResult.errorResult(AppHttpCodeEnum.PARAM_INVALID);
        }
        Integer userId = currentUserId(dto.getEquipmentId());
        if (userId == null || userId <= 0) {
            return ResponseResult.errorResult(AppHttpCodeEnum.NEED_LOGIN);
        }
        behaviorRecordService.record(userId, dto.getArticleId(), ApArticleBehavior.TYPE_SHARE, (short) 0);
        log.info("分享行为：userId={}, articleId={}, type={}", userId, dto.getArticleId(), dto.getType());
        return ResponseResult.okResult(AppHttpCodeEnum.SUCCESS);
    }

    /**
     * 优先取登录用户，游客回退到设备id（设备id 为 0 或空时返回 null）
     */
    private Integer currentUserId(Integer equipmentId) {
        ApUser user = AppThreadLocalUtil.getUser();
        if (user != null && user.getId() != null && user.getId() > 0) {
            return user.getId();
        }
        return equipmentId != null && equipmentId > 0 ? equipmentId : null;
    }
}
