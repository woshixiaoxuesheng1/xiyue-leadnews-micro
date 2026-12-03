package com.xiyue.behavior.controller.v1;

import com.xiyue.behavior.service.ApArticleBehaviorService;
import com.xiyue.model.behavior.dtos.ForwardBehaviorDto;
import com.xiyue.model.common.dtos.ResponseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * app 端文章转发行为
 *
 * @author xiyue
 */
@RestController
@RequestMapping("/api/v1/behavior")
@Api(value = "app端转发行为", tags = "forward_behavior", description = "文章转发")
public class ApForwardBehaviorController {

    @Autowired
    private ApArticleBehaviorService apArticleBehaviorService;

    @PostMapping("/forward_behavior")
    @ApiOperation("文章转发")
    public ResponseResult forwardBehavior(@RequestBody ForwardBehaviorDto dto) {
        return apArticleBehaviorService.forwardBehavior(dto);
    }
}
