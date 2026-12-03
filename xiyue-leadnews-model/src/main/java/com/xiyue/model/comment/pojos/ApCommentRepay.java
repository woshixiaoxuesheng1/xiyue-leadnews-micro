package com.xiyue.model.comment.pojos;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 文章评论回复
 *
 * @author xiyue
 */
@Data
@TableName("ap_comment_repay")
public class ApCommentRepay implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 所属评论id
     */
    @TableField("comment_id")
    private Long commentId;

    /**
     * 父回复id，0 表示一级回复
     */
    @TableField("parent_id")
    private Long parentId;

    /**
     * 回复人id
     */
    @TableField("author_id")
    private Integer authorId;

    /**
     * 回复人昵称
     */
    @TableField("author_name")
    private String authorName;

    /**
     * 回复内容
     */
    private String content;

    /**
     * 点赞数
     */
    private Integer likes;

    /**
     * 是否展示 1是 0否
     */
    @TableField("is_display")
    private Integer isDisplay;

    @TableField("created_time")
    private Date createdTime;

    @TableField("updated_time")
    private Date updatedTime;

    /**
     * 当前登录用户是否已点赞：0 已点赞，1 未点赞（非表字段）
     */
    @TableField(exist = false)
    private Short operation;
}
