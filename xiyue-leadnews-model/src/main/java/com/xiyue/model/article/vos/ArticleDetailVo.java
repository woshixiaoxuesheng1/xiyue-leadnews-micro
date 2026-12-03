package com.xiyue.model.article.vos;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * app 端文章详情（含内容与当前用户行为关系）
 *
 * @author xiyue
 */
@Data
public class ArticleDetailVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String title;

    private Long authorId;

    private String authorName;

    private Integer channelId;

    private String channelName;

    private Short layout;

    private String images;

    private Date publishTime;

    /**
     * 文章内容，格式 [{type:text|image, value:xxx}]
     */
    private List<Map<String, Object>> content;

    private Integer likes;

    private Integer collection;

    private Integer comment;

    private Integer views;

    /**
     * 当前用户行为关系：islike / isunlike / iscollection / isfollow / isforward / isshare
     */
    private Map<String, Boolean> relation;
}
