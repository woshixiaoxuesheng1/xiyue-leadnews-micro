package com.xiyue.behavior.service.impl;

import com.alibaba.fastjson.JSON;
import com.xiyue.behavior.mapper.ApArticleBehaviorMapper;
import com.xiyue.behavior.service.ApReadBehaviorService;
import com.xiyue.behavior.service.BehaviorRecordService;
import com.xiyue.common.constants.BehaviorConstants;
import com.xiyue.common.redis.CacheService;
import com.xiyue.model.behavior.dtos.ReadBehaviorDto;
import com.xiyue.model.behavior.pojos.ApArticleBehavior;
import com.xiyue.model.common.dtos.ResponseResult;
import com.xiyue.model.common.enums.AppHttpCodeEnum;
import com.xiyue.model.user.pojos.ApUser;
import com.xiyue.utils.common.thread.AppThreadLocalUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@Slf4j
public class ApReadBehaviorServiceImpl implements ApReadBehaviorService {

    @Autowired
    private CacheService cacheService;

    @Autowired
    private BehaviorRecordService behaviorRecordService;

    @Autowired
    private ApArticleBehaviorMapper behaviorMapper;

    @Override
    public ResponseResult readBehavior(ReadBehaviorDto dto) {
        //1.检查参数
        if (dto == null || dto.getArticleId() == null) {
            return ResponseResult.errorResult(AppHttpCodeEnum.PARAM_INVALID);
        }

        //2.是否登录
        ApUser user = AppThreadLocalUtil.getUser();
        if (user == null || user.getId() == null || user.getId() <= 0) {
            return ResponseResult.errorResult(AppHttpCodeEnum.NEED_LOGIN);
        }
        //更新阅读次数
        String readBehaviorJson = (String) cacheService.hGet(BehaviorConstants.READ_BEHAVIOR + dto.getArticleId().toString(), user.getId().toString());
        int delta = dto.getCount() == null ? 1 : dto.getCount();
        if (StringUtils.isNotBlank(readBehaviorJson)) {
            ReadBehaviorDto readBehaviorDto = JSON.parseObject(readBehaviorJson, ReadBehaviorDto.class);
            int oldCount = readBehaviorDto.getCount() == null ? 0 : readBehaviorDto.getCount();
            dto.setCount((short) (oldCount + delta));
        }
        // 保存当前key
        log.info("保存当前key:{} {} {}", dto.getArticleId(), user.getId(), dto);
        cacheService.hPut(BehaviorConstants.READ_BEHAVIOR + dto.getArticleId().toString(), user.getId().toString(), JSON.toJSONString(dto));

        // 落库 + 同步文章阅读数
        behaviorRecordService.increase(user.getId(), dto.getArticleId(), ApArticleBehavior.TYPE_READ, delta);
        behaviorMapper.updateArticleViews(dto.getArticleId(), delta);
        return ResponseResult.okResult(AppHttpCodeEnum.SUCCESS);

    }
}
