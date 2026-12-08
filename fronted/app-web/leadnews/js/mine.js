/**
 * 习悦头条 · 我的（收藏 / 点赞 / 浏览历史 / 评论 / 关注 / 粉丝）
 *
 * 数据来源：
 *   GET  /user/api/v1/user/statistics        关注/粉丝/收藏/点赞/评论数
 *   POST /article/api/v1/my/collections      我的收藏
 *   POST /article/api/v1/my/likes            我点赞的文章
 *   POST /article/api/v1/my/history          我的浏览历史
 *   POST /comment/api/v1/comment/mine        我的评论
 *   POST /user/api/v1/user/follows           我关注的作者
 *   POST /user/api/v1/user/fans              我的粉丝
 *
 * 页面有两个视图：main（四个内容 tab）与二级的人物列表（关注 / 粉丝），
 * 每个 key 都独立缓存分页状态，来回切换不重复请求。
 */
(function () {
    'use strict';

    var API_BASE = window.API_BASE || '/app';
    var PAGE_SIZE = 10;
    var REQUEST_TIMEOUT = 10000;

    // 详情页地址，线上可通过 window.DETAIL_BASE 覆盖为 MinIO 静态页
    var DETAIL_BASE = window.DETAIL_BASE || '/leadnews/demo.html';

    var URLS = {
        statistics: '/user/api/v1/user/statistics'
    };

    // 列表 key -> 接口，key 同时作为分页缓存的键
    var LIST_URLS = {
        collections: '/article/api/v1/my/collections',
        likes: '/article/api/v1/my/likes',
        history: '/article/api/v1/my/history',
        comments: '/comment/api/v1/comment/mine',
        follows: '/user/api/v1/user/follows',
        fans: '/user/api/v1/user/fans'
    };

    var TABS = [
        {key: 'collections', label: '收藏', empty: '还没有收藏任何文章'},
        {key: 'likes', label: '点赞', empty: '还没有点赞过文章'},
        {key: 'history', label: '历史', empty: '还没有浏览记录'},
        {key: 'comments', label: '评论', empty: '还没有发表过评论'}
    ];

    var PLACEHOLDER = 'data:image/svg+xml;utf8,' + encodeURIComponent(
        '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 200 150">'
        + '<rect width="200" height="150" fill="#f2f3f5"/>'
        + '<circle cx="100" cy="62" r="18" fill="#dcdfe4"/>'
        + '<path d="M62 118l24-30 18 22 14-16 20 24z" fill="#dcdfe4"/>'
        + '</svg>'
    );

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

    function readStorage(key) {
        try {
            return window.localStorage ? (window.localStorage.getItem(key) || '') : '';
        } catch (e) {
            return '';
        }
    }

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

    function parseImages(raw) {
        if (!raw) {
            return [];
        }
        if (Object.prototype.toString.call(raw) === '[object Array]') {
            return raw.filter(Boolean);
        }
        var str = String(raw).trim();
        if (!str) {
            return [];
        }
        if (str.charAt(0) === '[') {
            try {
                var arr = JSON.parse(str);
                if (Object.prototype.toString.call(arr) === '[object Array]') {
                    return arr.filter(Boolean);
                }
            } catch (e) {
                // 落回逗号分隔解析
            }
        }
        return str.split(',').map(function (item) {
            return item.trim();
        }).filter(Boolean);
    }

    function parseTime(value) {
        if (value === null || value === undefined || value === '') {
            return 0;
        }
        if (typeof value === 'number') {
            return value;
        }
        var ts = new Date(value).getTime();
        return isNaN(ts) ? 0 : ts;
    }

    function timeText(value) {
        var ts = parseTime(value);
        if (!ts) {
            return '';
        }
        var diff = new Date().getTime() - ts;
        if (diff < 60 * 1000) {
            return '刚刚';
        }
        if (diff < 60 * 60 * 1000) {
            return Math.floor(diff / 60000) + ' 分钟前';
        }
        if (diff < 24 * 60 * 60 * 1000) {
            return Math.floor(diff / 3600000) + ' 小时前';
        }
        if (diff < 48 * 60 * 60 * 1000) {
            return '昨天';
        }
        var date = new Date(ts);
        var pad = function (n) {
            return n < 10 ? '0' + n : '' + n;
        };
        var now = new Date();
        if (date.getFullYear() === now.getFullYear()) {
            return (date.getMonth() + 1) + '-' + pad(date.getDate());
        }
        return date.getFullYear() + '-' + pad(date.getMonth() + 1) + '-' + pad(date.getDate());
    }

    function normalizeArticle(raw) {
        var images = parseImages(raw.images);
        var layout = raw.layout === null || raw.layout === undefined ? 0 : Number(raw.layout);
        if (layout === 1 && !images.length) {
            layout = 0;
        }
        if (layout > 1) {
            layout = images.length ? Math.min(images.length, 3) : 0;
        }
        return {
            id: raw.id,
            title: raw.title || '',
            authorName: raw.authorName || '习悦用户',
            images: images.slice(0, 3),
            layout: layout,
            timeText: timeText(raw.actionTime)
        };
    }

    function normalizeComment(raw) {
        return {
            id: raw.id,
            articleId: raw.articleId,
            articleTitle: raw.articleTitle || '',
            content: raw.content || '',
            likes: raw.likes || 0,
            reply: raw.reply || 0,
            timeText: timeText(raw.createdTime)
        };
    }

    function normalizeRelation(raw) {
        var name = raw.name || ('用户' + raw.id);
        return {
            id: raw.id,
            name: name,
            image: raw.image || '',
            initial: name.charAt(0).toUpperCase(),
            timeText: timeText(raw.createdTime)
        };
    }

    function normalizeBy(key, raw) {
        if (key === 'comments') {
            return normalizeComment(raw);
        }
        if (key === 'follows' || key === 'fans') {
            return normalizeRelation(raw);
        }
        return normalizeArticle(raw);
    }

    /* ==================== 请求 ==================== */

    var TOKEN = getQuery('token') || readStorage('leadnews_token');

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
        var error = new Error(body.errorMessage || '加载失败');
        if (body.code === 1) {
            error.needLogin = true;
        }
        return Promise.reject(error);
    }, function (error) {
        var err = new Error('网络异常，请稍后重试');
        if (error && error.response && error.response.status === 401) {
            err.message = '登录已过期';
            err.needLogin = true;
        }
        return Promise.reject(err);
    });

    /* ==================== 列表状态 ==================== */

    // key -> {list, pageNum, finished, total}
    var feeds = {};

    function feedOf(key) {
        if (!feeds[key]) {
            feeds[key] = {list: [], pageNum: 0, finished: false, total: 0};
        }
        return feeds[key];
    }

    /* ==================== 页面 ==================== */

    if (window.Vue && window.vant && !window.__vantInstalled) {
        try {
            Vue.use(window.vant);
            window.__vantInstalled = true;
        } catch (e) {
            // vant UMD 会自动注册，重复注册失败可忽略
        }
    }

    new Vue({
        el: '#app',

        data: {
            tabs: TABS,
            activeTab: 0,
            // main：四个内容 tab；follows / fans：人物列表二级视图
            view: 'main',
            loggedIn: false,
            ready: false,
            user: {},
            stats: [
                {key: 'follow', label: '关注', value: 0},
                {key: 'fan', label: '粉丝', value: 0},
                {key: 'collection', label: '收藏', value: 0},
                {key: 'like', label: '点赞', value: 0},
                {key: 'comment', label: '评论', value: 0}
            ],
            list: [],
            loading: false,
            finished: false,
            refreshing: false,
            loadError: false,
            seq: 0
        },

        computed: {
            initial: function () {
                var name = this.user.name || '';
                return name ? name.charAt(0).toUpperCase() : '习';
            },
            currentKey: function () {
                if (this.view !== 'main') {
                    return this.view;
                }
                return this.tabs[this.activeTab].key;
            },
            viewTitle: function () {
                return this.view === 'follows' ? '我关注的' : '我的粉丝';
            },
            emptyText: function () {
                if (this.view === 'follows') {
                    return '还没有关注任何作者';
                }
                if (this.view === 'fans') {
                    return '还没有粉丝';
                }
                return this.tabs[this.activeTab].empty;
            },
            actionLabel: function () {
                if (this.currentKey === 'likes') {
                    return '点赞于';
                }
                if (this.currentKey === 'history') {
                    return '浏览于';
                }
                return '收藏于';
            }
        },

        created: function () {
            if (!TOKEN) {
                this.ready = true;
                return;
            }
            this.bootstrap();
        },

        methods: {
            bootstrap: function () {
                var self = this;
                this.loadStatistics().then(function (ok) {
                    self.ready = true;
                    if (ok) {
                        self.refreshCurrent();
                    }
                });
            },

            loadStatistics: function () {
                var self = this;
                return http.get(URLS.statistics).then(function (data) {
                    data = data || {};
                    self.loggedIn = true;
                    self.user = {id: data.id, name: data.name, image: data.image || ''};
                    self.stats = [
                        {key: 'follow', label: '关注', value: data.follow || 0},
                        {key: 'fan', label: '粉丝', value: data.fan || 0},
                        {key: 'collection', label: '收藏', value: data.collection || 0},
                        {key: 'like', label: '点赞', value: data.like || 0},
                        {key: 'comment', label: '评论', value: data.comment || 0}
                    ];
                    return true;
                }).catch(function (e) {
                    self.loggedIn = false;
                    self.user = {};
                    if (!(e && e.needLogin)) {
                        toast(e.message || '加载失败');
                    }
                    return false;
                });
            },

            /* ---------- 视图切换 ---------- */

            refreshCurrent: function () {
                var state = feedOf(this.currentKey);
                this.seq++;
                this.list = state.list;
                this.finished = state.finished;
                this.loadError = false;
                this.loading = false;
                window.scrollTo(0, 0);
                if (!state.list.length && !state.finished) {
                    this.fetchPage('init');
                }
            },

            switchTab: function (index) {
                if (this.view === 'main' && index === this.activeTab && this.list.length) {
                    return;
                }
                this.view = 'main';
                this.activeTab = index;
                this.refreshCurrent();
            },

            handleStatClick: function (key) {
                if (!this.loggedIn) {
                    toast('登录后可查看');
                    return;
                }
                if (key === 'follow') {
                    this.openView('follows');
                } else if (key === 'fan') {
                    this.openView('fans');
                } else if (key === 'collection') {
                    this.switchTab(0);
                } else if (key === 'like') {
                    this.switchTab(1);
                } else if (key === 'comment') {
                    this.switchTab(3);
                }
            },

            openView: function (name) {
                if (this.view === name) {
                    return;
                }
                this.view = name;
                this.refreshCurrent();
            },

            backToMain: function () {
                if (this.view === 'main') {
                    return;
                }
                this.view = 'main';
                this.refreshCurrent();
            },

            /* ---------- 列表 ---------- */

            fetchPage: function (mode) {
                var self = this;
                var key = this.currentKey;
                var state = feedOf(key);
                var seq = this.seq;

                if (mode === 'more' && state.finished) {
                    this.loading = false;
                    this.finished = true;
                    return;
                }

                var pageNum = mode === 'more' ? state.pageNum + 1 : 1;
                this.loading = true;

                http.post(LIST_URLS[key], {pageNum: pageNum, pageSize: PAGE_SIZE}).then(function (data) {
                    if (seq !== self.seq) {
                        return;
                    }
                    data = data || {};
                    var rows = (data.list || []).map(function (raw) {
                        return normalizeBy(key, raw);
                    });
                    if (mode !== 'more') {
                        state.list.splice(0, state.list.length);
                    }
                    state.list.push.apply(state.list, rows);
                    state.pageNum = pageNum;
                    state.total = data.total || state.list.length;
                    state.finished = state.list.length >= state.total || rows.length < PAGE_SIZE;

                    self.list = state.list;
                    self.finished = state.finished;
                    self.loadError = false;
                }).catch(function (e) {
                    if (seq !== self.seq) {
                        return;
                    }
                    if (e && e.needLogin) {
                        self.loggedIn = false;
                        self.ready = true;
                        return;
                    }
                    self.loadError = mode === 'more';
                    toast(e.message || '加载失败');
                }).then(function () {
                    if (seq === self.seq) {
                        self.loading = false;
                        self.refreshing = false;
                    }
                });
            },

            onLoad: function () {
                this.fetchPage('more');
            },

            onRefresh: function () {
                var state = feedOf(this.currentKey);
                state.finished = false;
                state.pageNum = 0;
                this.finished = false;
                this.fetchPage('init');
            },

            /* ---------- 交互 ---------- */

            openArticle: function (item) {
                this.openArticleById(item.id);
            },

            openArticleById: function (articleId) {
                if (!articleId) {
                    return;
                }
                var separator = DETAIL_BASE.indexOf('?') >= 0 ? '&' : '?';
                var url = DETAIL_BASE + separator + 'articleId=' + encodeURIComponent(articleId);
                if (TOKEN) {
                    url += '&token=' + encodeURIComponent(TOKEN);
                }
                window.location.href = url;
            },

            goHome: function () {
                var url = '/leadnews/index.html';
                if (TOKEN) {
                    url += '?token=' + encodeURIComponent(TOKEN);
                }
                window.location.href = url;
            },

            onImgError: function (event) {
                var img = event.target;
                if (!img || img.getAttribute('data-fallback') === '1') {
                    return;
                }
                img.setAttribute('data-fallback', '1');
                img.src = PLACEHOLDER;
            },

            onAvatarError: function (event) {
                var img = event.target;
                if (img) {
                    img.style.display = 'none';
                }
            }
        }
    });
})();
