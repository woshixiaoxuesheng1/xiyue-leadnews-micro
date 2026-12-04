package com.xiyue.article.controller.v1;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiyue.article.mapper.ApChannelMapper;
import com.xiyue.model.article.pojos.ApChannel;
import com.xiyue.model.common.dtos.ResponseResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * APP 端频道列表
 * <p>
 * 频道维护在自媒体端（wm_channel），这里只暴露只读接口给 APP，
 * 不把 wemedia 服务整体路由到 C 端网关。
 */
@RestController
@RequestMapping("/api/v1/channel")
public class ApChannelController {

    @Autowired
    private ApChannelMapper apChannelMapper;

    /**
     * 查询启用中的频道，按 ord 升序
     */
    @GetMapping("/channels")
    public ResponseResult channels() {
        List<ApChannel> channels = apChannelMapper.selectList(
                new LambdaQueryWrapper<ApChannel>()
                        .eq(ApChannel::getStatus, true)
                        .orderByAsc(ApChannel::getOrd)
                        .orderByAsc(ApChannel::getId));
        return ResponseResult.okResult(channels);
    }
}
