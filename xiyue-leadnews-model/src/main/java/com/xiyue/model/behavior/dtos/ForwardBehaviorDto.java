package com.xiyue.model.behavior.dtos;

import lombok.Data;

import java.io.Serializable;

/**
 * 文章转发行为参数
 *
 * @author xiyue
 */
@Data
public class ForwardBehaviorDto implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long articleId;

    /**
     * 设备id（游客场景）
     */
    private Integer equipmentId;
}
