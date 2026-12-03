package com.xiyue.model.user.pojos;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 用户关注关系（ap_user_follow）
 *
 * @author xiyue
 */
@Data
@TableName("ap_user_follow")
public class ApUserFollow implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * 用户id
     */
    @TableField("user_id")
    private Integer userId;

    /**
     * 被关注作者id
     */
    @TableField("follow_id")
    private Integer followId;

    @TableField("follow_name")
    private String followName;

    /**
     * 亲密度
     */
    private Short level;

    /**
     * 是否提示 0否 1是
     */
    @TableField("is_notice")
    private Short isNotice;

    @TableField("created_time")
    private Date createdTime;
}
