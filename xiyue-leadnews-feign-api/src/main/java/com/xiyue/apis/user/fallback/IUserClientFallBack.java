package com.xiyue.apis.user.fallback;

import com.xiyue.apis.user.IUserClient;
import com.xiyue.model.common.dtos.ResponseResult;
import com.xiyue.model.common.enums.AppHttpCodeEnum;
import org.springframework.stereotype.Component;

/**
 * 用户服务降级
 *
 * @author xiyue
 */
@Component
public class IUserClientFallBack implements IUserClient {

    @Override
    public ResponseResult getUserById(Integer id) {
        return ResponseResult.errorResult(AppHttpCodeEnum.SERVER_ERROR, "获取用户信息失败");
    }

    @Override
    public ResponseResult checkFollow(Integer userId, Integer authorId) {
        return ResponseResult.okResult(false);
    }
}
