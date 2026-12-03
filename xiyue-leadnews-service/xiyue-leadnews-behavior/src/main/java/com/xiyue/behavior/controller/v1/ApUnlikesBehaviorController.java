package com.xiyue.behavior.controller.v1;

import com.xiyue.behavior.service.ApUnlikesBehaviorService;
import com.xiyue.model.behavior.dtos.UnLikesBehaviorDto;
import com.xiyue.model.common.dtos.ResponseResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
// app 端前端使用 unlike_behavior，历史接口为 un_likes_behavior，两个路径同时保留
@RequestMapping({"/api/v1/un_likes_behavior", "/api/v1/unlike_behavior"})
public class ApUnlikesBehaviorController {

    @Autowired
    private ApUnlikesBehaviorService apUnlikesBehaviorService;

    /**
     * 不喜欢行为接口
     * @param dto
     * @return
     */
    @PostMapping
    public ResponseResult unLike(@RequestBody UnLikesBehaviorDto dto) {
        return apUnlikesBehaviorService.unLike(dto);
    }
}