package com.xiyue.comment.service;

import com.xiyue.model.comment.dtos.CommentLikeDto;
import com.xiyue.model.comment.dtos.CommentLoadDto;
import com.xiyue.model.comment.dtos.CommentSaveDto;
import com.xiyue.model.common.dtos.ResponseResult;

/**
 * 文章评论回复
 *
 * @author xiyue
 */
public interface ApCommentRepayService {

    /**
     * 分页查询某条评论的回复
     */
    ResponseResult load(CommentLoadDto dto);

    /**
     * 发表回复
     */
    ResponseResult save(CommentSaveDto dto);

    /**
     * 回复点赞 / 取消点赞
     */
    ResponseResult like(CommentLikeDto dto);
}
