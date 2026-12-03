package com.xiyue.article.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiyue.model.behavior.pojos.ApArticleBehavior;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 文章行为明细（收藏、点赞回显）
 *
 * @author xiyue
 */
@Mapper
public interface ApArticleBehaviorMapper extends BaseMapper<ApArticleBehavior> {

    /**
     * 原子累加文章收藏数
     */
    @Update("update ap_article set collection = greatest(cast(collection as signed) + #{delta}, 0) where id = #{articleId}")
    int updateArticleCollection(@Param("articleId") Long articleId, @Param("delta") int delta);
}
