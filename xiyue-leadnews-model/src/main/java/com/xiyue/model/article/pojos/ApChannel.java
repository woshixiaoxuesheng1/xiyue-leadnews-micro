package com.xiyue.model.article.pojos;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;

/**
 * <p>
 * APP 端频道（只读视图，数据来源仍是 wm_channel）
 * </p>
 * 频道维护在自媒体端，APP 端只需要读，因此单独建一个只读实体，
 * 避免 article 服务直接依赖 wemedia 模块的写模型。
 * <p>
 * 本项目把自媒体库和文章库拆成了两个 schema（leadnews_wemedia / leadnews_article），
 * 两者在同一个 MySQL 实例上，所以这里用全限定表名跨库读取；
 * 如果部署时两者同库，把前缀去掉即可。
 *
 * @author xiyue
 */
@Data
@TableName("leadnews_wemedia.wm_channel")
public class ApChannel implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * 频道名称
     */
    private String name;

    /**
     * 频道描述
     */
    private String description;

    /**
     * 是否默认频道：1 默认，0 非默认
     */
    @TableField("is_default")
    private Boolean isDefault;

    /**
     * 是否启用：1 启用，0 禁用
     */
    private Boolean status;

    /**
     * 排序
     */
    private Integer ord;
}
