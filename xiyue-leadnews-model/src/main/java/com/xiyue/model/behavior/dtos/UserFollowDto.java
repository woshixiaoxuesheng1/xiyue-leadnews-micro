package com.xiyue.model.behavior.dtos;

import lombok.Data;

import java.io.Serializable;

/**
 * 用户关注 / 取关作者参数
 *
 * @author xiyue
 */
@Data
public class UserFollowDto implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 被关注的作者id
     */
    private Integer authorId;

    /**
     * 0 关注 1 取消关注
     */
    private Short operation;

    /**
     * 触发关注的文章id（用于回写关系缓存，可为空）
     */
    private Long articleId;
}
