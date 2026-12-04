package com.xiyue.user.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 个人中心统计（只读）
 * <p>
 * 关注/粉丝在 leadnews_user 库；收藏、点赞、评论在 leadnews_article 库。
 * 两个库在同一个 MySQL 实例上，这里用全限定表名跨库统计；
 * 若部署时拆到不同实例，需要改成 Feign 调用对应的 article / comment 服务。
 *
 * @author xiyue
 */
@Mapper
public interface ApUserStatisticsMapper {

    /**
     * 我关注的作者数
     */
    @Select("select count(1) from ap_user_follow where user_id = #{userId}")
    long countFollow(@Param("userId") Integer userId);

    /**
     * 我的粉丝数
     */
    @Select("select count(1) from ap_user_fan where user_id = #{userId}")
    long countFan(@Param("userId") Integer userId);

    /**
     * 我收藏的文章数（behavior_type=3 且未取消）
     */
    @Select("select count(1) from leadnews_article.ap_article_behavior "
            + "where user_id = #{userId} and behavior_type = 3 and operation = 0")
    long countCollection(@Param("userId") Integer userId);

    /**
     * 我点赞的文章数（behavior_type=1 且未取消）
     */
    @Select("select count(1) from leadnews_article.ap_article_behavior "
            + "where user_id = #{userId} and behavior_type = 1 and operation = 0")
    long countLike(@Param("userId") Integer userId);

    /**
     * 我发表的评论数
     */
    @Select("select count(1) from leadnews_article.ap_comment where author_id = #{userId}")
    long countComment(@Param("userId") Integer userId);
}
