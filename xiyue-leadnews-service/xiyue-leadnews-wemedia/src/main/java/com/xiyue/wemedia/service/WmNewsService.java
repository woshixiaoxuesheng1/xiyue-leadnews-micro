package com.xiyue.wemedia.service;


import com.baomidou.mybatisplus.extension.service.IService;
import com.xiyue.model.common.dtos.ResponseResult;
import com.xiyue.model.wemedia.dtos.WmNewsDto;
import com.xiyue.model.wemedia.dtos.WmNewsPageReqDto;
import com.xiyue.model.wemedia.pojos.WmNews;

public interface WmNewsService extends IService<WmNews> {

    /**
     * 查询文章
     * @param dto
     * @return
     */
    public ResponseResult findAll(WmNewsPageReqDto dto);

    /**
     * 新增文章
     * @param dto
     * @return
     */
    ResponseResult submitNews(WmNewsDto dto);

    /**
     * 上下架文章
     * @Param dto
     * @return
     * */
    ResponseResult downOrUp(WmNewsDto dto);

    /**
     * 删除文章
     * @param id 自媒体文章id
     * @return
     * */
    ResponseResult delNews(Integer id);
}