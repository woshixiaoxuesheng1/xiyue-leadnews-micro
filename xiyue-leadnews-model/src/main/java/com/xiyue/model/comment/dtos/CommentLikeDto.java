package com.xiyue.model.comment.dtos;

import lombok.Data;

import java.io.Serializable;

/**
 * 评论 / 评论回复 点赞参数
 *
 * @author xiyue
 */
@Data
public class CommentLikeDto implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 评论id（评论点赞时必填）
     */
    private Long commentId;

    /**
     * 回复id（回复点赞时必填）
     */
    private Long commentRepayId;

    /**
     * 0 点赞 1 取消点赞
     */
    private Short operation;
}
