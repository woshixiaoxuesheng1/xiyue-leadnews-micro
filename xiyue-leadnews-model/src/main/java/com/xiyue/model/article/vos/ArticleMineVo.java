package com.xiyue.model.article.vos;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 「我的收藏 / 浏览历史」列表项
 * <p>
 * 文章基础信息来自 ap_article，actionTime 是行为发生（或最后更新）时间。
 *
 * @author xiyue
 */
@Data
public class ArticleMineVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String title;

    private String images;

    private Short layout;

    private String authorName;

    private Long authorId;

    private Date publishTime;

    /**
     * 收藏 / 阅读时间
     */
    private Date actionTime;
}
