package com.xiyue.behavior.service;

/**
 * 文章行为持久化（Redis 做幂等快判，DB 做持久与统计）
 *
 * @author xiyue
 */
public interface BehaviorRecordService {

    /**
     * 记录一次「开关型」行为（点赞、不喜欢、收藏、转发、分享）
     *
     * @param userId      用户id
     * @param articleId   文章id
     * @param behaviorType 行为类型
     * @param operation   0 添加 1 取消
     */
    void record(Integer userId, Long articleId, short behaviorType, short operation);

    /**
     * 以数据库为准切换「开关型」行为状态，并返回状态是否真的发生了变化。
     * <p>
     * 依赖 ap_article_behavior 的唯一索引 (user_id, article_id, behavior_type) 保证并发安全，
     * 调用方据此决定是否同步计数，避免 Redis 失效或重复提交导致计数被重复累加。
     *
     * @param userId       用户id
     * @param articleId    文章id
     * @param behaviorType 行为类型
     * @param operation    0 添加 1 取消
     * @return true 表示状态发生了翻转（需要同步计数）；false 表示已是目标状态，无需处理
     */
    boolean switchState(Integer userId, Long articleId, short behaviorType, short operation);

    /**
     * 累加「次数型」行为（阅读、展现）
     *
     * @param userId       用户id
     * @param articleId    文章id
     * @param behaviorType 行为类型
     * @param count        本次增量
     */
    void increase(Integer userId, Long articleId, short behaviorType, int count);

    /**
     * 是否存在有效行为记录
     */
    boolean exists(Integer userId, Long articleId, short behaviorType);
}
