package com.xiyue.user.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xiyue.model.behavior.dtos.UserFollowDto;
import com.xiyue.model.common.dtos.LoginDto;
import com.xiyue.model.common.dtos.ResponseResult;
import com.xiyue.model.user.pojos.ApUser;

public interface ApUserService extends IService<ApUser> {
    public ResponseResult login(LoginDto dto);

    /**
     * 查询用户基本信息（评论、关注等场景取昵称）
     *
     * @param id 用户id
     */
    ResponseResult getUserInfo(Integer id);

    /**
     * 关注 / 取消关注作者
     *
     * @param dto 关注参数
     */
    ResponseResult follow(UserFollowDto dto);

    /**
     * 查询当前用户是否已关注该作者
     *
     * @param userId   用户id
     * @param authorId 作者id
     */
    ResponseResult isFollow(Integer userId, Integer authorId);

    /**
     * 当前用户个人中心统计：关注、粉丝、收藏、点赞、评论
     */
    ResponseResult statistics();
}
