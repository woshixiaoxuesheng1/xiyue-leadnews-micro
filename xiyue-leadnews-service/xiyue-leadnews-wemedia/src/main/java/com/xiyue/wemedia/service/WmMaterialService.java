package com.xiyue.wemedia.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xiyue.model.common.dtos.ResponseResult;
import com.xiyue.model.wemedia.dtos.WmMaterialDto;
import com.xiyue.model.wemedia.pojos.WmMaterial;
import org.springframework.web.multipart.MultipartFile;

public interface WmMaterialService extends IService<WmMaterial> {

    /**
     * 图片上传
     * @param multipartFile
     * @return
     */
    public ResponseResult uploadPicture(MultipartFile multipartFile);


    /**
     * 素材列表查询
     * @param dto
     * @return
     */
    public ResponseResult findList( WmMaterialDto dto);


    /**
     * 删除素材（同时删除 minio 中的图片文件）
     * @param id 素材id
     * @return
     */
    public ResponseResult delPicture(Integer id);

}