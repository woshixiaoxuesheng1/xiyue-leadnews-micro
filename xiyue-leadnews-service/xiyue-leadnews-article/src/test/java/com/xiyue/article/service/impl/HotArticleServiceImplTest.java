package com.xiyue.article.service.impl;

import com.xiyue.apis.wemedia.IWemediaClient;
import com.xiyue.article.ArticleApplication;
import com.xiyue.model.common.dtos.ResponseResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.util.ArrayList;

import static org.mockito.Mockito.when;


@SpringBootTest(classes = ArticleApplication.class)
class HotArticleServiceImplTest {

    @Autowired
    private HotArticleServiceImpl hotArticleService;

    /**
     * 打桩自媒体频道接口，避免测试依赖 leadnews-wemedia 服务实例在线
     */
    @MockBean
    private IWemediaClient wemediaClient;

    @BeforeEach
    void mockChannels() {
        when(wemediaClient.getChannels()).thenReturn(ResponseResult.okResult(new ArrayList<>()));
    }

    @Test
    void computeHotArticle() {
        hotArticleService.computeHotArticle();
    }
}
