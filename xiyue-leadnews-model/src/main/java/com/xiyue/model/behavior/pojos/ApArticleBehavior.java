package com.xiyue.model.behavior.pojos;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * app 端文章行为明细
 *
 * @author xiyue
 */
@Data
@TableName("ap_article_behavior")
public class ApArticleBehavior implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 点赞 */
    public static final short TYPE_LIKE = 1;
    /** 不喜欢 */
    public static final short TYPE_UNLIKE = 2;
    /** 收藏 */
    public static final short TYPE_COLLECTION = 3;
    /** 阅读 */
    public static final short TYPE_READ = 4;
    /** 展现 */
    public static final short TYPE_SHOW = 5;
    /** 转发 */
    public static final short TYPE_FORWARD = 6;
    /** 分享 */
    public static final short TYPE_SHARE = 7;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("user_id")
    private Integer userId;

    @TableField("article_id")
    private Long articleId;

    /**
     * 行为类型 1点赞 2不喜欢 3收藏 4阅读 5展现 6转发 7分享
     */
    @TableField("behavior_type")
    private Short behaviorType;

    /**
     * 0 添加 1 取消
     */
    private Short operation;

    /**
     * 累计次数（阅读、展现用）
     */
    @TableField("count")
    private Integer count;

    @TableField("created_time")
    private Date createdTime;

    @TableField("updated_time")
    private Date updatedTime;
}
