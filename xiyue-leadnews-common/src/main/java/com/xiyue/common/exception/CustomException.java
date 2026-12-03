package com.xiyue.common.exception;

import com.xiyue.model.common.enums.AppHttpCodeEnum;

// 负责携带业务异常信息的对象
public class CustomException extends RuntimeException {

    private AppHttpCodeEnum appHttpCodeEnum;

    public CustomException(AppHttpCodeEnum appHttpCodeEnum){
        this.appHttpCodeEnum = appHttpCodeEnum;
    }

    // 返回错误信息的枚举类
    public AppHttpCodeEnum getAppHttpCodeEnum() {
        return appHttpCodeEnum;
    }
}
