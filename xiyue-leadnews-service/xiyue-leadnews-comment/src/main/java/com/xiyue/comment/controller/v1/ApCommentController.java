package com.xiyue.comment.controller.v1;

import com.xiyue.comment.service.ApCommentService;
import com.xiyue.model.comment.dtos.CommentLikeDto;
import com.xiyue.model.comment.dtos.CommentLoadDto;
import com.xiyue.model.comment.dtos.CommentSaveDto;
import com.xiyue.model.common.dtos.PageDto;
import com.xiyue.model.common.dtos.ResponseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * app 端文章评论
 *
 * @author xiyue
 */
@RestController
@RequestMapping("/api/v1/comment")
@Api(value = "app端文章评论", tags = "comment", description = "文章评论")
public class ApCommentController {

    @Autowired
    private ApCommentService apCommentService;

    @PostMapping("/load")
    @ApiOperation("分页加载文章评论")
    public ResponseResult load(@RequestBody CommentLoadDto dto) {
        return apCommentService.load(dto);
    }

    @PostMapping("/like")
    @ApiOperation("评论点赞/取消点赞")
    public ResponseResult like(@RequestBody CommentLikeDto dto) {
        return apCommentService.like(dto);
    }

    @PostMapping("/save")
    @ApiOperation("发表评论")
    public ResponseResult save(@RequestBody CommentSaveDto dto) {
        return apCommentService.save(dto);
    }

    @PostMapping("/mine")
    @ApiOperation("我的评论")
    public ResponseResult mine(@RequestBody(required = false) PageDto dto) {
        return apCommentService.mine(dto);
    }
}
