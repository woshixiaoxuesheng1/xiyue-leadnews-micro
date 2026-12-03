package com.xiyue.search.listener;

import com.alibaba.fastjson.JSON;
import com.xiyue.model.common.constants.ArticleConstants;
import com.xiyue.model.search.vos.SearchArticleVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.common.internals.Topic;
import org.elasticsearch.action.index.IndexRequest;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.common.xcontent.XContentType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@Slf4j
public class SyncArticleListener {

    @Autowired
    private RestHighLevelClient restHighLevelClient;

    /**
     * 接收消息 并保存索引数据
     * */
    @KafkaListener(topics = ArticleConstants.ARTICLE_ES_SYNC_TOPIC)
    public void onMessage(String message){
        if (!StringUtils.isEmpty(message)){
            log.info("Received message: {}", message);

            // 将JSON字符串转换为SearchArticleVo对象
            SearchArticleVo searchArticleVo = JSON.parseObject(message, SearchArticleVo.class);
            // 创建IndexRequest对象
            IndexRequest indexRequest = new IndexRequest("qpp_info_article");
            // 设置文档ID
            indexRequest.id(searchArticleVo.getId().toString());
            // 设置文档内容
            indexRequest.source(JSON.toJSONString(searchArticleVo), XContentType.JSON);
            try{
                // 将文档写入Elasticsearch
                restHighLevelClient.index(indexRequest, RequestOptions.DEFAULT);
            } catch (Exception e) {
                e.printStackTrace();
                log.error("Failed to sync article to Elasticsearch", e);

            }
        }
    }
}
