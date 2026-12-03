package com.xiyue.model.comment.dtos;

import lombok.Data;

import java.io.Serializable;

/**
 * 评论 / 评论回复 列表查询参数
 *
 * @author xiyue
 */
@Data
public class CommentLoadDto implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 文章id（查询评论列表时必填）
     */
    private Long articleId;

    /**
     * 评论id（查询回复列表时必填）
     */
    private Long commentId;

    /**
     * 页码，从 1 开始
     */
    private Integer pageNum = 1;

    /**
     * 每页条数
     */
    private Integer pageSize = 10;

    /**
     * 点赞数游标（兼容 weex 端旧协议：只返回 likes 小于该值的评论）
     */
    private Integer minLikes;
}
