package com.xiyue.comment.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiyue.model.comment.pojos.ApComment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * @author xiyue
 */
@Mapper
public interface ApCommentMapper extends BaseMapper<ApComment> {

    /**
     * 同步文章评论数（ap_article 与评论表同库）
     *
     * @param articleId 文章id
     * @param delta     增量
     */
    @Update("update ap_article set `comment` = `comment` + #{delta} where id = #{articleId}")
    int updateArticleCommentCount(@Param("articleId") Long articleId, @Param("delta") int delta);

    /**
     * 原子更新评论点赞数，避免并发丢更新
     *
     * @param id    评论id
     * @param delta 增量，可为负
     */
    @Update("update ap_comment set likes = greatest(cast(likes as signed) + #{delta}, 0) where id = #{id}")
    int updateLikes(@Param("id") Long id, @Param("delta") int delta);
}
