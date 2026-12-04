package com.xiyue.comment.service;

import com.xiyue.model.comment.dtos.CommentLikeDto;
import com.xiyue.model.comment.dtos.CommentLoadDto;
import com.xiyue.model.comment.dtos.CommentSaveDto;
import com.xiyue.model.common.dtos.PageDto;
import com.xiyue.model.common.dtos.ResponseResult;

/**
 * 文章评论
 *
 * @author xiyue
 */
public interface ApCommentService {

    /**
     * 分页查询文章评论
     */
    ResponseResult load(CommentLoadDto dto);

    /**
     * 发表评论
     */
    ResponseResult save(CommentSaveDto dto);

    /**
     * 评论点赞 / 取消点赞
     */
    ResponseResult like(CommentLikeDto dto);

    /**
     * 我的评论（分页）
     *
     * @param dto 分页参数，可空
     */
    ResponseResult mine(PageDto dto);
}
