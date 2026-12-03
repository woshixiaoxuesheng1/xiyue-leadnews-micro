package com.xiyue.model.behavior.dtos;

import lombok.Data;

import java.io.Serializable;

/**
 * 文章分享行为参数
 *
 * @author xiyue
 */
@Data
public class ShareBehaviorDto implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long articleId;

    /**
     * 分享类型 0 微信 1 朋友圈 2 QQ 3 微博 4 复制链接
     */
    private Short type;

    /**
     * 设备id（游客场景）
     */
    private Integer equipmentId;
}
