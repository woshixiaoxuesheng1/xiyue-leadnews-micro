package com.xiyue.comment.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiyue.apis.user.IUserClient;
import com.xiyue.comment.mapper.ApCommentLikeMapper;
import com.xiyue.comment.mapper.ApCommentMapper;
import com.xiyue.comment.mapper.ApCommentRepayMapper;
import com.xiyue.comment.service.ApCommentRepayService;
import com.xiyue.model.comment.dtos.CommentLikeDto;
import com.xiyue.model.comment.dtos.CommentLoadDto;
import com.xiyue.model.comment.dtos.CommentSaveDto;
import com.xiyue.model.comment.pojos.ApComment;
import com.xiyue.model.comment.pojos.ApCommentLike;
import com.xiyue.model.comment.pojos.ApCommentRepay;
import com.xiyue.model.common.dtos.ResponseResult;
import com.xiyue.model.common.enums.AppHttpCodeEnum;
import com.xiyue.model.user.pojos.ApUser;
import com.xiyue.utils.common.thread.AppThreadLocalUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * 文章评论回复实现
 *
 * @author xiyue
 */
@Service
@Slf4j
public class ApCommentRepayServiceImpl implements ApCommentRepayService {

    private static final int MAX_CONTENT_LENGTH = 500;
    private static final int MAX_PAGE_SIZE = 50;

    /** 回复点赞目标类型 */
    private static final short TARGET_REPAY = 1;

    @Autowired
    private ApCommentRepayMapper apCommentRepayMapper;

    @Autowired
    private ApCommentMapper apCommentMapper;

    @Autowired
    private ApCommentLikeMapper apCommentLikeMapper;

    @Autowired
    private IUserClient userClient;

    @Override
    public ResponseResult load(CommentLoadDto dto) {
        if (dto == null || dto.getCommentId() == null) {
            return ResponseResult.errorResult(AppHttpCodeEnum.PARAM_INVALID, "评论id不能为空");
        }
        int pageNum = dto.getPageNum() == null || dto.getPageNum() < 1 ? 1 : dto.getPageNum();
        int pageSize = dto.getPageSize() == null || dto.getPageSize() < 1 ? 10 : Math.min(dto.getPageSize(), MAX_PAGE_SIZE);

        LambdaQueryWrapper<ApCommentRepay> wrapper = new LambdaQueryWrapper<ApCommentRepay>()
                .eq(ApCommentRepay::getCommentId, dto.getCommentId())
                .eq(ApCommentRepay::getIsDisplay, 1);
        if (dto.getMinLikes() != null) {
            wrapper.lt(ApCommentRepay::getLikes, dto.getMinLikes());
            wrapper.orderByDesc(ApCommentRepay::getLikes);
        } else {
            wrapper.orderByAsc(ApCommentRepay::getCreatedTime);
        }
        wrapper.orderByAsc(ApCommentRepay::getId);

        Page<ApCommentRepay> page = apCommentRepayMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        fillOperation(page.getRecords());

        Map<String, Object> data = new HashMap<>(4);
        data.put("total", page.getTotal());
        data.put("pageNum", pageNum);
        data.put("pageSize", pageSize);
        data.put("list", page.getRecords());
        return ResponseResult.okResult(data);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResponseResult save(CommentSaveDto dto) {
        if (dto == null || dto.getCommentId() == null || StringUtils.isBlank(dto.getContent())) {
            return ResponseResult.errorResult(AppHttpCodeEnum.PARAM_INVALID, "评论id与回复内容不能为空");
        }
        String content = dto.getContent().trim();
        if (content.length() > MAX_CONTENT_LENGTH) {
            return ResponseResult.errorResult(AppHttpCodeEnum.PARAM_INVALID, "回复内容不能超过" + MAX_CONTENT_LENGTH + "字");
        }
        ApUser user = AppThreadLocalUtil.getUser();
        if (user == null || user.getId() == null || user.getId() <= 0) {
            return ResponseResult.errorResult(AppHttpCodeEnum.NEED_LOGIN);
        }
        ApComment comment = apCommentMapper.selectById(dto.getCommentId());
        if (comment == null) {
            return ResponseResult.errorResult(AppHttpCodeEnum.DATA_NOT_EXIST, "评论不存在");
        }

        Date now = new Date();
        ApCommentRepay repay = new ApCommentRepay();
        repay.setCommentId(dto.getCommentId());
        repay.setParentId(dto.getParentId() == null ? 0L : dto.getParentId());
        repay.setAuthorId(user.getId());
        repay.setAuthorName(queryAuthorName(user.getId()));
        repay.setContent(content);
        repay.setLikes(0);
        repay.setIsDisplay(1);
        repay.setCreatedTime(now);
        repay.setUpdatedTime(now);
        apCommentRepayMapper.insert(repay);

        // 评论的回复数 +1
        apCommentRepayMapper.updateCommentReplyCount(dto.getCommentId(), 1);
        log.info("用户{}回复了评论{}，回复id={}", user.getId(), dto.getCommentId(), repay.getId());

        Map<String, Object> data = new HashMap<>(2);
        data.put("id", repay.getId());
        data.put("createdTime", repay.getCreatedTime());
        return ResponseResult.okResult(data);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResponseResult like(CommentLikeDto dto) {
        if (dto == null || dto.getCommentRepayId() == null || dto.getOperation() == null
                || (dto.getOperation() != 0 && dto.getOperation() != 1)) {
            return ResponseResult.errorResult(AppHttpCodeEnum.PARAM_INVALID);
        }
        ApUser user = AppThreadLocalUtil.getUser();
        if (user == null || user.getId() == null || user.getId() <= 0) {
            return ResponseResult.errorResult(AppHttpCodeEnum.NEED_LOGIN);
        }
        ApCommentRepay repay = apCommentRepayMapper.selectById(dto.getCommentRepayId());
        if (repay == null) {
            return ResponseResult.errorResult(AppHttpCodeEnum.DATA_NOT_EXIST, "回复不存在");
        }

        LambdaQueryWrapper<ApCommentLike> wrapper = new LambdaQueryWrapper<ApCommentLike>()
                .eq(ApCommentLike::getUserId, user.getId())
                .eq(ApCommentLike::getTargetId, dto.getCommentRepayId())
                .eq(ApCommentLike::getTargetType, TARGET_REPAY);
        ApCommentLike exist = apCommentLikeMapper.selectOne(wrapper);

        int delta;
        if (dto.getOperation() == 0) {
            if (exist != null) {
                return ResponseResult.errorResult(AppHttpCodeEnum.PARAM_INVALID, "已点赞");
            }
            ApCommentLike like = new ApCommentLike();
            like.setUserId(user.getId());
            like.setTargetId(dto.getCommentRepayId());
            like.setTargetType(TARGET_REPAY);
            like.setCreatedTime(new Date());
            apCommentLikeMapper.insert(like);
            delta = 1;
        } else {
            if (exist == null) {
                return ResponseResult.errorResult(AppHttpCodeEnum.PARAM_INVALID, "尚未点赞");
            }
            apCommentLikeMapper.deleteById(exist.getId());
            delta = -1;
        }
        apCommentRepayMapper.updateLikes(dto.getCommentRepayId(), delta);

        Map<String, Object> data = new HashMap<>(2);
        data.put("likes", Math.max(repay.getLikes() == null ? 0 : repay.getLikes() + delta, 0));
        data.put("operation", dto.getOperation());
        return ResponseResult.okResult(data);
    }

    private void fillOperation(List<ApCommentRepay> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        ApUser user = AppThreadLocalUtil.getUser();
        if (user == null) {
            records.forEach(r -> r.setOperation((short) 1));
            return;
        }
        List<Long> ids = new ArrayList<>(records.size());
        records.forEach(r -> ids.add(r.getId()));
        List<ApCommentLike> likes = apCommentLikeMapper.selectList(new LambdaQueryWrapper<ApCommentLike>()
                .eq(ApCommentLike::getUserId, user.getId())
                .eq(ApCommentLike::getTargetType, TARGET_REPAY)
                .in(ApCommentLike::getTargetId, ids));
        Set<Long> likedIds = new HashSet<>();
        likes.forEach(l -> likedIds.add(l.getTargetId()));
        records.forEach(r -> r.setOperation(likedIds.contains(r.getId()) ? (short) 0 : (short) 1));
    }

    private String queryAuthorName(Integer userId) {
        try {
            ResponseResult result = userClient.getUserById(userId);
            if (result != null && result.getCode() != null && result.getCode() == 200 && result.getData() != null) {
                Object data = result.getData();
                if (data instanceof Map) {
                    Object name = ((Map<?, ?>) data).get("name");
                    if (name != null && StringUtils.isNotBlank(name.toString())) {
                        return name.toString();
                    }
                }
            }
        } catch (Exception e) {
            log.warn("查询用户昵称失败，userId={}", userId, e);
        }
        return "用户" + userId;
    }
}
