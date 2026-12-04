/**
 * 本地联调代理（开发用，非生产部署组件）
 *
 * 作用：
 *   1. 静态托管 app-web，使文章详情页能按 /leadnews/js/*、/leadnews/css/* 取到资源
 *   2. 把 /app/<service>/api/v1/** 转发到对应微服务，等价于 nginx 的 /app/ 反代 + 网关路由
 *
 * 用法：
 *   node deploy/dev-proxy.js            # 默认 8802 端口
 *   PORT=8802 node deploy/dev-proxy.js
 *
 * 说明：网关负责用 token 解析出 userId 请求头，本地无网关时由本代理做同样的解析，
 *       这样评论/关注等写接口依然能拿到登录用户。
 */
'use strict';

const http = require('http');
const fs = require('fs');
const path = require('path');
const zlib = require('zlib');

const PORT = Number(process.env.PORT || 8802);
const ROOT = path.resolve(__dirname, '../../app-web');

// 服务名 -> 本地端口，与各服务 bootstrap.yml 保持一致
const SERVICES = {
  article: Number(process.env.ARTICLE_PORT || 51802),
  behavior: Number(process.env.BEHAVIOR_PORT || 51805),
  comment: Number(process.env.COMMENT_PORT || 51806),
  user: Number(process.env.USER_PORT || 51801),
  search: Number(process.env.SEARCH_PORT || 51804)
};

const MIME = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'application/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.svg': 'image/svg+xml',
  '.ico': 'image/x-icon'
};

/** 从 JWT payload 中取出 id，模拟网关的 token -> userId 转换 */
function userIdFromToken(token) {
  if (!token) {
    return null;
  }
  try {
    const seg = token.split('.')[1];
    if (!seg) {
      return null;
    }
    const buf = Buffer.from(seg.replace(/-/g, '+').replace(/_/g, '/'), 'base64');
    let json;
    try {
      json = buf.toString('utf8');
      // 校验是否为可解析 JSON
      JSON.parse(json);
    } catch (e) {
      // app 端签发的 token payload 经过 GZIP 压缩（header 中 "zip":"GZIP"），需先解压
      json = zlib.gunzipSync(buf).toString('utf8');
    }
    const payload = JSON.parse(json);
    return payload && payload.id != null ? String(payload.id) : null;
  } catch (e) {
    return null;
  }
}

function serveStatic(req, res, pathname) {
  const safePath = path.normalize(decodeURIComponent(pathname)).replace(/^(\.\.[/\\])+/, '');
  let filePath = path.join(ROOT, safePath);
  if (!filePath.startsWith(ROOT)) {
    res.writeHead(403).end('Forbidden');
    return;
  }
  if (fs.existsSync(filePath) && fs.statSync(filePath).isDirectory()) {
    filePath = path.join(filePath, 'index.html');
  }
  fs.readFile(filePath, (err, data) => {
    if (err) {
      res.writeHead(404, {'Content-Type': 'text/plain; charset=utf-8'}).end('Not Found: ' + pathname);
      return;
    }
    res.writeHead(200, {'Content-Type': MIME[path.extname(filePath).toLowerCase()] || 'application/octet-stream'});
    res.end(data);
  });
}

function proxy(req, res, pathname, query) {
  const segments = pathname.split('/').filter(Boolean); // app, <service>, ...
  const service = segments[1];
  const port = SERVICES[service];
  if (!port) {
    res.writeHead(404, {'Content-Type': 'application/json; charset=utf-8'})
      .end(JSON.stringify({code: 404, errorMessage: '未配置的服务: ' + service}));
    return;
  }

  // 去掉 /app/<service> 前缀，等价网关 StripPrefix
  const targetPath = '/' + segments.slice(2).join('/');
  const headers = Object.assign({}, req.headers);
  delete headers.host;

  const userId = headers.userid || userIdFromToken(headers.token);
  if (userId) {
    headers.userid = userId;
  }

  const upstream = http.request({
    host: '127.0.0.1',
    port: port,
    method: req.method,
    path: targetPath + (query ? '?' + query : ''),
    headers: headers
  }, (upRes) => {
    res.writeHead(upRes.statusCode, upRes.headers);
    upRes.pipe(res);
  });

  upstream.on('error', (err) => {
    res.writeHead(502, {'Content-Type': 'application/json; charset=utf-8'})
      .end(JSON.stringify({code: 502, errorMessage: service + ' 服务不可用: ' + err.message}));
  });

  req.pipe(upstream);
}

http.createServer((req, res) => {
  const url = new URL(req.url, 'http://' + (req.headers.host || 'localhost'));
  const pathname = url.pathname;

  if (pathname === '/' || pathname === '') {
    res.writeHead(302, {Location: '/leadnews/index.html'}).end();
    return;
  }
  if (pathname.startsWith('/app/')) {
    proxy(req, res, pathname, url.searchParams.toString());
    return;
  }
  serveStatic(req, res, pathname);
}).listen(PORT, '127.0.0.1', () => {
  console.log('dev-proxy listening on http://127.0.0.1:' + PORT);
  console.log('首页:   http://127.0.0.1:' + PORT + '/leadnews/index.html');
  console.log('详情页: http://127.0.0.1:' + PORT + '/leadnews/demo.html?articleId=xxx&token=xxx');
});
