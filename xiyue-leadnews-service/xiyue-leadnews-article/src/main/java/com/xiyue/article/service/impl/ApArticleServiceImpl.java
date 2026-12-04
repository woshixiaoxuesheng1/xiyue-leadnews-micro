package com.xiyue.article.service.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.TypeReference;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiyue.article.mapper.ApArticleBehaviorMapper;
import com.xiyue.article.mapper.ApArticleConfigMapper;
import com.xiyue.article.mapper.ApArticleContentMapper;
import com.xiyue.article.mapper.ApArticleMapper;
import com.xiyue.article.service.ApArticleService;
import com.xiyue.article.service.ArticleFreemarkerService;
import com.xiyue.apis.user.IUserClient;
import com.xiyue.common.redis.CacheService;
import com.xiyue.model.article.dtos.ArticleDto;
import com.xiyue.model.article.dtos.ArticleInfoDto;
import com.xiyue.model.article.pojos.ApArticleConfig;
import com.xiyue.model.article.pojos.ApArticleContent;
import com.xiyue.model.article.vos.ArticleDetailVo;
import com.xiyue.model.article.vos.HotArticleVo;
import com.xiyue.model.behavior.pojos.ApArticleBehavior;
import com.xiyue.model.common.constants.ArticleConstants;
import com.xiyue.model.article.dtos.ArticleHomeDto;

import com.xiyue.model.article.pojos.ApArticle;
import com.xiyue.model.common.dtos.ResponseResult;
import com.xiyue.model.common.enums.AppHttpCodeEnum;
import com.xiyue.model.user.pojos.ApUser;
import com.xiyue.utils.common.thread.AppThreadLocalUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


@Service
@Transactional
@Slf4j
public class ApArticleServiceImpl  extends ServiceImpl<ApArticleMapper, ApArticle> implements ApArticleService {

    // 单页最大加载的数字
    private final static short MAX_PAGE_SIZE = 50;

    @Autowired
    private ApArticleMapper apArticleMapper;

    @Autowired
    private ApArticleContentMapper apArticleContentMapper;

    @Autowired
    private ApArticleConfigMapper apArticleConfigMapper;
    @Autowired
    private CacheService cacheService;

    @Autowired
    private ApArticleBehaviorMapper behaviorMapper;

    @Autowired
    private IUserClient userClient;


    /**
     * 根据参数加载文章列表
     *
     * @param loadtype 1为加载更多 上滑 2为加载最新 下滑
     * @param dto
     * @return
     */
    @Override
    public ResponseResult load(Short loadtype, ArticleHomeDto dto) {
        //1.校验参数
        Integer size = dto.getSize();
        if (size == null || size == 0) {
            size = 10;
        }
        size = Math.min(size, MAX_PAGE_SIZE);
        dto.setSize(size);

        //类型参数检验 当loadtype既不是1也不是2时，设置为1 加载更多
        if (!loadtype.equals(ArticleConstants.LOADTYPE_LOAD_MORE) && !loadtype.equals(ArticleConstants.LOADTYPE_LOAD_NEW)) {
            loadtype = ArticleConstants.LOADTYPE_LOAD_MORE;
        }
        //文章频道校验 当tag为空时，设置为默认值 DEFAULT_TAG 首页
        if (StringUtils.isEmpty(dto.getTag())) {
            dto.setTag(ArticleConstants.DEFAULT_TAG);
        }

        //时间校验 当maxBehotTime或minBehotTime为空时，设置为当前时间
        if (dto.getMaxBehotTime() == null) dto.setMaxBehotTime(new Date());
        if (dto.getMinBehotTime() == null) dto.setMinBehotTime(new Date());
        //2.查询数据
        List<ApArticle> apArticles = apArticleMapper.loadArticleList(dto, loadtype);

        //3.结果封装
        return ResponseResult.okResult(apArticles);
    }

    /**
     * 加载标签首页
     * @param dto
     * @param type      1 加载更多   2 加载最新
     * @param firstPage true  是首页  false 非首页
     * @return
     */
    @Override
    public ResponseResult loadFirst(ArticleHomeDto dto, Short type, boolean firstPage) {
        // 频道为空时按默认频道取热点，避免缓存 key 拼成 null
        if (dto != null && StringUtils.isEmpty(dto.getTag())) {
            dto.setTag(ArticleConstants.DEFAULT_TAG);
        }
        int size = dto.getSize() == null || dto.getSize() <= 0 ? 10 : dto.getSize();

        // 如果是第一页 加载热点文章
        if (firstPage){
            // 取出缓存中的热点文章 类型为String
            String jsonStr = cacheService.get(ArticleConstants.HOT_ARTICLE_FIRST_PAGE + dto.getTag());
            // isNotBlank 如果内容为空格也返回false isNotEmpty 判断是否为空仅检查是否为null或长度是否为0
            if (StringUtils.isNotBlank(jsonStr)){
                // 将String类型转换为List<HotArticleVo>
                List<HotArticleVo> hotArticleVoList = JSON.parseArray(jsonStr, HotArticleVo.class);
                // 判断hotArticleVoList是否为空
                if (hotArticleVoList != null && !hotArticleVoList.isEmpty()){
                    if (hotArticleVoList.size() >= size) {
                        return ResponseResult.okResult(hotArticleVoList.subList(0, size));
                    }
                    // 热点缓存不足一页时继续向下补齐，否则首屏只会渲染出缓存里的这几篇
                    List<Object> result = new ArrayList<>(hotArticleVoList);
                    Date minTime = null;
                    for (HotArticleVo vo : hotArticleVoList) {
                        if (vo.getPublishTime() != null && (minTime == null || vo.getPublishTime().before(minTime))) {
                            minTime = vo.getPublishTime();
                        }
                    }
                    if (minTime != null) {
                        ArticleHomeDto moreDto = new ArticleHomeDto();
                        moreDto.setTag(dto.getTag());
                        moreDto.setSize(size - hotArticleVoList.size());
                        moreDto.setMinBehotTime(minTime);
                        moreDto.setMaxBehotTime(new Date());
                        List<ApArticle> rest = apArticleMapper.loadArticleList(moreDto, ArticleConstants.LOADTYPE_LOAD_MORE);
                        if (rest != null && !rest.isEmpty()) {
                            result.addAll(rest);
                        }
                    }
                    return ResponseResult.okResult(result);
                }
            }
        }
        return load(type, dto);
    }

    @Autowired
    private ArticleFreemarkerService articleFreemarkerService;
    /**
     * 保存app端相关文章
     *
     * @param dto
     * @return
     */
    @Override
    public ResponseResult saveArticle(ArticleDto dto) {
        // 判断文章是否为空
        if (dto == null) {
            return ResponseResult.errorResult(AppHttpCodeEnum.PARAM_INVALID);
        }
        ApArticle apArticle = new ApArticle();
        BeanUtils.copyProperties(dto, apArticle);
        // 判断是否存在id
        if (dto.getId() == null) {
            // 不存在文章id，表示新增

            // 保存文章
            save(apArticle);

            // 保存配置
            ApArticleConfig apArticleconfig = new ApArticleConfig(apArticle.getId());
            apArticleConfigMapper.insert(apArticleconfig);

            // 保存文章内容
            ApArticleContent apArticleContent = new ApArticleContent();
            apArticleContent.setArticleId(apArticle.getId());
            apArticleContent.setContent(dto.getContent());
            apArticleContentMapper.insert(apArticleContent);
        }else{
            // 存在文章id，表示修改
            updateById(apArticle);

            // 修改文章内容
            ApArticleContent apArticleContent = apArticleContentMapper.selectById(apArticle.getId());
            apArticleContent.setContent(dto.getContent());
            apArticleContentMapper.updateById(apArticleContent);
        }
        // 异步调用 生成静态文件上传到minio中 不需要等待返回值
        articleFreemarkerService.buildArticleToMinIO(apArticle, dto.getContent());

        return ResponseResult.okResult(apArticle.getId());
    }

    /**
     * 加载文章喜好详情 数据回显
     * @param dto
     * @return
     */
    @Override
    public ResponseResult loadArticleBehavior(ArticleInfoDto dto) {
        if (dto == null || dto.getArticleId() == null) {
            return ResponseResult.errorResult(AppHttpCodeEnum.PARAM_INVALID);
        }
        ApArticle article = getById(dto.getArticleId());
        Integer authorId = dto.getAuthorId() != null ? dto.getAuthorId()
                : (article != null && article.getAuthorId() != null ? article.getAuthorId().intValue() : null);
        return ResponseResult.okResult(buildRelation(dto.getArticleId(), authorId));
    }

    @Override
    public ResponseResult loadArticleInfo(ArticleInfoDto dto) {
        if (dto == null || dto.getArticleId() == null) {
            return ResponseResult.errorResult(AppHttpCodeEnum.PARAM_INVALID);
        }
        ApArticle article = getById(dto.getArticleId());
        if (article == null) {
            return ResponseResult.errorResult(AppHttpCodeEnum.DATA_NOT_EXIST, "文章不存在");
        }
        ApArticleContent content = apArticleContentMapper.selectOne(
                new LambdaQueryWrapper<ApArticleContent>()
                        .eq(ApArticleContent::getArticleId, article.getId())
                        .last("limit 1"));

        ArticleDetailVo vo = new ArticleDetailVo();
        BeanUtils.copyProperties(article, vo);
        if (content != null && StringUtils.isNotBlank(content.getContent())) {
            try {
                List<Map<String, Object>> blocks = JSON.parseObject(content.getContent(),
                        new TypeReference<List<Map<String, Object>>>() {
                        });
                vo.setContent(blocks);
            } catch (Exception e) {
                log.warn("解析文章内容失败，articleId={}", article.getId(), e);
            }
        }
        vo.setRelation(buildRelation(article.getId(),
                article.getAuthorId() == null ? null : article.getAuthorId().intValue()));
        return ResponseResult.okResult(vo);
    }

    /**
     * 组装当前用户与文章的行为关系，未登录时全部为 false
     */
    private Map<String, Boolean> buildRelation(Long articleId, Integer authorId) {
        Map<String, Boolean> relation = new HashMap<>(8);
        relation.put("islike", false);
        relation.put("isunlike", false);
        relation.put("iscollection", false);
        relation.put("isfollow", false);

        ApUser user = AppThreadLocalUtil.getUser();
        if (user == null || user.getId() == null || user.getId() <= 0) {
            return relation;
        }
        Integer userId = user.getId();
        relation.put("islike", behaviorMapper.selectCount(new LambdaQueryWrapper<ApArticleBehavior>()
                .eq(ApArticleBehavior::getUserId, userId)
                .eq(ApArticleBehavior::getArticleId, articleId)
                .eq(ApArticleBehavior::getBehaviorType, ApArticleBehavior.TYPE_LIKE)
                .eq(ApArticleBehavior::getOperation, 0)) > 0);
        relation.put("isunlike", behaviorMapper.selectCount(new LambdaQueryWrapper<ApArticleBehavior>()
                .eq(ApArticleBehavior::getUserId, userId)
                .eq(ApArticleBehavior::getArticleId, articleId)
                .eq(ApArticleBehavior::getBehaviorType, ApArticleBehavior.TYPE_UNLIKE)
                .eq(ApArticleBehavior::getOperation, 0)) > 0);
        relation.put("iscollection", behaviorMapper.selectCount(new LambdaQueryWrapper<ApArticleBehavior>()
                .eq(ApArticleBehavior::getUserId, userId)
                .eq(ApArticleBehavior::getArticleId, articleId)
                .eq(ApArticleBehavior::getBehaviorType, ApArticleBehavior.TYPE_COLLECTION)
                .eq(ApArticleBehavior::getOperation, 0)) > 0);

        if (authorId != null && authorId > 0) {
            try {
                ResponseResult result = userClient.checkFollow(userId, authorId);
                if (result != null && result.getCode() != null && result.getCode() == 200) {
                    relation.put("isfollow", Boolean.TRUE.equals(result.getData())
                            || "true".equals(String.valueOf(result.getData())));
                }
            } catch (Exception e) {
                log.warn("查询关注关系失败，userId={}, authorId={}", userId, authorId, e);
            }
        }
        return relation;
    }

}
