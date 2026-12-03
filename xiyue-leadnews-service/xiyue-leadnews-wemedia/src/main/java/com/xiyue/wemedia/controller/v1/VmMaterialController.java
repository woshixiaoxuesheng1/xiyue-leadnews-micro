package com.xiyue.wemedia.controller.v1;


import com.xiyue.model.common.dtos.ResponseResult;
import com.xiyue.model.wemedia.dtos.WmMaterialDto;
import com.xiyue.wemedia.service.WmMaterialService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/material")
public class VmMaterialController {
    @Autowired
    private WmMaterialService WmMaterialService;
    /**
     * 上传图片
     * @param multipartFile
     * @return
     */
    @PostMapping("/upload_picture")
    public ResponseResult uploadPicture(@RequestParam("multipartFile") MultipartFile multipartFile){

        return WmMaterialService.uploadPicture(multipartFile);
    }

    // 列表查看
    @PostMapping("/list")
    public ResponseResult findList(@RequestBody WmMaterialDto dto){
        return WmMaterialService.findList(dto);
    }

    /**
     * 删除素材
     * 前端调用：GET /wemedia/api/v1/material/del_picture/{id}
     */
    @GetMapping("/del_picture/{id}")
    public ResponseResult delPicture(@PathVariable("id") Integer id){
        return WmMaterialService.delPicture(id);
    }
}
