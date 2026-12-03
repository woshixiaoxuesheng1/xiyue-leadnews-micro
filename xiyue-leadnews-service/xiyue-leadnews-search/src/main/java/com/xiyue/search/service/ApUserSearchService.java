package com.xiyue.search.service;

import com.xiyue.model.common.dtos.ResponseResult;
import com.xiyue.model.search.dtos.HistorySearchDto;

public interface ApUserSearchService {

    /**
     * 保存用户搜索历史记录
     * @param keyword
     * @param userId
     */
    public void insert(String keyword,Integer userId);


    /**
     查询搜索历史
     @return
     */
    ResponseResult findUserSearch();

    /**
     * 删除用户搜索历史
     * @param dto
     * @return
     */
    ResponseResult delUserSearch(HistorySearchDto dto);
}