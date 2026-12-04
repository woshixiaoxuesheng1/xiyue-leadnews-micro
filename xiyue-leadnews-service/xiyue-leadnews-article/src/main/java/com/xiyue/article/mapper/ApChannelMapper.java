package com.xiyue.article.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiyue.model.article.pojos.ApChannel;
import org.apache.ibatis.annotations.Mapper;

/**
 * APP 端频道只读 Mapper（表：wm_channel）
 */
@Mapper
public interface ApChannelMapper extends BaseMapper<ApChannel> {
}
