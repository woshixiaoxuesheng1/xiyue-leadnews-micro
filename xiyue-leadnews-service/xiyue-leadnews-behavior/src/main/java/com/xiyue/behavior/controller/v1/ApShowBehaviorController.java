package com.xiyue.behavior.controller.v1;

import com.xiyue.behavior.service.ApArticleBehaviorService;
import com.xiyue.model.behavior.dtos.ShowBehaviorDto;
import com.xiyue.model.common.dtos.ResponseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * app 端文章展现行为
 *
 * @author xiyue
 */
@RestController
@RequestMapping("/api/v1/behavior")
@Api(value = "app端展现行为", tags = "show_behavior", description = "列表页展现上报")
public class ApShowBehaviorController {

    @Autowired
    private ApArticleBehaviorService apArticleBehaviorService;

    @PostMapping("/show_behavior")
    @ApiOperation("文章展现上报")
    public ResponseResult showBehavior(@RequestBody ShowBehaviorDto dto) {
        return apArticleBehaviorService.showBehavior(dto);
    }
}
