package com.xiyue.wemedia.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiyue.file.service.FileStorageService;
import com.xiyue.model.common.dtos.PageResponseResult;
import com.xiyue.model.common.dtos.ResponseResult;
import com.xiyue.model.common.enums.AppHttpCodeEnum;
import com.xiyue.model.wemedia.dtos.WmMaterialDto;
import com.xiyue.model.wemedia.pojos.WmMaterial;
import com.xiyue.model.wemedia.pojos.WmUser;
import com.xiyue.utils.common.thread.WmThreadLocalUtil;
import com.xiyue.wemedia.mapper.WmMaterialMapper;
import com.xiyue.wemedia.service.WmMaterialService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Date;
import java.util.UUID;

@Service
@Slf4j
public class VmMaterialServiceImpl extends ServiceImpl<WmMaterialMapper, WmMaterial> implements WmMaterialService {
    @Autowired
    private FileStorageService fileStorageService;


    /**
     * 图片上传
     * MultipartFile spring提供的接收上传的文件
     * */
    @Override
    public ResponseResult uploadPicture(MultipartFile multipartFile) {
        // 1.校验参数
        if (multipartFile == null || multipartFile.getSize() == 0) {
            return ResponseResult.errorResult(AppHttpCodeEnum.PARAM_INVALID);
        }
        WmUser currentUser = WmThreadLocalUtil.getUser();
        if (currentUser == null || currentUser.getId() == null) {
            return ResponseResult.errorResult(AppHttpCodeEnum.NEED_LOGIN);
        }
        // 2.上传图片到minio
        // 2.1生成唯一文件名 生成随机的uuid并转换成字符串并删除-
        String fileName = UUID.randomUUID().toString().replace("-", "");
        //aa.jpg
        // 获取用户上传文件的原始名
        String originalFilename = multipartFile.getOriginalFilename();
        // 获取文件后缀substring从指定索引截取字符串包含起始索引  lastIndexOf获取最后一次出现.的位置 例如.jpg
        String postfix = originalFilename.substring(originalFilename.lastIndexOf("."));
        String fileId = null;
        try {
            // multipartFile.getInputStream()获取文件的输出流
            fileId = fileStorageService.uploadImgFile("", fileName + postfix, multipartFile.getInputStream());
            log.info("上传图片到MinIO中，fileId:{}",fileId);
        } catch (IOException e) {
            e.printStackTrace();
            log.error("WmMaterialServiceImpl-上传文件失败");
        }

        //3.保存到数据库中
        WmMaterial wmMaterial = new WmMaterial();
        // 设置图片来源于哪个用户
        wmMaterial.setUserId(currentUser.getId());
        wmMaterial.setUrl(fileId);
        wmMaterial.setIsCollection((short)0);
        // 设置图片类型
        wmMaterial.setType((short)0);
        wmMaterial.setCreatedTime(new Date());
        //  mybatis-plus提供的Service方法保存vmMaterial对象到数据库
        save(wmMaterial);

        //4.返回结果

        return ResponseResult.okResult(wmMaterial);
    }

    /**
     * 素材列表查询
     * @param dto
     * @return
     */
    @Override
    public ResponseResult findList(WmMaterialDto dto) {

        //1.检查参数
        dto.checkParam();

        //2.分页查询
        IPage page = new Page(dto.getPage(),dto.getSize());
        LambdaQueryWrapper<WmMaterial> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        //是否收藏
        if(dto.getIsCollection() != null && dto.getIsCollection() == 1){
            lambdaQueryWrapper.eq(WmMaterial::getIsCollection,dto.getIsCollection());
        }

        //按照用户查询
        lambdaQueryWrapper.eq(WmMaterial::getUserId,WmThreadLocalUtil.getUser().getId());

        //按照时间倒序
        lambdaQueryWrapper.orderByDesc(WmMaterial::getCreatedTime);


        page = page(page,lambdaQueryWrapper);

        //3.结果返回
        ResponseResult responseResult = new PageResponseResult(dto.getPage(),dto.getSize(),(int)page.getTotal());
        responseResult.setData(page.getRecords());
        return responseResult;
    }

    /**
     * 删除素材
     * 1. 只能删除自己的素材
     * 2. 先删数据库记录，再删 minio 里的图片文件
     * @param id 素材id
     * @return
     */
    @Override
    public ResponseResult delPicture(Integer id) {
        //1.参数校验
        if (id == null) {
            return ResponseResult.errorResult(AppHttpCodeEnum.PARAM_INVALID, "素材id不能为空");
        }
        //2.当前登录用户
        WmUser currentUser = WmThreadLocalUtil.getUser();
        if (currentUser == null || currentUser.getId() == null) {
            return ResponseResult.errorResult(AppHttpCodeEnum.NEED_LOGIN);
        }
        //3.素材是否存在
        WmMaterial wmMaterial = getById(id);
        if (wmMaterial == null) {
            return ResponseResult.errorResult(AppHttpCodeEnum.DATA_NOT_EXIST, "素材不存在");
        }
        //4.只能删除自己的素材，防止越权删别人的图
        if (!currentUser.getId().equals(wmMaterial.getUserId())) {
            return ResponseResult.errorResult(AppHttpCodeEnum.PARAM_INVALID, "无权操作他人的素材");
        }

        //5.1 先删minio中的文件
        try {
            if (StringUtils.isNotBlank(wmMaterial.getUrl())) {
                fileStorageService.delete(wmMaterial.getUrl());
            }
        } catch (Exception e) {
            log.warn("删除素材文件失败（不影响素材删除），id:{}，url:{}", id, wmMaterial.getUrl(), e);
        }
        //5.2 删除数据库记录
        removeById(id);

        //6 删除minio中的文件（delete 方法内部已捕获异常，文件不存在也不会影响接口返回）
        if (StringUtils.isNotBlank(wmMaterial.getUrl())) {
            fileStorageService.delete(wmMaterial.getUrl());
        }
        log.info("删除素材成功，id:{}，url:{}", id, wmMaterial.getUrl());

        return ResponseResult.okResult(AppHttpCodeEnum.SUCCESS);
    }

}
