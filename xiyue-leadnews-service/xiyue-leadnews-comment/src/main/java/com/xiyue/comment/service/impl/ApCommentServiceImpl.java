package com.xiyue.comment.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiyue.apis.user.IUserClient;
import com.xiyue.comment.mapper.ApCommentLikeMapper;
import com.xiyue.comment.mapper.ApCommentMapper;
import com.xiyue.comment.service.ApCommentService;
import com.xiyue.model.comment.dtos.CommentLikeDto;
import com.xiyue.model.comment.dtos.CommentLoadDto;
import com.xiyue.model.comment.dtos.CommentSaveDto;
import com.xiyue.model.comment.pojos.ApComment;
import com.xiyue.model.comment.pojos.ApCommentLike;
import com.xiyue.model.comment.vos.CommentMineVo;
import com.xiyue.model.common.dtos.PageDto;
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
 * 文章评论实现
 *
 * @author xiyue
 */
@Service
@Slf4j
public class ApCommentServiceImpl implements ApCommentService {

    private static final int MAX_CONTENT_LENGTH = 500;
    private static final int MAX_PAGE_SIZE = 50;

    /** 评论点赞目标类型 */
    private static final short TARGET_COMMENT = 0;

    @Autowired
    private ApCommentMapper apCommentMapper;

    @Autowired
    private ApCommentLikeMapper apCommentLikeMapper;

    @Autowired
    private IUserClient userClient;

    @Override
    public ResponseResult load(CommentLoadDto dto) {
        if (dto == null || dto.getArticleId() == null) {
            return ResponseResult.errorResult(AppHttpCodeEnum.PARAM_INVALID, "文章id不能为空");
        }
        int pageNum = dto.getPageNum() == null || dto.getPageNum() < 1 ? 1 : dto.getPageNum();
        int pageSize = dto.getPageSize() == null || dto.getPageSize() < 1 ? 10 : Math.min(dto.getPageSize(), MAX_PAGE_SIZE);

        LambdaQueryWrapper<ApComment> wrapper = new LambdaQueryWrapper<ApComment>()
                .eq(ApComment::getArticleId, dto.getArticleId())
                .eq(ApComment::getIsDisplay, 1);
        // 兼容 weex 端旧协议：按点赞数游标翻页
        if (dto.getMinLikes() != null) {
            wrapper.lt(ApComment::getLikes, dto.getMinLikes());
            wrapper.orderByDesc(ApComment::getLikes);
        } else {
            wrapper.orderByDesc(ApComment::getCreatedTime);
        }
        wrapper.orderByDesc(ApComment::getId);

        Page<ApComment> page = apCommentMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        fillOperation(page.getRecords(), TARGET_COMMENT);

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
        if (dto == null || dto.getArticleId() == null || StringUtils.isBlank(dto.getContent())) {
            return ResponseResult.errorResult(AppHttpCodeEnum.PARAM_INVALID, "文章id与评论内容不能为空");
        }
        String content = dto.getContent().trim();
        if (content.length() > MAX_CONTENT_LENGTH) {
            return ResponseResult.errorResult(AppHttpCodeEnum.PARAM_INVALID, "评论内容不能超过" + MAX_CONTENT_LENGTH + "字");
        }
        ApUser user = AppThreadLocalUtil.getUser();
        if (user == null || user.getId() == null || user.getId() <= 0) {
            return ResponseResult.errorResult(AppHttpCodeEnum.NEED_LOGIN);
        }

        Date now = new Date();
        ApComment comment = new ApComment();
        comment.setArticleId(dto.getArticleId());
        comment.setAuthorId(user.getId());
        comment.setAuthorName(queryAuthorName(user.getId()));
        comment.setContent(content);
        comment.setLikes(0);
        comment.setReply(0);
        comment.setIsDisplay(1);
        comment.setCreatedTime(now);
        comment.setUpdatedTime(now);
        apCommentMapper.insert(comment);

        // 文章评论数 +1
        apCommentMapper.updateArticleCommentCount(dto.getArticleId(), 1);
        log.info("用户{}评论了文章{}，评论id={}", user.getId(), dto.getArticleId(), comment.getId());

        Map<String, Object> data = new HashMap<>(2);
        data.put("id", comment.getId());
        data.put("createdTime", comment.getCreatedTime());
        return ResponseResult.okResult(data);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResponseResult like(CommentLikeDto dto) {
        if (dto == null || dto.getCommentId() == null || dto.getOperation() == null
                || (dto.getOperation() != 0 && dto.getOperation() != 1)) {
            return ResponseResult.errorResult(AppHttpCodeEnum.PARAM_INVALID);
        }
        ApUser user = AppThreadLocalUtil.getUser();
        if (user == null || user.getId() == null || user.getId() <= 0) {
            return ResponseResult.errorResult(AppHttpCodeEnum.NEED_LOGIN);
        }
        ApComment comment = apCommentMapper.selectById(dto.getCommentId());
        if (comment == null) {
            return ResponseResult.errorResult(AppHttpCodeEnum.DATA_NOT_EXIST, "评论不存在");
        }

        LambdaQueryWrapper<ApCommentLike> wrapper = new LambdaQueryWrapper<ApCommentLike>()
                .eq(ApCommentLike::getUserId, user.getId())
                .eq(ApCommentLike::getTargetId, dto.getCommentId())
                .eq(ApCommentLike::getTargetType, TARGET_COMMENT);
        ApCommentLike exist = apCommentLikeMapper.selectOne(wrapper);

        int delta = 0;
        if (dto.getOperation() == 0) {
            if (exist != null) {
                return ResponseResult.errorResult(AppHttpCodeEnum.PARAM_INVALID, "已点赞");
            }
            ApCommentLike like = new ApCommentLike();
            like.setUserId(user.getId());
            like.setTargetId(dto.getCommentId());
            like.setTargetType(TARGET_COMMENT);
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
        apCommentMapper.updateLikes(dto.getCommentId(), delta);

        Map<String, Object> data = new HashMap<>(2);
        data.put("likes", Math.max(comment.getLikes() == null ? 0 : comment.getLikes() + delta, 0));
        data.put("operation", dto.getOperation());
        return ResponseResult.okResult(data);
    }

    /**
     * 批量填充当前用户点赞状态：0 已点赞，1 未点赞
     */
    private void fillOperation(List<ApComment> records, short targetType) {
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
                .eq(ApCommentLike::getTargetType, targetType)
                .in(ApCommentLike::getTargetId, ids));
        Set<Long> likedIds = new HashSet<>();
        likes.forEach(l -> likedIds.add(l.getTargetId()));
        records.forEach(r -> r.setOperation(likedIds.contains(r.getId()) ? (short) 0 : (short) 1));
    }

    /**
     * 查询评论人昵称，服务不可用时降级
     */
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

    @Override
    public ResponseResult mine(PageDto dto) {
        ApUser user = AppThreadLocalUtil.getUser();
        if (user == null || user.getId() == null || user.getId() <= 0) {
            return ResponseResult.errorResult(AppHttpCodeEnum.NEED_LOGIN);
        }
        int pageNum = dto == null || dto.getPageNum() == null || dto.getPageNum() < 1 ? 1 : dto.getPageNum();
        int pageSize = dto == null || dto.getPageSize() == null || dto.getPageSize() < 1
                ? 10 : Math.min(dto.getPageSize(), MAX_PAGE_SIZE);

        Page<CommentMineVo> page = apCommentMapper.listByAuthor(
                new Page<>(pageNum, pageSize), user.getId());

        Map<String, Object> data = new HashMap<>(4);
        data.put("total", page.getTotal());
        data.put("pageNum", pageNum);
        data.put("pageSize", pageSize);
        data.put("list", page.getRecords());
        return ResponseResult.okResult(data);
    }
}
