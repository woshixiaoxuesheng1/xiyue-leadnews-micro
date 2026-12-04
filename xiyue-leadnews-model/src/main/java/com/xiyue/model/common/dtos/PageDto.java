package com.xiyue.model.common.dtos;

import lombok.Data;

import java.io.Serializable;

/**
 * 通用分页参数（只含页码与每页条数）
 *
 * @author xiyue
 */
@Data
public class PageDto implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer pageNum;

    private Integer pageSize;
}
