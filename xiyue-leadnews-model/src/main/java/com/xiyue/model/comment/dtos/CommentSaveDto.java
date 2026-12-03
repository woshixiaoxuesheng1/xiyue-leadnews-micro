package com.xiyue.model.comment.dtos;

import lombok.Data;

import java.io.Serializable;

/**
 * 发表评论 / 发表回复 参数
 *
 * @author xiyue
 */
@Data
public class CommentSaveDto implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 文章id（发表评论时必填）
     */
    private Long articleId;

    /**
     * 评论id（发表回复时必填）
     */
    private Long commentId;

    /**
     * 父回复id（二级回复可选）
     */
    private Long parentId;

    /**
     * 内容
     */
    private String content;
}
