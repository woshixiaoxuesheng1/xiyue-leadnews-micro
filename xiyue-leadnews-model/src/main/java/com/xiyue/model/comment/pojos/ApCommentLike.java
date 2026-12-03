package com.xiyue.model.comment.pojos;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 评论/回复点赞关系
 *
 * @author xiyue
 */
@Data
@TableName("ap_comment_like")
public class ApCommentLike implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("user_id")
    private Integer userId;

    /**
     * 评论或回复id
     */
    @TableField("target_id")
    private Long targetId;

    /**
     * 0 评论 1 回复
     */
    @TableField("target_type")
    private Short targetType;

    @TableField("created_time")
    private Date createdTime;
}
