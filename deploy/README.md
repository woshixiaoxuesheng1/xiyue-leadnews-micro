# Docker Compose 远程部署

本方案使用 Docker Compose 部署仓库中的 10 个 Spring Boot 应用。部署脚本先在 Java 8 构建容器中一次性构建所选 Maven 模块，再生成各服务的运行镜像并启动服务。镜像按顺序构建，以降低峰值内存。

Nacos 和数据中间件由外部实例提供，**Redis 除外**——它已作为 `redis` 服务并入本 Compose 文件，
随应用一起启动。Compose 不会创建或初始化数据库、Elasticsearch、MongoDB、Kafka、MinIO、Seata 或 XXL-Job，
请通过 `.env` 和 Nacos 服务配置，将应用指向现有实例。

## 部署要求

- Linux 虚拟机，已安装 Docker Engine 和 Docker Compose v2 插件。
- 虚拟机可访问 Docker Hub 和项目使用的 Maven 仓库。
- 已有 Nacos 及目标服务依赖的中间件，且这些实例能从 Docker 容器网络访问。
- 如果宿主机有 16 GB 内存并准备启动全部应用，Docker/WSL 内存上限可先设为 8 GB。所有应用容器的内存上限合计约 6 GB；若 Nacos 和数据中间件也运行在这台虚拟机上，还要为 Docker、Maven 构建和中间件预留空间。

## 配置

在部署虚拟机的仓库根目录执行：

```sh
cp .env.example .env
```

编辑 `.env`，填写 `NACOS_SERVER_ADDR`、Redis 和 MinIO 凭据，以及网关绑定地址。地址必须能从容器访问。不要把运行在虚拟机宿主机上的服务写成 `localhost`；应填写虚拟机可访问的 IP 地址或 DNS 名称。`.env` 已加入 Git 忽略规则，不会提交到仓库。

数据库、Elasticsearch、MongoDB、Kafka、Seata 和 XXL-Job 的地址从 Nacos 读取。请更新相关 Nacos 配置，确保这些地址可从 Compose 网络访问。不要把真实凭据写入已提交的 Compose 文件。

网关默认只绑定到 `127.0.0.1`。请在前面配置支持 TLS 的反向代理；或者将 `GATEWAY_BIND_IP` 设为虚拟机的内网接口地址，并通过虚拟机防火墙限制 `51601`、`6001` 和 `51602` 端口的访问范围。后端服务端口不会映射到宿主机；服务之间通过 Compose 网络和 Nacos 通信。

## 部署

```sh
chmod +x deploy/deploy.sh
./deploy/deploy.sh all
```

脚本只打包应用模块，并跳过远程虚拟机上的测试执行；随后逐个构建镜像，再启动三个服务分组。已有的数据容器不会被停止或修改。

如需减少运行时内存，可只部署部分服务：

```sh
./deploy/deploy.sh core
./deploy/deploy.sh search
./deploy/deploy.sh admin
./deploy/deploy.sh wemedia
```

`search` 只构建并启动 search。`core` 会启动 APP 网关以及 user、article、behavior、schedule 和 search 服务。admin 和 wemedia 各自使用独立分组。

如果虚拟机没有外网、容器里拉不到 Maven 依赖，先在能构建的机器上打包，把仓库（包含各模块 `target/*.jar`）
同步到虚拟机，再跳过容器内构建直接打镜像：

```sh
SKIP_MAVEN=1 ./deploy/deploy.sh core
```

脚本会先校验各模块的 jar 是否存在，缺哪个就报出对应模块；随后仍会逐个构建运行镜像并启动 Redis 与服务。

## 日常运维

```sh
docker compose -f deploy/compose.yaml ps
docker compose -f deploy/compose.yaml logs -f search
docker stats
```

`.env` 中的默认堆上限为：普通服务 384 MB，search、article、wemedia 为 512 MB，网关为 256 MB。容器内存上限还为元空间、线程和直接缓冲区留有余量。如果日志显示 Java 堆内存不足，应同时提高对应服务的 `JAVA_OPTS` 和 `mem_limit`，并确保堆上限低于容器内存上限。

Compose 的容器内存上限约束运行中的容器。Maven 构建容器上限为 1.5 GB，Java 堆上限为 1 GB。若虚拟机内存较小，或希望降低部署期间的峰值内存和停机时间，可在 CI 中构建并推送运行镜像，再在虚拟机上执行 `docker compose pull` 和 `docker compose up -d`，避免在虚拟机上编译。

## app 端 H5 前端

前端代码所在位置：`app-web/leadnews`（与仓库同级目录，独立维护）。页面以 `/leadnews/js/*`、`/leadnews/css/*` 绝对路径引用资源，因此资源必须以 `js/`、`css/` 前缀落在同一个桶里。

| 页面 | 说明 | 逻辑 / 样式 |
| --- | --- | --- |
| `index.html` | 首页信息流：推荐 + 各频道、下拉刷新、上滑加载更多、点卡片进详情 | `js/home.js`、`css/home.css` |
| `mine.html` | 我的：用户信息、五项统计（可点进对应列表）、收藏/点赞/历史/评论四个 tab、关注与粉丝二级列表 | `js/mine.js`、`css/mine.css` |
| `demo.html` | 详情页离线预览版（由 `article.ftl` 派生），正文改为调用详情接口动态渲染 | `js/index.js`、`css/index.css` |
| `js/vue.min.js`、`js/vant.min.js`、`js/axios.min.js`、`css/vant.css` | 本地依赖，离线可用 | — |

线上详情页由 article 服务用 `article.ftl` 静态化后写入 MinIO 的 `leadnews` 桶；首页是纯静态页，和 `js/`、`css/` 一起上传即可。

首页涉及的两个后端约定：

- **只读接口游客可访问**：`article/load`、`article/loadmore`、`article/loadnew`、`article/load_article_info`、`comment/load`、`comment_repay/load`、`channel/channels` 已在 APP 网关 `AuthorizeFilter` 白名单里，不带 token 也能刷首页；带 token 时仍会解析出 `userId`，用于回显点赞收藏状态。
- **频道列表**：`GET /api/v1/channel/channels` 由 article 服务提供，直读 `leadnews_wemedia.wm_channel`（同实例跨库）。自媒体库和文章库同库部署时，把 `ApChannel` 的 `@TableName` 前缀去掉即可。

「我的」页面的三个列表接口（都需要登录，未登录返回 code=1）：

| 接口 | 服务 | 说明 |
| --- | --- | --- |
| `POST /api/v1/my/collections` | article | 我的收藏，按收藏时间倒序，JOIN `ap_article` 取标题封面 |
| `POST /api/v1/my/likes` | article | 我点赞的文章，复用同一段分页 SQL（`behavior_type=1`） |
| `POST /api/v1/my/history` | article | 我的浏览历史，按最近阅读时间倒序 |
| `POST /api/v1/comment/mine` | comment | 我的评论，带文章标题 |
| `POST /api/v1/user/follows` | user | 我关注的作者，含昵称与头像 |
| `POST /api/v1/user/fans` | user | 我的粉丝 |
| `GET /api/v1/user/statistics` | user | 关注、粉丝、收藏、点赞、评论数；后三项跨库读 `leadnews_article` |

> user 服务原先没有注册 MyBatis-Plus 分页插件，`Page` 查询的 `total` 恒为 0，
> 关注/粉丝列表因此在 `UserApplication` 补了 `PaginationInnerInterceptor`。

> 19 位雪花 id 的坑：`ap_article.id` 超出 JS `Number.MAX_SAFE_INTEGER`，直接以数字下发会被前端四舍五入成错误的 id。
> `CommentMineVo.articleId` 因此声明为 `String`；新增返回文章 id 的 VO 时同样要用字符串。

资源上传到 MinIO：

```sh
MINIO_ENDPOINT=http://192.168.200.128:9000 MINIO_AK=minioadmin MINIO_SK=minioadmin ./deploy/upload-h5.sh
```

本地联调（无 nginx、无 Nacos 也能跑通前端 → 微服务）：

```sh
node deploy/dev-proxy.js
# 首页
# http://127.0.0.1:8802/leadnews/index.html
# 详情页
# http://127.0.0.1:8802/leadnews/demo.html?articleId=<文章id>&token=<app登录token>
```

代理会把 `/app/<service>/api/v1/**` 转发到对应服务端口，并按网关同样的规则从 token 解析 `userId` 请求头。

首页交互的自动化回归（需要先起无头 Chrome 并开调试端口）：

```sh
chrome --headless=new --remote-debugging-port=9333 --user-data-dir=/tmp/cr about:blank
node deploy/e2e-home.js 9333
node deploy/e2e-mine.js 9333 <app登录token>
```

`e2e-home.js` 验证：频道列表渲染、首屏条数、滚动加载更多、切频道、点卡片跳详情（含返回按钮与标题）。
`e2e-mine.js` 验证：四个 tab 切换、点赞/收藏/历史/评论内容、点评论跳对应文章、统计点进关注/粉丝二级列表。

造「我的」链路测试数据（收藏 3 篇、阅读 4 篇、点赞 3 篇、评论 2 条、关注 2 位作者）：

```sh
bash deploy/seed-mine.sh
```

## Redis（已并入 deploy/compose.yaml）

点赞、收藏、阅读等行为依赖 Redis 做判重与计数缓存，进程重启或容器重建不能丢数据。
Redis 现在是 `deploy/compose.yaml` 里的一个服务，不再单独维护 compose 文件：

- 配置文件：`deploy/redis/redis.conf`，只读挂载到容器 `/usr/local/etc/redis/redis.conf`
  - `appendonly yes` + `appendfsync everysec`：崩溃最多丢 1 秒
  - `save 60 1 / 300 10 / 600 10000`：默认是 1 小时才落盘，已收紧到 60 秒
  - `maxmemory 0` + `noeviction`：行为数据量小，避免淘汰掉判重记录
- 数据卷：命名卷 `xiyue-redis-data` 挂在 `/data`，RDB/AOF 不随容器删除丢失
- 密码：由 `.env` 的 `REDIS_PASSWORD` 通过 `--requirepass` 传入（默认 `leadnews`）
- 网络：默认只在 Compose 网络内暴露，不占用宿主机 6379；宿主机需要直连时打开 compose 里注释掉的 `ports`

业务容器的 `REDIS_HOST` 默认值已改为 `redis`（服务名）。要用外部 Redis，
在 `.env` 里把 `REDIS_HOST`、`REDISSON_ADDRESS` 指向外部实例即可，内置 redis 容器可以不起。

单独操作：

```sh
docker compose -f deploy/compose.yaml up -d redis
docker exec -it xiyue-redis redis-cli -a leadnews INFO persistence
```

关键指标：`aof_enabled:1`、`aof_last_write_status:ok`、`rdb_last_bgsave_status:ok`。

验证重启不丢数据：

```sh
docker exec -it xiyue-redis redis-cli -a leadnews set persistence-check ok
docker restart xiyue-redis
docker exec -it xiyue-redis redis-cli -a leadnews get persistence-check   # 应返回 ok
```

> 注意：如果 Redis 直接 `redis-server` 启动而没带配置文件，`CONFIG SET appendonly yes`
> 只在当前进程内生效，重启后会退回默认值（AOF 关闭、RDB 1 小时）。
> 必须用 compose 或 `redis-server /path/redis.conf` 启动，持久化才是永久的。
