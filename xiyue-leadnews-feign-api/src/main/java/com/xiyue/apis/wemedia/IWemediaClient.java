package com.xiyue.apis.wemedia;

import com.xiyue.model.common.dtos.ResponseResult;
import com.xiyue.model.wemedia.pojos.WmUser;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

// 指定要调用的微服务名称
@FeignClient("leadnews-wemedia")
public interface IWemediaClient {

    /*@GetMapping("/api/v1/user/findByName/{name}")
    WmUser findWmUserByName(@PathVariable("name") String name);

    @PostMapping("/api/v1/wm_user/save")
    ResponseResult saveWmUser(@RequestBody WmUser wmUser);*/

    // 指定要调用的微服务提供的接口路径 声明远程请求的路径和方法
    @GetMapping("/api/v1/channel/channels")
    public ResponseResult getChannels();
}
