package com.xiyue.model.user.vos;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 「关注 / 粉丝」列表项
 *
 * @author xiyue
 */
@Data
public class UserRelationVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 对方用户 id
     */
    private Integer id;

    private String name;

    private String image;

    /**
     * 关注 / 被关注时间
     */
    private Date createdTime;

    /**
     * 关注等级（0 普通）
     */
    private Short level;
}
