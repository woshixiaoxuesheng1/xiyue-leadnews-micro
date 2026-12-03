package com.xiyue.model.behavior.dtos;

import com.alibaba.fastjson.annotation.JSONField;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 文章展现行为上报参数（列表页批量上报）
 *
 * @author xiyue
 */
@Data
public class ShowBehaviorDto implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 设备id（游客场景）
     */
    @JSONField(name = "equipment_id")
    private Integer equipmentId;

    /**
     * 已展现的文章id集合
     */
    @JSONField(name = "article_ids")
    private List<ArticleId> articleIds;

    @Data
    public static class ArticleId implements Serializable {
        private Long id;
    }
}
