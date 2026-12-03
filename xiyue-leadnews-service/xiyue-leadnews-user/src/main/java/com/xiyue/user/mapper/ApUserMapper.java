package com.xiyue.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiyue.model.common.dtos.LoginDto;
import com.xiyue.model.user.pojos.ApUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ApUserMapper extends BaseMapper<ApUser> {
    @Select("SELECT * FROM ap_user WHERE phone = #{phone} AND password = #{password}")
    ApUser login(LoginDto dto);
}
