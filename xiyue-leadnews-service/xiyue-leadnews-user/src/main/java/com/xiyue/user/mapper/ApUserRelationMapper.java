package com.xiyue.user.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiyue.model.user.vos.UserRelationVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 关注 / 粉丝列表查询（ap_user_follow、ap_user_fan 与 ap_user 同库）
 *
 * @author xiyue
 */
@Mapper
public interface ApUserRelationMapper {

    /**
     * 我关注的人，按关注时间倒序。
     * 昵称优先取 ap_user 的，作者没注册时回落到关注时冗余的 follow_name。
     */
    @Select("select f.follow_id as id, coalesce(u.name, f.follow_name) as name, "
            + "u.image as image, f.created_time as createdTime, f.level as level "
            + "from ap_user_follow f "
            + "left join ap_user u on u.id = f.follow_id "
            + "where f.user_id = #{userId} "
            + "order by f.created_time desc, f.id desc")
    Page<UserRelationVo> listFollows(Page<UserRelationVo> page, @Param("userId") Integer userId);

    /**
     * 我的粉丝，按关注时间倒序。
     */
    @Select("select f.fans_id as id, coalesce(u.name, f.fans_name) as name, "
            + "u.image as image, f.created_time as createdTime, f.level as level "
            + "from ap_user_fan f "
            + "left join ap_user u on u.id = f.fans_id "
            + "where f.user_id = #{userId} "
            + "order by f.created_time desc, f.id desc")
    Page<UserRelationVo> listFans(Page<UserRelationVo> page, @Param("userId") Integer userId);
}
