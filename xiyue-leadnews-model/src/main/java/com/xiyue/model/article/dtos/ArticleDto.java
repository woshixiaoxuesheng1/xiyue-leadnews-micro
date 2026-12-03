package com.xiyue.model.article.dtos;

import com.xiyue.model.article.pojos.ApArticle;
import lombok.Data;

@Data
public class ArticleDto extends ApArticle {
    /**
     * 文章内容
     * */
    private String content;
}
