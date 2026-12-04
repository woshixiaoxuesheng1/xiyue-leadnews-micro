package com.xiyue.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiyue.model.behavior.dtos.UserFollowDto;
import com.xiyue.model.common.dtos.LoginDto;
import com.xiyue.model.common.dtos.PageDto;
import com.xiyue.model.common.dtos.ResponseResult;
import com.xiyue.model.common.enums.AppHttpCodeEnum;
import com.xiyue.model.user.pojos.ApUser;
import com.xiyue.model.user.pojos.ApUserFan;
import com.xiyue.model.user.pojos.ApUserFollow;
import com.xiyue.model.user.vos.UserRelationVo;
import com.xiyue.user.mapper.ApUserFanMapper;
import com.xiyue.user.mapper.ApUserFollowMapper;
import com.xiyue.user.mapper.ApUserMapper;
import com.xiyue.user.mapper.ApUserRelationMapper;
import com.xiyue.user.mapper.ApUserStatisticsMapper;
import com.xiyue.user.service.ApUserService;
import com.xiyue.utils.common.thread.AppThreadLocalUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.DigestUtils;
import com.xiyue.utils.common.AppJwtUtil;
import org.springframework.util.StringUtils;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;


@Service
@Transactional
@Slf4j
public class ApUserServiceImpl extends ServiceImpl<ApUserMapper, ApUser> implements ApUserService {

    @Autowired
    private ApUserFollowMapper apUserFollowMapper;

    @Autowired
    private ApUserFanMapper apUserFanMapper;

    @Autowired
    private ApUserStatisticsMapper apUserStatisticsMapper;

    @Autowired
    private ApUserRelationMapper apUserRelationMapper;

    @Override
    public ResponseResult login(LoginDto dto) {
        // 1 正常登录
        if (!StringUtils.isEmpty(dto.getPhone()) && !StringUtils.isEmpty(dto.getPassword())) {
            // 1.1根据手机号查询信息
            ApUser user = getOne(new QueryWrapper<ApUser>().eq("phone", dto.getPhone()));
            if (user == null) {
                return ResponseResult.errorResult(AppHttpCodeEnum.DATA_NOT_EXIST, "用户不存在");
            }
            // 1.2 验证密码
            final String password = dto.getPassword();
            final String salt = user.getSalt();
            String pswd = DigestUtils.md5DigestAsHex((password + salt).getBytes());
            if (!pswd.equals(user.getPassword())){
                return ResponseResult.errorResult(AppHttpCodeEnum.LOGIN_PASSWORD_ERROR);
            }
            // 1.3 返回数据生成JWT令牌
            Map<String,Object> map = new HashMap<>();
            map.put("token", AppJwtUtil.getToken(user.getId().longValue()));
            user.setSalt("");
            user.setPassword("");
            map.put("user", user);
            return ResponseResult.okResult(map);
        }
        else if (StringUtils.isEmpty(dto.getPhone())
                && StringUtils.isEmpty(dto.getPassword())) {

            Map<String, Object> map = new HashMap<>();
            map.put("token", AppJwtUtil.getToken(0L));
            map.put("user", "游客登录");

            return ResponseResult.okResult(map);
        }else{
            return ResponseResult.errorResult(AppHttpCodeEnum.LOGIN_PASSWORD_EMPTY);
        }
    }

    @Override
    public ResponseResult getUserInfo(Integer id) {
        if (id == null) {
            return ResponseResult.errorResult(AppHttpCodeEnum.PARAM_INVALID);
        }
        ApUser user = getById(id);
        if (user == null) {
            return ResponseResult.errorResult(AppHttpCodeEnum.DATA_NOT_EXIST, "用户不存在");
        }
        Map<String, Object> data = new HashMap<>(4);
        data.put("id", user.getId());
        data.put("name", user.getName());
        data.put("image", user.getImage());
        return ResponseResult.okResult(data);
    }

    @Override
    public ResponseResult follow(UserFollowDto dto) {
        if (dto == null || dto.getAuthorId() == null || dto.getOperation() == null
                || (dto.getOperation() != 0 && dto.getOperation() != 1)) {
            return ResponseResult.errorResult(AppHttpCodeEnum.PARAM_INVALID);
        }
        ApUser user = com.xiyue.utils.common.thread.AppThreadLocalUtil.getUser();
        if (user == null || user.getId() == null || user.getId() <= 0) {
            return ResponseResult.errorResult(AppHttpCodeEnum.NEED_LOGIN);
        }
        if (user.getId().equals(dto.getAuthorId())) {
            return ResponseResult.errorResult(AppHttpCodeEnum.PARAM_INVALID, "不能关注自己");
        }

        QueryWrapper<ApUserFollow> wrapper = new QueryWrapper<ApUserFollow>()
                .eq("user_id", user.getId())
                .eq("follow_id", dto.getAuthorId());

        if (dto.getOperation() == 0) {
            // 已关注直接返回，保证接口幂等
            if (apUserFollowMapper.selectCount(wrapper) > 0) {
                return ResponseResult.okResult(AppHttpCodeEnum.SUCCESS);
            }
            ApUser author = getById(dto.getAuthorId());
            if (author == null) {
                return ResponseResult.errorResult(AppHttpCodeEnum.DATA_NOT_EXIST, "作者不存在");
            }
            Date now = new Date();
            ApUserFollow follow = new ApUserFollow();
            follow.setUserId(user.getId());
            follow.setFollowId(dto.getAuthorId());
            follow.setFollowName(author.getName());
            follow.setLevel((short) 0);
            follow.setIsNotice((short) 1);
            follow.setCreatedTime(now);
            try {
                apUserFollowMapper.insert(follow);
            } catch (DuplicateKeyException e) {
                log.info("重复关注，忽略：user={}, author={}", user.getId(), dto.getAuthorId());
                return ResponseResult.okResult(AppHttpCodeEnum.SUCCESS);
            }

            // 同步写入粉丝表
            ApUser self = getById(user.getId());
            ApUserFan fan = new ApUserFan();
            fan.setUserId(dto.getAuthorId());
            fan.setFansId(user.getId());
            fan.setFansName(self == null ? null : self.getName());
            fan.setLevel((short) 0);
            fan.setCreatedTime(now);
            fan.setIsDisplay((short) 1);
            fan.setIsShieldLetter((short) 0);
            fan.setIsShieldComment((short) 0);
            try {
                apUserFanMapper.insert(fan);
            } catch (DuplicateKeyException e) {
                log.info("粉丝关系已存在，忽略：author={}, fans={}", dto.getAuthorId(), user.getId());
            }
            log.info("用户{}关注了作者{}", user.getId(), dto.getAuthorId());
        } else {
            apUserFollowMapper.delete(wrapper);
            apUserFanMapper.delete(new QueryWrapper<ApUserFan>()
                    .eq("user_id", dto.getAuthorId())
                    .eq("fans_id", user.getId()));
            log.info("用户{}取消关注作者{}", user.getId(), dto.getAuthorId());
        }
        return ResponseResult.okResult(AppHttpCodeEnum.SUCCESS);
    }

    @Override
    public ResponseResult isFollow(Integer userId, Integer authorId) {
        if (userId == null || authorId == null) {
            return ResponseResult.errorResult(AppHttpCodeEnum.PARAM_INVALID);
        }
        long count = apUserFollowMapper.selectCount(new QueryWrapper<ApUserFollow>()
                .eq("user_id", userId)
                .eq("follow_id", authorId));
        return ResponseResult.okResult(count > 0);
    }

    @Override
    public ResponseResult statistics() {
        ApUser user = AppThreadLocalUtil.getUser();
        if (user == null || user.getId() == null || user.getId() <= 0) {
            return ResponseResult.errorResult(AppHttpCodeEnum.NEED_LOGIN);
        }
        Integer userId = user.getId();
        ApUser detail = getById(userId);

        Map<String, Object> data = new HashMap<>(8);
        data.put("id", userId);
        data.put("name", detail != null && StringUtils.hasText(detail.getName())
                ? detail.getName() : "用户" + userId);
        data.put("image", detail == null ? null : detail.getImage());
        data.put("follow", apUserStatisticsMapper.countFollow(userId));
        data.put("fan", apUserStatisticsMapper.countFan(userId));
        data.put("collection", apUserStatisticsMapper.countCollection(userId));
        data.put("like", apUserStatisticsMapper.countLike(userId));
        data.put("comment", apUserStatisticsMapper.countComment(userId));
        return ResponseResult.okResult(data);
    }

    @Override
    public ResponseResult follows(PageDto dto) {
        return pageRelations(dto, true);
    }

    @Override
    public ResponseResult fans(PageDto dto) {
        return pageRelations(dto, false);
    }

    /**
     * 关注 / 粉丝列表共用的分页逻辑
     *
     * @param follow true 查我关注的，false 查我的粉丝
     */
    private ResponseResult pageRelations(PageDto dto, boolean follow) {
        ApUser user = AppThreadLocalUtil.getUser();
        if (user == null || user.getId() == null || user.getId() <= 0) {
            return ResponseResult.errorResult(AppHttpCodeEnum.NEED_LOGIN);
        }
        int pageNum = dto == null || dto.getPageNum() == null || dto.getPageNum() < 1 ? 1 : dto.getPageNum();
        int pageSize = dto == null || dto.getPageSize() == null || dto.getPageSize() < 1
                ? 10 : Math.min(dto.getPageSize(), 50);

        Page<UserRelationVo> page = follow
                ? apUserRelationMapper.listFollows(new Page<>(pageNum, pageSize), user.getId())
                : apUserRelationMapper.listFans(new Page<>(pageNum, pageSize), user.getId());

        Map<String, Object> data = new HashMap<>(4);
        data.put("total", page.getTotal());
        data.put("pageNum", pageNum);
        data.put("pageSize", pageSize);
        data.put("list", page.getRecords());
        return ResponseResult.okResult(data);
    }
}
