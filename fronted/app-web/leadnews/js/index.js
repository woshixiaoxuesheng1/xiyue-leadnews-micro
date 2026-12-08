/**
 * 习悦头条 · 文章详情页（app 内嵌 webview）
 *
 * 页面由 article 服务通过 Freemarker 渲染为静态页，app 打开静态页时以 query 形式
 * 透传 token / articleId / 作者与标题等信息，本脚本负责页面交互并与后端联调。
 *
 * 依赖：vue.min.js、vant.min.js、axios.min.js（同目录）
 * 接口约定：全部走 nginx 的 /app 前缀 -> app 网关 -> 具体微服务
 */
(function () {
    'use strict';

    /* ==================== 运行时配置 ==================== */

    // nginx 将 /app/ 反向代理到 app 网关，网关按 /{service}/** 路由
    var API_BASE = window.API_BASE || '/app';
    var PAGE_SIZE = 10;
    var REQUEST_TIMEOUT = 10000;

    var URLS = {
        // 文章
        loadArticleInfo: '/article/api/v1/article/load_article_info',
        loadArticleBehavior: '/article/api/v1/article/load_article_behavior',
        collection: '/article/api/v1/collection_behavior',
        // 行为
        likes: '/behavior/api/v1/likes_behavior',
        unlikes: '/behavior/api/v1/un_likes_behavior',
        read: '/behavior/api/v1/read_behavior',
        share: '/behavior/api/v1/share_behavior',
        // 关注
        follow: '/user/api/v1/user/user_follow',
        // 评论
        commentLoad: '/comment/api/v1/comment/load',
        commentSave: '/comment/api/v1/comment/save',
        commentLike: '/comment/api/v1/comment/like',
        // 评论回复
        repayLoad: '/comment/api/v1/comment_repay/load',
        repaySave: '/comment/api/v1/comment_repay/save',
        repayLike: '/comment/api/v1/comment_repay/like'
    };

    /* ==================== 工具方法 ==================== */

    function getQuery(name) {
        var search = window.location.search || '';
        if (search.charAt(0) === '?') {
            search = search.substring(1);
        }
        if (!search) {
            return '';
        }
        var pairs = search.split('&');
        for (var i = 0; i < pairs.length; i++) {
            var kv = pairs[i].split('=');
            if (decodeURIComponent(kv[0]) === name) {
                return decodeURIComponent((kv[1] || '').replace(/\+/g, ' '));
            }
        }
        return '';
    }

    /** 解析 JWT payload，用于脱离网关直连服务调试时补 userId 头 */
    function parseJwtPayload(token) {
        try {
            var seg = token.split('.')[1];
            if (!seg) {
                return null;
            }
            seg = seg.replace(/-/g, '+').replace(/_/g, '/');
            while (seg.length % 4 !== 0) {
                seg += '=';
            }
            var json = decodeURIComponent(
                window.atob(seg).split('').map(function (c) {
                    return '%' + ('00' + c.charCodeAt(0).toString(16)).slice(-2);
                }).join('')
            );
            return JSON.parse(json);
        } catch (e) {
            return null;
        }
    }

    function toast(message) {
        if (window.vant && vant.Toast) {
            vant.Toast(message);
        } else {
            console.log('[toast]', message);
        }
    }

    function formatDateTime(value) {
        if (!value) {
            return '';
        }
        var date = value instanceof Date ? value : new Date(value);
        if (isNaN(date.getTime())) {
            return '';
        }
        var pad = function (n) {
            return n < 10 ? '0' + n : '' + n;
        };
        return date.getFullYear() + '-' + pad(date.getMonth() + 1) + '-' + pad(date.getDate())
            + ' ' + pad(date.getHours()) + ':' + pad(date.getMinutes());
    }

    /* ==================== 请求封装 ==================== */

    var TOKEN = getQuery('token');

    var http = axios.create({
        baseURL: API_BASE,
        timeout: REQUEST_TIMEOUT,
        headers: {'Content-Type': 'application/json'}
    });

    http.interceptors.request.use(function (config) {
        if (TOKEN) {
            config.headers.token = TOKEN;
            var payload = parseJwtPayload(TOKEN);
            if (payload && payload.id !== undefined) {
                // 网关会覆盖该头；直连服务调试时用于还原登录用户
                config.headers.userId = String(payload.id);
            }
        }
        return config;
    });

    http.interceptors.response.use(function (response) {
        var body = response.data;
        if (!body || body.code === undefined) {
            return Promise.reject(new Error('响应格式异常'));
        }
        if (body.code === 200) {
            return body.data;
        }
        var message = body.errorMessage || '操作失败';
        if (body.code === 1) {
            toast('请先在 app 内登录');
        }
        return Promise.reject(new Error(message));
    }, function (error) {
        if (error.response && error.response.status === 401) {
            toast('登录已失效，请重新登录');
        } else {
            toast('网络异常，请稍后重试');
        }
        return Promise.reject(error);
    });

    function post(url, data) {
        return http.post(url, data || {});
    }

    /* ==================== 页面逻辑 ==================== */

    var articleId = getQuery('articleId');
    var authorId = getQuery('authorId');

    // 过滤器需在实例化之前注册，否则首屏渲染取不到
    Vue.filter('timestampToDateTime', formatDateTime);

    new Vue({
        el: '#app',
        data: function () {
            return {
                articleId: articleId,
                authorId: authorId,
                title: getQuery('title'),
                authorName: getQuery('authorName'),
                publishTime: getQuery('publishTime'),
                contents: [],

                relation: {
                    islike: false,
                    isunlike: false,
                    iscollection: false,
                    isfollow: false
                },

                likeLoading: false,
                unlikeLoading: false,
                collectionLoading: false,
                followLoading: false,

                comments: [],
                commentsLoading: false,
                commentsFinished: false,
                commentPageNum: 1,
                commentValue: '',

                showPopup: false,
                currentCommentId: null,
                commentReplies: [],
                commentRepliesLoading: false,
                commentRepliesFinished: false,
                commentReplyPageNum: 1,
                commentReplyValue: ''
            };
        },

        created: function () {
            this.commentFetching = false;
            this.replyFetching = false;
            this.loadArticleInfo();
            this.loadArticleBehavior();
            this.reportRead(1, 0, 0);
            this.bindReadReport();
            // van-list 在内容未撑满屏幕时不会自动 check，这里显式拉首页评论
            this.onLoadArticleComments();
        },

        methods: {
            /* ---------- 返回首页 ---------- */
            handleBack: function () {
                // 同源跳转（首页 -> 详情）直接用浏览器历史
                var referrer = document.referrer || '';
                if (referrer && referrer.indexOf(window.location.host) >= 0) {
                    window.history.back();
                    return;
                }
                if (window.history.length > 1) {
                    window.history.back();
                    return;
                }
                // 从 app 直接打开静态页时没有历史，回首页
                var url = window.APP_HOME || '/leadnews/index.html';
                if (TOKEN) {
                    url += '?token=' + encodeURIComponent(TOKEN);
                }
                window.location.href = url;
            },

            /* ---------- 行为关系回填 ---------- */
            applyRelation: function (relation) {
                if (!relation) {
                    return;
                }
                this.relation.islike = !!relation.islike;
                this.relation.isunlike = !!relation.isunlike;
                this.relation.iscollection = !!relation.iscollection;
                this.relation.isfollow = !!relation.isfollow;
            },

            /* ---------- 文章信息 ---------- */
            loadArticleInfo: function () {
                if (!this.articleId) {
                    return;
                }
                var self = this;
                post(URLS.loadArticleInfo, {articleId: this.articleId}).then(function (data) {
                    if (!data) {
                        return;
                    }
                    // query 里没带标题/作者时（例如从首页直接跳转）以接口数据为准
                    if (data.title) {
                        self.title = data.title;
                    }
                    if (data.authorName) {
                        self.authorName = data.authorName;
                    }
                    if (data.publishTime) {
                        self.publishTime = data.publishTime;
                    }
                    if (data.authorId !== undefined && data.authorId !== null) {
                        self.authorId = String(data.authorId);
                    }
                    // 本地离线预览页没有服务端渲染正文，用接口返回的内容块填充
                    if (window.DYNAMIC_CONTENT && data.content && data.content.length) {
                        self.contents = data.content;
                    }
                    if (data.relation) {
                        self.applyRelation(data.relation);
                    }
                }).catch(function () {
                    // 文章信息拿不到时保留 query 里的兜底值，不打断页面
                });
            },

            /* ---------- 文章行为回显 ---------- */
            loadArticleBehavior: function () {
                if (!this.articleId) {
                    return;
                }
                var self = this;
                post(URLS.loadArticleBehavior, {articleId: this.articleId}).then(function (data) {
                    if (!data) {
                        return;
                    }
                    self.applyRelation(data);
                }).catch(function () {
                    // 回显失败不阻断阅读
                });
            },

            /* ---------- 点赞 ---------- */
            handleClickArticleLike: function () {
                var self = this;
                var operation = this.relation.islike ? 1 : 0;
                this.likeLoading = true;
                post(URLS.likes, {
                    articleId: this.articleId,
                    type: 0,
                    operation: operation
                }).then(function () {
                    self.relation.islike = !self.relation.islike;
                    if (self.relation.islike) {
                        self.relation.isunlike = false;
                    }
                    toast(self.relation.islike ? '已点赞' : '已取消点赞');
                }).catch(function (e) {
                    toast(e.message || '操作失败');
                }).then(function () {
                    self.likeLoading = false;
                });
            },

            /* ---------- 不喜欢 ---------- */
            handleClickArticleUnlike: function () {
                var self = this;
                var operation = this.relation.isunlike ? 1 : 0;
                this.unlikeLoading = true;
                post(URLS.unlikes, {
                    articleId: this.articleId,
                    type: operation
                }).then(function () {
                    self.relation.isunlike = !self.relation.isunlike;
                    if (self.relation.isunlike) {
                        self.relation.islike = false;
                    }
                    toast(self.relation.isunlike ? '将减少此类推荐' : '已取消');
                }).catch(function (e) {
                    toast(e.message || '操作失败');
                }).then(function () {
                    self.unlikeLoading = false;
                });
            },

            /* ---------- 收藏 ---------- */
            handleClickArticleCollection: function () {
                var self = this;
                var operation = this.relation.iscollection ? 1 : 0;
                this.collectionLoading = true;
                post(URLS.collection, {
                    entryId: this.articleId,
                    type: 0,
                    operation: operation
                }).then(function () {
                    self.relation.iscollection = !self.relation.iscollection;
                    toast(self.relation.iscollection ? '已收藏' : '已取消收藏');
                }).catch(function (e) {
                    toast(e.message || '操作失败');
                }).then(function () {
                    self.collectionLoading = false;
                });
            },

            /* ---------- 关注作者 ---------- */
            handleClickArticleFollow: function () {
                var self = this;
                if (!this.authorId) {
                    toast('作者信息缺失');
                    return;
                }
                var operation = this.relation.isfollow ? 1 : 0;
                this.followLoading = true;
                post(URLS.follow, {
                    authorId: this.authorId,
                    operation: operation,
                    articleId: this.articleId
                }).then(function () {
                    self.relation.isfollow = !self.relation.isfollow;
                    toast(self.relation.isfollow ? '已关注' : '已取消关注');
                }).catch(function (e) {
                    toast(e.message || '操作失败');
                }).then(function () {
                    self.followLoading = false;
                });
            },

            /* ---------- 分享 ---------- */
            handleClickArticleShare: function () {
                var self = this;
                post(URLS.share, {articleId: this.articleId, type: 4}).then(function () {
                    var link = window.location.href;
                    if (navigator.clipboard && navigator.clipboard.writeText) {
                        navigator.clipboard.writeText(link);
                    }
                    toast('链接已复制');
                }).catch(function () {
                    toast('分享失败');
                });
            },

            /* ---------- 阅读上报 ---------- */
            reportRead: function (count, duration, percentage) {
                if (!this.articleId) {
                    return;
                }
                post(URLS.read, {
                    articleId: this.articleId,
                    count: count || 1,
                    readDuration: duration || 0,
                    percentage: percentage || 0,
                    loadDuration: 0
                }).catch(function () {
                    // 上报失败静默
                });
            },

            bindReadReport: function () {
                var self = this;
                var startTime = Date.now();
                var reported = false;
                var onLeave = function () {
                    if (reported) {
                        return;
                    }
                    reported = true;
                    var duration = Math.max(1, Math.round((Date.now() - startTime) / 1000));
                    var doc = document.documentElement;
                    var total = Math.max(doc.scrollHeight - window.innerHeight, 1);
                    var percent = Math.min(100, Math.round((window.pageYOffset || doc.scrollTop) / total * 100));
                    self.reportRead(1, duration, percent);
                };
                document.addEventListener('visibilitychange', function () {
                    if (document.visibilityState === 'hidden') {
                        onLeave();
                    }
                });
                window.addEventListener('pagehide', onLeave);
            },

            /* ---------- 评论列表 ---------- */
            onLoadArticleComments: function () {
                var self = this;
                if (this.commentFetching) {
                    return;
                }
                if (!this.articleId) {
                    this.commentsLoading = false;
                    this.commentsFinished = true;
                    return;
                }
                this.commentFetching = true;
                post(URLS.commentLoad, {
                    articleId: this.articleId,
                    pageNum: this.commentPageNum,
                    pageSize: PAGE_SIZE
                }).then(function (data) {
                    var list = (data && data.list) || [];
                    self.comments = self.comments.concat(list);
                    self.commentPageNum += 1;
                    self.commentsFinished = list.length < PAGE_SIZE;
                }).catch(function () {
                    self.commentsFinished = true;
                }).then(function () {
                    self.commentFetching = false;
                    self.commentsLoading = false;
                });
            },

            handleScrollIntoCommentView: function () {
                var node = document.querySelector('.article-comment');
                if (node) {
                    node.scrollIntoView({behavior: 'smooth', block: 'start'});
                }
            },

            /* ---------- 发表评论 ---------- */
            handleSaveComment: function () {
                var self = this;
                var content = (this.commentValue || '').trim();
                if (!content) {
                    toast('评论内容不能为空');
                    return;
                }
                post(URLS.commentSave, {
                    articleId: this.articleId,
                    content: content
                }).then(function (data) {
                    self.commentValue = '';
                    self.comments.unshift({
                        id: data.id,
                        authorName: '我',
                        content: content,
                        likes: 0,
                        reply: 0,
                        operation: 1,
                        createdTime: data.createdTime || new Date()
                    });
                    toast('评论成功');
                }).catch(function (e) {
                    toast(e.message || '评论失败');
                });
            },

            /* ---------- 评论点赞 ---------- */
            handleClickCommentLike: function (item) {
                if (!item || !item.id) {
                    return;
                }
                var self = this;
                var liked = item.operation === 0;
                post(URLS.commentLike, {
                    commentId: item.id,
                    operation: liked ? 1 : 0
                }).then(function () {
                    item.operation = liked ? 1 : 0;
                    item.likes = Math.max(0, (item.likes || 0) + (liked ? -1 : 1));
                }).catch(function (e) {
                    toast(e.message || '操作失败');
                });
            },

            /* ---------- 评论回复 ---------- */
            showCommentRepliesPopup: function (commentId) {
                if (!commentId) {
                    return;
                }
                var self = this;
                this.currentCommentId = commentId;
                this.commentReplies = [];
                this.commentReplyPageNum = 1;
                this.commentRepliesFinished = false;
                this.commentReplyValue = '';
                this.showPopup = true;
                // 弹层内的 van-list 同样不会自动 check，打开即拉首页回复
                this.$nextTick(function () {
                    self.onLoadCommentReplies();
                });
            },

            onLoadCommentReplies: function () {
                var self = this;
                if (this.replyFetching) {
                    return;
                }
                if (!this.currentCommentId) {
                    this.commentRepliesLoading = false;
                    this.commentRepliesFinished = true;
                    return;
                }
                this.replyFetching = true;
                post(URLS.repayLoad, {
                    commentId: this.currentCommentId,
                    pageNum: this.commentReplyPageNum,
                    pageSize: PAGE_SIZE
                }).then(function (data) {
                    var list = (data && data.list) || [];
                    self.commentReplies = self.commentReplies.concat(list);
                    self.commentReplyPageNum += 1;
                    self.commentRepliesFinished = list.length < PAGE_SIZE;
                }).catch(function () {
                    self.commentRepliesFinished = true;
                }).then(function () {
                    self.replyFetching = false;
                    self.commentRepliesLoading = false;
                });
            },

            handleSaveCommentReply: function () {
                var self = this;
                var content = (this.commentReplyValue || '').trim();
                if (!content) {
                    toast('回复内容不能为空');
                    return;
                }
                post(URLS.repaySave, {
                    commentId: this.currentCommentId,
                    content: content
                }).then(function (data) {
                    self.commentReplyValue = '';
                    self.commentReplies.unshift({
                        id: data.id,
                        authorName: '我',
                        content: content,
                        likes: 0,
                        operation: 1,
                        createdTime: data.createdTime || new Date()
                    });
                    var target = self.comments.filter(function (c) {
                        return c.id === self.currentCommentId;
                    })[0];
                    if (target) {
                        target.reply = (target.reply || 0) + 1;
                    }
                    toast('回复成功');
                }).catch(function (e) {
                    toast(e.message || '回复失败');
                });
            },

            handleClickCommentReplyLike: function (item) {
                if (!item || !item.id) {
                    return;
                }
                var liked = item.operation === 0;
                post(URLS.repayLike, {
                    commentRepayId: item.id,
                    operation: liked ? 1 : 0
                }).then(function () {
                    item.operation = liked ? 1 : 0;
                    item.likes = Math.max(0, (item.likes || 0) + (liked ? -1 : 1));
                }).catch(function (e) {
                    toast(e.message || '操作失败');
                });
            }
        }
    });
})();
