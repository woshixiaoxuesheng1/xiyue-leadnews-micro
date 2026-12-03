package com.xiyue.behavior.controller.v1;

import com.xiyue.behavior.service.ApArticleBehaviorService;
import com.xiyue.model.behavior.dtos.ShareBehaviorDto;
import com.xiyue.model.common.dtos.ResponseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * app 端文章分享行为
 *
 * @author xiyue
 */
@RestController
@RequestMapping("/api/v1/share_behavior")
@Api(value = "app端分享行为", tags = "share_behavior", description = "文章分享")
public class ApShareBehaviorController {

    @Autowired
    private ApArticleBehaviorService apArticleBehaviorService;

    @PostMapping
    @ApiOperation("文章分享")
    public ResponseResult shareBehavior(@RequestBody ShareBehaviorDto dto) {
        return apArticleBehaviorService.shareBehavior(dto);
    }
}
