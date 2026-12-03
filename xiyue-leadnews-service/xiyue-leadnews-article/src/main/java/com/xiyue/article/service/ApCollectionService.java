package com.xiyue.article.service;

import com.xiyue.model.article.dtos.CollectionBehaviorDto;
import com.xiyue.model.common.dtos.ResponseResult;

public interface ApCollectionService {

    /**
     * 收藏
     * @param dto
     * @return
     */
    public ResponseResult collection(CollectionBehaviorDto dto);
}
