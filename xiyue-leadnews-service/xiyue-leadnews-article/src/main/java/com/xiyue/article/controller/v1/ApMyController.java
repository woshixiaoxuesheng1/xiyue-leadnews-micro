package com.xiyue.article.controller.v1;

import com.xiyue.article.service.ApMyService;
import com.xiyue.model.common.dtos.PageDto;
import com.xiyue.model.common.dtos.ResponseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * APP 端「我的」：收藏与浏览历史
 * <p>
 * 通过网关的 userId 请求头识别当前用户，未登录直接返回 NEED_LOGIN。
 *
 * @author xiyue
 */
@RestController
@RequestMapping("/api/v1/my")
@Api(value = "app端我的", tags = "my", description = "收藏与浏览历史")
public class ApMyController {

    @Autowired
    private ApMyService apMyService;

    @PostMapping("/collections")
    @ApiOperation("我的收藏")
    public ResponseResult collections(@RequestBody(required = false) PageDto dto) {
        return apMyService.collections(dto);
    }

    @PostMapping("/likes")
    @ApiOperation("我点赞的文章")
    public ResponseResult likes(@RequestBody(required = false) PageDto dto) {
        return apMyService.likes(dto);
    }

    @PostMapping("/history")
    @ApiOperation("我的浏览历史")
    public ResponseResult history(@RequestBody(required = false) PageDto dto) {
        return apMyService.history(dto);
    }
}
