package com.xiyue.model.comment.vos;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 「我的评论」列表项
 *
 * @author xiyue
 */
@Data
public class CommentMineVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    /**
     * 评论所在文章 id。
     * <p>
     * 文章 id 是雪花算法生成的 19 位数字（如 2124200000000004247），超出 JS 的
     * Number.MAX_SAFE_INTEGER，直接用数字下发给前端会被四舍五入成错误的 id，
     * 导致点评论跳转到不存在的文章，所以这里用 String 承载。
     */
    private String articleId;

    /**
     * 评论所在文章标题
     */
    private String articleTitle;

    private String content;

    private Integer likes;

    private Integer reply;

    private Date createdTime;
}
