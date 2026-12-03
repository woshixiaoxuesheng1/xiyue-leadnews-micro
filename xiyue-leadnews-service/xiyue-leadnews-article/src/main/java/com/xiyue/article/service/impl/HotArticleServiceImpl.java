package com.xiyue.article.service.impl;

import com.alibaba.fastjson.JSON;
import com.xiyue.apis.wemedia.IWemediaClient;
import com.xiyue.article.mapper.ApArticleMapper;
import com.xiyue.article.service.HotArticleService;
import com.xiyue.common.redis.CacheService;
import com.xiyue.model.article.pojos.ApArticle;
import com.xiyue.model.article.vos.HotArticleVo;
import com.xiyue.model.common.constants.ArticleConstants;
import com.xiyue.model.common.dtos.ResponseResult;
import com.xiyue.model.wemedia.pojos.WmChannel;
import lombok.extern.slf4j.Slf4j;
import org.joda.time.DateTime;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
@Transactional
public class HotArticleServiceImpl implements HotArticleService {

    @Autowired
    private ApArticleMapper apArticleMapper;
    /**
     * 查找前五天内的热点文章
     * */
    @Override
    public void computeHotArticle() {
        Date dateParam = DateTime.now().minusDays(5).toDate();
        /**
         * 前五天内所有文章列表
         * */
        List<ApArticle> apArticleList = apArticleMapper.findArticleListByLast5Days(dateParam);

        /**
         * 为每篇文章计算分值后的所有文章列表
         * */
        List<HotArticleVo> hotArticleVoList = computeHotArticleScore(apArticleList);

        //为每个频道缓存30条分值较高的文章
        cacheTagToRedis(hotArticleVoList);

    }
    @Autowired
    private IWemediaClient IwemediaClient;
    @Autowired
    private CacheService cacheService;
    /**
     * 为每个频道缓存30条分值较高的文章
     * @param hotArticleVoList 热文章列表
     * */
    private void cacheTagToRedis(List<HotArticleVo> hotArticleVoList) {
        // 获取频道
        ResponseResult responseResult = IwemediaClient.getChannels();
        if (responseResult.getCode().equals(200)){
            // 获取所有频道
            List<WmChannel> wmChannelList = JSON.parseArray(JSON.toJSONString(responseResult.getData()), WmChannel.class);
            // 检索每个频道的文章
            if (wmChannelList != null && !wmChannelList.isEmpty()){
                for (WmChannel wmChannel : wmChannelList) {
                    // stream流过滤出对应频道ID的文章  collect(Collectors.toList())收集结果为列表
                    /**
                     * 对应频道ID下的所有文章
                     * */
                    List<HotArticleVo> hotArticleVos = hotArticleVoList.stream().filter(x->wmChannel.getId().equals(x.getChannelId())).collect(Collectors.toList());
                    sortAndCache(hotArticleVos, ArticleConstants.HOT_ARTICLE_FIRST_PAGE + wmChannel.getId());
                }
            }
        }

        // 推荐页热点文章
        sortAndCache(hotArticleVoList, ArticleConstants.HOT_ARTICLE_FIRST_PAGE + ArticleConstants.DEFAULT_TAG);
    }

    /**
     * 排序并缓存热点文章
     * */
    private void sortAndCache(List<HotArticleVo> hotArticleVos, String key) {
        // 按分值降序排序，最多取前30条（文章不足30条时按实际数量取，避免 subList 越界）
        List<HotArticleVo> topArticleVos = hotArticleVos.stream()
                .sorted(Comparator.comparing(HotArticleVo::getScore).reversed())
                .limit(30)
                .collect(Collectors.toList());
        if (topArticleVos.isEmpty()) {
            log.warn("频道 {} 近5天无文章，保留原缓存", key);
            return;
        }
        // 缓存文章列表
        cacheService.set(key,JSON.toJSONString(topArticleVos));
    }

    // 计算文章分值
    private List<HotArticleVo> computeHotArticleScore(List<ApArticle> apArticleList) {
        List<HotArticleVo> hotArticleVoList = new ArrayList<>();
        if (apArticleList != null && !apArticleList.isEmpty()){
            // 遍历文章列表为每个文章进行赋值
            for (ApArticle apArticle : apArticleList) {
                HotArticleVo hotArticleVo = new HotArticleVo();
                BeanUtils.copyProperties(apArticle,hotArticleVo);
                // 计算文章分值
                Integer score = computeScore(apArticle);
                hotArticleVo.setScore(score);
                hotArticleVoList.add(hotArticleVo);
            }
        }

        return hotArticleVoList;
    }
    // 计算每个文章的分值
    private Integer computeScore(ApArticle apArticle) {
        int score = 0;
        if (apArticle.getLikes() != null){
            score += apArticle.getLikes() * ArticleConstants.HOT_ARTICLE_LIKE_WEIGHT;
        }
        if (apArticle.getViews() != null){
            score += apArticle.getViews();
        }
        if (apArticle.getCollection() != null){
            score += apArticle.getCollection() * ArticleConstants.HOT_ARTICLE_COLLECTION_WEIGHT;
        }
        if (apArticle.getComment() != null){
            score += apArticle.getComment() * ArticleConstants.HOT_ARTICLE_COMMENT_WEIGHT;
        }
        return score;
    }
}
