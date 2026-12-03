package com.xiyue.model.comment.pojos;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 文章评论
 *
 * @author xiyue
 */
@Data
@TableName("ap_comment")
public class ApComment implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 文章id
     */
    @TableField("article_id")
    private Long articleId;

    /**
     * 评论人id
     */
    @TableField("author_id")
    private Integer authorId;

    /**
     * 评论人昵称
     */
    @TableField("author_name")
    private String authorName;

    /**
     * 评论内容
     */
    private String content;

    /**
     * 点赞数
     */
    private Integer likes;

    /**
     * 回复数
     */
    private Integer reply;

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
