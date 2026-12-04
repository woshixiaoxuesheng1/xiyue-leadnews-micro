package com.xiyue.user.controller.v1;

import com.xiyue.model.behavior.dtos.UserFollowDto;
import com.xiyue.model.common.dtos.PageDto;
import com.xiyue.model.common.dtos.ResponseResult;
import com.xiyue.model.user.pojos.ApUser;
import com.xiyue.user.service.ApUserService;
import com.xiyue.utils.common.thread.AppThreadLocalUtil;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * app 端用户：用户信息、关注作者
 *
 * @author xiyue
 */
@RestController
@RequestMapping("/api/v1/user")
@Api(value = "app端用户接口", tags = "ap_user", description = "用户信息与关注")
public class ApUserController {

    @Autowired
    private ApUserService apUserService;

    @GetMapping("/{id}")
    @ApiOperation("查询用户基本信息")
    public ResponseResult getUserInfo(@PathVariable("id") Integer id) {
        return apUserService.getUserInfo(id);
    }

    @PostMapping("/user_follow")
    @ApiOperation("关注/取消关注作者")
    public ResponseResult follow(@RequestBody UserFollowDto dto) {
        return apUserService.follow(dto);
    }

    @GetMapping("/follow/check")
    @ApiOperation("查询是否已关注某作者")
    public ResponseResult checkFollow(Integer authorId, Integer userId) {
        if (userId == null) {
            ApUser user = AppThreadLocalUtil.getUser();
            if (user == null) {
                return ResponseResult.okResult(false);
            }
            userId = user.getId();
        }
        return apUserService.isFollow(userId, authorId);
    }

    @GetMapping("/statistics")
    @ApiOperation("个人中心统计：关注/粉丝/收藏/点赞/评论")
    public ResponseResult statistics() {
        return apUserService.statistics();
    }

    @PostMapping("/follows")
    @ApiOperation("我关注的作者")
    public ResponseResult follows(@RequestBody(required = false) PageDto dto) {
        return apUserService.follows(dto);
    }

    @PostMapping("/fans")
    @ApiOperation("我的粉丝")
    public ResponseResult fans(@RequestBody(required = false) PageDto dto) {
        return apUserService.fans(dto);
    }
}
