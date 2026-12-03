package com.xiyue.model.user.pojos;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 用户粉丝关系（ap_user_fan）
 *
 * @author xiyue
 */
@Data
@TableName("ap_user_fan")
public class ApUserFan implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * 作者id
     */
    @TableField("user_id")
    private Integer userId;

    /**
     * 粉丝id
     */
    @TableField("fans_id")
    private Integer fansId;

    @TableField("fans_name")
    private String fansName;

    private Short level;

    @TableField("created_time")
    private Date createdTime;

    @TableField("is_display")
    private Short isDisplay;

    @TableField("is_shield_letter")
    private Short isShieldLetter;

    @TableField("is_shield_comment")
    private Short isShieldComment;
}
