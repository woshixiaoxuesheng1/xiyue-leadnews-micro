package com.xiyue.article.job;

import com.xiyue.article.service.HotArticleService;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class computeHotArticleJob {
    @Autowired
    private HotArticleService hotArticleService;

    /**
     *  每天凌晨2点执行热点文章计算调度任务
     * */
    @XxlJob("ComputeHotArticleJob")
    public ReturnT<String> execute(String param){
        log.info("热点文章分值计算调度任务开始——————————");
        hotArticleService.computeHotArticle();
        log.info("热点文章分值计算调度任务结束——————————");
        return ReturnT.SUCCESS;
    }
}
