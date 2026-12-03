package com.xiyue.apis.article.fallback;

import com.xiyue.apis.article.IArticleClient;
import com.xiyue.model.article.dtos.ArticleDto;
import com.xiyue.model.common.dtos.ResponseResult;
import com.xiyue.model.common.enums.AppHttpCodeEnum;
import org.springframework.stereotype.Component;

@Component
public class IArticleClientFallBack implements IArticleClient {
    @Override
    public ResponseResult saveArticle(ArticleDto dto) {
        return ResponseResult.errorResult(AppHttpCodeEnum.SERVER_ERROR,"获取数据失败");
    }
}
