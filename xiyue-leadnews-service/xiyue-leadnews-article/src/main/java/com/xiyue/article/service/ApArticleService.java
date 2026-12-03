package com.xiyue.article.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xiyue.model.article.dtos.ArticleDto;
import com.xiyue.model.article.dtos.ArticleHomeDto;
import com.xiyue.model.article.dtos.ArticleInfoDto;
import com.xiyue.model.article.pojos.ApArticle;
import com.xiyue.model.common.dtos.ResponseResult;

public interface ApArticleService extends IService<ApArticle> {

    /**
     * 根据参数加载文章列表
     * @param loadtype 1为加载更多  2为加载最新
     * @param dto
     * @return
     */
    ResponseResult load(Short loadtype, ArticleHomeDto dto);

    /**
     * 加载文章列表
     * @param dto
     * @param type  1 加载更多   2 加载最新
     * @param firstPage  true  是首页  false 非首页
     * @return
     */
    public ResponseResult loadFirst(ArticleHomeDto dto,Short type,boolean firstPage);
    /**
     * 保存app端相关文章
     * @param dto
     * @return
     */
    public ResponseResult saveArticle(ArticleDto dto);

    /**
     * 加载文章详情 数据回显(是否点赞收藏)
     * @param dto
     * @return
     */
    public ResponseResult loadArticleBehavior(ArticleInfoDto dto);

    /**
     * 加载文章详情（标题、作者、内容、计数、当前用户行为关系）
     * @param dto
     * @return
     */
    public ResponseResult loadArticleInfo(ArticleInfoDto dto);
}