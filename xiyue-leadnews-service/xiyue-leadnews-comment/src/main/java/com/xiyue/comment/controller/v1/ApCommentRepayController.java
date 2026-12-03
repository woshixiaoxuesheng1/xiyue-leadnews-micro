package com.xiyue.comment.controller.v1;

import com.xiyue.comment.service.ApCommentRepayService;
import com.xiyue.model.comment.dtos.CommentLikeDto;
import com.xiyue.model.comment.dtos.CommentLoadDto;
import com.xiyue.model.comment.dtos.CommentSaveDto;
import com.xiyue.model.common.dtos.ResponseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * app 端文章评论回复
 *
 * @author xiyue
 */
@RestController
@RequestMapping("/api/v1/comment_repay")
@Api(value = "app端评论回复", tags = "comment_repay", description = "评论回复")
public class ApCommentRepayController {

    @Autowired
    private ApCommentRepayService apCommentRepayService;

    @PostMapping("/load")
    @ApiOperation("分页加载评论回复")
    public ResponseResult load(@RequestBody CommentLoadDto dto) {
        return apCommentRepayService.load(dto);
    }

    @PostMapping("/like")
    @ApiOperation("回复点赞/取消点赞")
    public ResponseResult like(@RequestBody CommentLikeDto dto) {
        return apCommentRepayService.like(dto);
    }

    @PostMapping("/save")
    @ApiOperation("发表回复")
    public ResponseResult save(@RequestBody CommentSaveDto dto) {
        return apCommentRepayService.save(dto);
    }
}
