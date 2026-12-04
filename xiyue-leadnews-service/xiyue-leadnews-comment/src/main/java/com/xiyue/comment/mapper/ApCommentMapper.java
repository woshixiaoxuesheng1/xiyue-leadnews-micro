package com.xiyue.comment.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiyue.model.comment.pojos.ApComment;
import com.xiyue.model.comment.vos.CommentMineVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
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

    /**
     * 分页查询某个用户发表过的评论，带上文章标题。
     * <p>
     * 不按 is_display 过滤：作者需要看到自己所有评论（包括被折叠的），
     * 由前端自行弱化展示。
     */
    @Select("select c.id, c.article_id as articleId, a.title as articleTitle, "
            + "c.content, c.likes, c.reply, c.created_time as createdTime "
            + "from ap_comment c "
            + "left join ap_article a on a.id = c.article_id "
            + "where c.author_id = #{authorId} "
            + "order by c.created_time desc, c.id desc")
    Page<CommentMineVo> listByAuthor(Page<CommentMineVo> page, @Param("authorId") Integer authorId);

    /**
     * 统计某个用户发表过的评论数
     */
    @Select("select count(1) from ap_comment where author_id = #{authorId}")
    long countByAuthor(@Param("authorId") Integer authorId);
}
