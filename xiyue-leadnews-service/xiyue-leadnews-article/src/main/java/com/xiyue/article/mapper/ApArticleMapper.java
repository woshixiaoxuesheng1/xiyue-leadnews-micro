package com.xiyue.article.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiyue.model.article.dtos.ArticleHomeDto;
import com.xiyue.model.article.pojos.ApArticle;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

@Mapper
public interface ApArticleMapper extends BaseMapper<ApArticle> {

    public List<ApArticle> loadArticleList(@Param("dto") ArticleHomeDto dto, @Param("type") Short type);


    public List<ApArticle> findArticleListByLast5Days(@Param("dayParam") Date dayParam);
}