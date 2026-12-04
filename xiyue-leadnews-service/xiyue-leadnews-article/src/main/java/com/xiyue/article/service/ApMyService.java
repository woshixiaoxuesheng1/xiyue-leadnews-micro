package com.xiyue.article.service;

import com.xiyue.model.common.dtos.PageDto;
import com.xiyue.model.common.dtos.ResponseResult;

/**
 * 「我的」相关查询：收藏、点赞、浏览历史
 *
 * @author xiyue
 */
public interface ApMyService {

    /**
     * 我的收藏（分页）
     */
    ResponseResult collections(PageDto dto);

    /**
     * 我点赞的文章（分页）
     */
    ResponseResult likes(PageDto dto);

    /**
     * 我的浏览历史（分页）
     */
    ResponseResult history(PageDto dto);
}
