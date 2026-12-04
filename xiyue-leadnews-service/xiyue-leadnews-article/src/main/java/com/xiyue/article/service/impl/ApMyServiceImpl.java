package com.xiyue.article.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiyue.article.mapper.ApArticleBehaviorMapper;
import com.xiyue.article.service.ApMyService;
import com.xiyue.model.common.dtos.PageDto;
import com.xiyue.model.article.vos.ArticleMineVo;
import com.xiyue.model.behavior.pojos.ApArticleBehavior;
import com.xiyue.model.common.dtos.ResponseResult;
import com.xiyue.model.common.enums.AppHttpCodeEnum;
import com.xiyue.model.user.pojos.ApUser;
import com.xiyue.utils.common.thread.AppThreadLocalUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * 我的收藏 / 浏览历史
 *
 * @author xiyue
 */
@Service
@Slf4j
public class ApMyServiceImpl implements ApMyService {

    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 50;

    @Autowired
    private ApArticleBehaviorMapper behaviorMapper;

    @Override
    public ResponseResult collections(PageDto dto) {
        return pageByBehavior(dto, ApArticleBehavior.TYPE_COLLECTION);
    }

    @Override
    public ResponseResult likes(PageDto dto) {
        return pageByBehavior(dto, ApArticleBehavior.TYPE_LIKE);
    }

    @Override
    public ResponseResult history(PageDto dto) {
        return pageByBehavior(dto, ApArticleBehavior.TYPE_READ);
    }

    private ResponseResult pageByBehavior(PageDto dto, short behaviorType) {
        ApUser user = AppThreadLocalUtil.getUser();
        if (user == null || user.getId() == null || user.getId() <= 0) {
            return ResponseResult.errorResult(AppHttpCodeEnum.NEED_LOGIN);
        }

        int pageNum = dto == null || dto.getPageNum() == null || dto.getPageNum() < 1 ? 1 : dto.getPageNum();
        int pageSize = dto == null || dto.getPageSize() == null || dto.getPageSize() < 1
                ? DEFAULT_PAGE_SIZE : Math.min(dto.getPageSize(), MAX_PAGE_SIZE);

        Page<ArticleMineVo> page = behaviorMapper.listByUser(
                new Page<>(pageNum, pageSize), user.getId(), behaviorType);

        Map<String, Object> data = new HashMap<>(4);
        data.put("total", page.getTotal());
        data.put("pageNum", pageNum);
        data.put("pageSize", pageSize);
        data.put("list", page.getRecords());
        return ResponseResult.okResult(data);
    }
}
