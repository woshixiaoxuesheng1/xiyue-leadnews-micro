/**
 * 习悦头条 · 首页信息流
 *
 * 页面为 H5 静态页（/leadnews/index.html），由 app webview 直接打开，
 * 通过 query 透传 token，接口统一走 /app 前缀 -> app 网关 -> 文章服务。
 *
 * 依赖：vue.min.js、vant.min.js、axios.min.js（同目录）
 *
 * 接口说明：
 *   POST /article/api/v1/article/load      首屏（tag 为频道 id，__all__ 为推荐）
 *   POST /article/api/v1/article/loadmore  上滑，取 publish_time < minBehotTime
 *   POST /article/api/v1/article/loadnew   下拉刷新，取 publish_time > maxBehotTime
 *   GET  /article/api/v1/channel/channels  频道列表
 */
(function () {
    'use strict';

    /* ==================== 运行时配置 ==================== */

    var API_BASE = window.API_BASE || '/app';
    var PAGE_SIZE = 10;
    var REQUEST_TIMEOUT = 10000;
    var ALL_TAG = '__all__';

    // 详情页地址：本地联调默认打开离线预览页，线上可通过 window.DETAIL_BASE 覆盖为 MinIO 静态页
    var DETAIL_BASE = window.DETAIL_BASE || '/leadnews/demo.html';

    var URLS = {
        channels: '/article/api/v1/channel/channels',
        load: '/article/api/v1/article/load',
        loadMore: '/article/api/v1/article/loadmore',
        loadNew: '/article/api/v1/article/loadnew'
    };

    // 图片加载失败时的占位图（灰色方块，避免破图）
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

    /** 解析 JWT payload，用于直连服务调试时补 userId 头 */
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

    /** 兼容 images 字段的两种历史格式：JSON 数组字符串 / 逗号分隔 */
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

    /**
     * 把后端文章转成列表视图模型。
     * layout：0 无图，1 单图（右图），3 三图；后端历史数据里也出现过逗号分隔的两张图。
     */
    function normalize(raw) {
        var images = parseImages(raw.images);
        var layout = raw.layout === null || raw.layout === undefined ? 0 : Number(raw.layout);

        if (layout === 1 && !images.length) {
            layout = 0;
        }
        if (layout > 1) {
            if (!images.length) {
                layout = 0;
            } else if (images.length === 1) {
                layout = 1;
            } else {
                layout = Math.min(images.length, 3);
            }
        }

        return {
            id: raw.id,
            title: raw.title || '',
            authorName: raw.authorName || '习悦用户',
            comment: raw.comment || 0,
            likes: raw.likes || 0,
            publishTime: raw.publishTime,
            ts: parseTime(raw.publishTime),
            layout: layout,
            images: images.slice(0, 3),
            staticUrl: raw.staticUrl || '',
            timeText: timeText(raw.publishTime)
        };
    }

    /* ==================== 请求封装 ==================== */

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
        return Promise.reject(new Error(body.errorMessage || '加载失败'));
    }, function (error) {
        if (error && error.response && error.response.status === 401) {
            return Promise.reject(new Error('登录已过期'));
        }
        return Promise.reject(new Error('网络异常，请稍后重试'));
    });

    /* ==================== 分频道缓存 ==================== */

    // tag -> {list, minTs, maxTs, finished}；频道各自独立分页，来回切换不丢进度
    var feeds = {};
    // tag -> 是否有请求在飞，避免同一频道重复请求
    var pending = {};

    function feedOf(tag) {
        if (!feeds[tag]) {
            feeds[tag] = {list: [], minTs: 0, maxTs: 0, finished: false};
        }
        return feeds[tag];
    }

    function updateBounds(state) {
        var min = 0;
        var max = 0;
        for (var i = 0; i < state.list.length; i++) {
            var ts = state.list[i].ts;
            if (!ts) {
                continue;
            }
            if (!min || ts < min) {
                min = ts;
            }
            if (!max || ts > max) {
                max = ts;
            }
        }
        state.minTs = min;
        state.maxTs = max;
    }

    function applyRows(state, rows, mode) {
        var seen = {};
        var i;
        for (i = 0; i < state.list.length; i++) {
            seen[state.list[i].id] = true;
        }
        var fresh = [];
        for (i = 0; i < rows.length; i++) {
            if (!seen[rows[i].id]) {
                seen[rows[i].id] = true;
                fresh.push(rows[i]);
            }
        }

        if (mode === 'new') {
            state.list.unshift.apply(state.list, fresh);
        } else {
            state.list.push.apply(state.list, fresh);
        }

        if (!state.list.length) {
            state.finished = true;
            return;
        }
        // 上滑返回不足一页说明到底了；首屏可能是 Redis 热点缓存（数量少于 size），不能据此判结束
        if (mode === 'more' && rows.length < PAGE_SIZE) {
            state.finished = true;
        }
        updateBounds(state);
    }

    /* ==================== 页面 ==================== */

    if (window.Vue && window.vant && !window.__vantInstalled) {
        try {
            Vue.use(window.vant);
            window.__vantInstalled = true;
        } catch (e) {
            // vant 的 UMD 包会自动注册，重复注册失败可忽略
        }
    }

    new Vue({
        el: '#app',

        data: {
            channels: [],
            activeIndex: 0,
            tag: '',
            list: [],
            loading: false,
            finished: false,
            refreshing: false,
            loadError: false,
            showBacktop: false,
            seq: 0
        },

        computed: {
            currentTag: function () {
                var channel = this.channels[this.activeIndex];
                return channel && channel.id !== undefined ? String(channel.id) : ALL_TAG;
            }
        },

        created: function () {
            this.bindScroll();
            this.loadChannels();
        },

        methods: {
            /* ---------- 频道 ---------- */

            loadChannels: function () {
                var self = this;
                http.get(URLS.channels).then(function (data) {
                    var list = [{id: ALL_TAG, name: '推荐'}];
                    (data || []).forEach(function (row) {
                        if (row && row.name) {
                            list.push({id: String(row.id), name: row.name});
                        }
                    });
                    self.channels = list;
                    self.$nextTick(function () {
                        self.activeIndex = 0;
                        self.switchFeed();
                    });
                }).catch(function (e) {
                    // 频道接口异常时降级为「推荐」，保证首页仍可用
                    self.channels = [{id: ALL_TAG, name: '推荐'}];
                    self.$nextTick(function () {
                        self.activeIndex = 0;
                        self.switchFeed();
                    });
                    toast(e.message || '频道加载失败');
                });
            },

            selectChannel: function (index) {
                if (index === this.activeIndex && this.list.length) {
                    return;
                }
                this.activeIndex = index;
                this.switchFeed();
                this.scrollChannelIntoView(index);
            },

            /** 选中的频道居中显示，频道多时可横向滑动 */
            scrollChannelIntoView: function (index) {
                var bar = this.$refs.channels;
                if (!bar || bar.scrollWidth <= bar.clientWidth) {
                    return;
                }
                var item = bar.children[index];
                if (!item) {
                    return;
                }
                var left = item.offsetLeft - (bar.clientWidth - item.offsetWidth) / 2;
                bar.scrollLeft = Math.max(0, left);
            },

            switchFeed: function () {
                var tag = this.currentTag;
                var state = feedOf(tag);
                var changed = this.tag !== tag;

                this.tag = tag;
                this.list = state.list;
                this.finished = state.finished;
                this.loadError = false;

                if (changed) {
                    this.seq++;
                    this.loading = false;
                    window.scrollTo(0, 0);
                }
                if (!state.list.length && !state.finished) {
                    this.fetchPage('init');
                }
            },

            /* ---------- 列表 ---------- */

            fetchPage: function (mode) {
                var self = this;
                var tag = this.currentTag;
                var state = feedOf(tag);

                if (pending[tag]) {
                    return;
                }
                if (mode === 'more' && state.finished) {
                    this.loading = false;
                    this.finished = true;
                    return;
                }

                var seq = this.seq;
                var url = URLS.load;
                var params = {size: PAGE_SIZE, tag: tag};

                if (mode === 'more' && state.minTs) {
                    url = URLS.loadMore;
                    params.minBehotTime = state.minTs;
                } else if (mode === 'new' && state.maxTs) {
                    url = URLS.loadNew;
                    params.maxBehotTime = state.maxTs;
                }

                pending[tag] = true;
                this.loading = true;

                http.post(url, params).then(function (data) {
                    if (seq !== self.seq) {
                        return;
                    }
                    var rows = [];
                    (data || []).forEach(function (raw) {
                        if (raw && raw.id !== undefined && raw.id !== null) {
                            rows.push(normalize(raw));
                        }
                    });
                    applyRows(state, rows, mode);
                    self.list = state.list;
                    self.finished = state.finished;
                    self.loadError = false;
                    self.showBacktop = (window.pageYOffset || 0) > 800;
                }).catch(function (e) {
                    if (seq !== self.seq) {
                        return;
                    }
                    // 首屏失败时不标 finished，允许用户下拉或切频道重试
                    self.loadError = mode !== 'init';
                    if (mode === 'init' && !state.list.length) {
                        self.finished = false;
                    }
                    toast(e.message || '加载失败');
                }).then(function () {
                    pending[tag] = false;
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
                var state = feedOf(this.currentTag);
                if (!state.list.length && state.finished) {
                    state.finished = false;
                }
                this.fetchPage(state.list.length ? 'new' : 'init');
            },

            /* ---------- 交互 ---------- */

            openArticle: function (item) {
                if (!item || item.id === undefined) {
                    return;
                }
                // 已静态化的文章直接打开 MinIO 上的静态页，否则走详情页模板
                var base = item.staticUrl || DETAIL_BASE;
                var separator = base.indexOf('?') >= 0 ? '&' : '?';
                var url = base + separator + 'articleId=' + encodeURIComponent(item.id);
                if (TOKEN) {
                    url += '&token=' + encodeURIComponent(TOKEN);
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

            handleSearch: function () {
                toast('搜索功能即将上线');
            },

            openMine: function () {
                var url = '/leadnews/mine.html';
                if (TOKEN) {
                    url += '?token=' + encodeURIComponent(TOKEN);
                }
                window.location.href = url;
            },

            bindScroll: function () {
                var self = this;
                window.addEventListener('scroll', function () {
                    self.showBacktop = (window.pageYOffset || document.documentElement.scrollTop || 0) > 800;
                }, false);
            },

            scrollToTop: function () {
                window.scrollTo(0, 0);
            }
        }
    });
})();
