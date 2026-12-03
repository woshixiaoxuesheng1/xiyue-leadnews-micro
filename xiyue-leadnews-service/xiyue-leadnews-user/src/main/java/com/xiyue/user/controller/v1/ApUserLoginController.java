package com.xiyue.user.controller.v1;

import com.xiyue.model.common.dtos.LoginDto;
import com.xiyue.model.common.dtos.ResponseResult;
import com.xiyue.user.service.impl.ApUserServiceImpl;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/login")
@Api(value = "用户登录接口", tags = "ap_user", description = "app端用户登录api")
public class ApUserLoginController {

    private final ApUserServiceImpl apUserServiceImpl;
    // 构造器注入
    public ApUserLoginController(ApUserServiceImpl apUserServiceImpl) {
        this.apUserServiceImpl = apUserServiceImpl;
    }

    @PostMapping("/login_auth")
    @ApiOperation("用户登录")
    public ResponseResult login(@RequestBody LoginDto dto) {
        return apUserServiceImpl.login(dto);
    }
}
