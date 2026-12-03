package com.xiyue.comment.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiyue.model.comment.pojos.ApCommentRepay;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * @author xiyue
 */
@Mapper
public interface ApCommentRepayMapper extends BaseMapper<ApCommentRepay> {

    /**
     * 同步评论的回复数
     *
     * @param commentId 评论id
     * @param delta     增量
     */
    @Update("update ap_comment set reply = reply + #{delta} where id = #{commentId}")
    int updateCommentReplyCount(@Param("commentId") Long commentId, @Param("delta") int delta);

    /**
     * 原子更新回复点赞数
     *
     * @param id    回复id
     * @param delta 增量，可为负
     */
    @Update("update ap_comment_repay set likes = greatest(cast(likes as signed) + #{delta}, 0) where id = #{id}")
    int updateLikes(@Param("id") Long id, @Param("delta") int delta);
}
