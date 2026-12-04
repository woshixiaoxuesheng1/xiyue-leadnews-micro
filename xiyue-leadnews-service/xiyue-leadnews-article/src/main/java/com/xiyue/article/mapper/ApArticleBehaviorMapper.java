package com.xiyue.article.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiyue.model.article.vos.ArticleMineVo;
import com.xiyue.model.behavior.pojos.ApArticleBehavior;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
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

    /**
     * 分页查询某个用户的收藏 / 浏览历史。
     * <p>
     * operation = 0 表示当前有效（取消后置 1，重新收藏会被翻回 0）；
     * 已删除或下架的文章不展示；按行为更新时间倒序，反映"最近收藏/最近阅读"。
     *
     * @param page         分页参数
     * @param userId       用户id
     * @param behaviorType {@link ApArticleBehavior#TYPE_COLLECTION} 或 {@link ApArticleBehavior#TYPE_READ}
     */
    @Select("select a.id, a.title, a.images, a.layout, "
            + "a.author_id as authorId, a.author_name as authorName, a.publish_time as publishTime, "
            + "b.updated_time as actionTime "
            + "from ap_article_behavior b "
            + "join ap_article a on a.id = b.article_id "
            + "left join ap_article_config c on c.article_id = a.id "
            + "where b.user_id = #{userId} and b.behavior_type = #{behaviorType} and b.operation = 0 "
            + "and (c.is_delete is null or c.is_delete = 0) "
            + "and (c.is_down is null or c.is_down = 0) "
            + "order by b.updated_time desc, a.id desc")
    Page<ArticleMineVo> listByUser(Page<ArticleMineVo> page,
                                   @Param("userId") Integer userId,
                                   @Param("behaviorType") short behaviorType);

    /**
     * 统计某个用户某类有效行为的数量
     */
    @Select("select count(1) from ap_article_behavior "
            + "where user_id = #{userId} and behavior_type = #{behaviorType} and operation = 0")
    long countByUser(@Param("userId") Integer userId, @Param("behaviorType") short behaviorType);
}
