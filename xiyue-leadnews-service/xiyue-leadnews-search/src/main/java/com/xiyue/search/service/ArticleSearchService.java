package com.xiyue.search.service;

import com.xiyue.model.search.dtos.UserSearchDto;
import com.xiyue.model.common.dtos.ResponseResult;

import java.io.IOException;

public interface ArticleSearchService {

    /**
     ES文章分页搜索

     */
    ResponseResult search(UserSearchDto userSearchDto) throws IOException;
}