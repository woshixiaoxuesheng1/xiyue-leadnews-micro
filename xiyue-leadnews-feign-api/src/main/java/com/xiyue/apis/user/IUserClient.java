package com.xiyue.apis.user;

import com.xiyue.apis.user.fallback.IUserClientFallBack;
import com.xiyue.model.common.dtos.ResponseResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 用户服务内部接口
 *
 * @author xiyue
 */
// url 留空时走注册中心服务发现；本地联调可通过 feign.client.user-url 直连指定地址
@FeignClient(value = "leadnews-user", url = "${feign.client.user-url:}", fallback = IUserClientFallBack.class)
public interface IUserClient {

    /**
     * 根据用户id查询用户基本信息（评论、关注等场景取昵称）
     *
     * @param id 用户id
     */
    @GetMapping("/api/v1/user/{id}")
    ResponseResult getUserById(@PathVariable("id") Integer id);

    /**
     * 查询用户是否已关注该作者
     *
     * @param userId   用户id
     * @param authorId 作者id
     */
    @GetMapping("/api/v1/user/follow/check")
    ResponseResult checkFollow(@RequestParam("userId") Integer userId, @RequestParam("authorId") Integer authorId);
}
