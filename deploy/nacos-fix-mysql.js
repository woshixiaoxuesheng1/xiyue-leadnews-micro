/**
 * 把 Nacos 上数据源里的 localhost:3306 改成可被环境变量覆盖的形式：
 *   jdbc:mysql://localhost:3306  ->  jdbc:mysql://${MYSQL_HOST:localhost}:${MYSQL_PORT:3306}
 *
 * 默认 dry-run，只打印改动并备份原始内容到 doc/nacos/origin/；加 --apply 才写回 Nacos。
 *
 * 用法：
 *   node deploy/nacos-fix-mysql.js
 *   node deploy/nacos-fix-mysql.js --apply
 */
'use strict';

const fs = require('fs');
const path = require('path');
const http = require('http');
const querystring = require('querystring');

const HOST = process.env.NACOS_HOST || '192.168.200.128';
const PORT = Number(process.env.NACOS_PORT || 8848);
const GROUP = 'DEFAULT_GROUP';
const APPLY = process.argv.indexOf('--apply') >= 0;

const ORIGIN_DIR = path.resolve(__dirname, '../doc/nacos/origin');

function request(method, apiPath, body) {
  return new Promise((resolve, reject) => {
    const req = http.request({
      host: HOST,
      port: PORT,
      path: apiPath,
      method,
      headers: body
        ? {'Content-Type': 'application/x-www-form-urlencoded; charset=utf-8', 'Content-Length': Buffer.byteLength(body)}
        : {}
    }, (res) => {
      let data = '';
      res.on('data', (d) => data += d);
      res.on('end', () => resolve({status: res.statusCode, body: data}));
    });
    req.on('error', reject);
    if (body) {
      req.write(body);
    }
    req.end();
  });
}

const getConfig = (dataId) =>
  request('GET', '/nacos/v1/cs/configs?dataId=' + encodeURIComponent(dataId) + '&group=' + GROUP)
    .then((r) => r.body);

const publish = (dataId, content) =>
  request('POST', '/nacos/v1/cs/configs', querystring.stringify({
    dataId,
    group: GROUP,
    content,
    type: 'yaml'
  }));

(async () => {
  const list = await request('GET', '/nacos/v1/cs/configs?search=accurate&dataId=&group=&pageNo=1&pageSize=100');
  const ids = (JSON.parse(list.body).pageItems || []).map((i) => i.dataId);

  const changed = [];
  for (const dataId of ids) {
    const before = await getConfig(dataId);
    if (!before || before.indexOf('jdbc:mysql://localhost:3306/') < 0) {
      continue;
    }
    const after = before.replace(
      /jdbc:mysql:\/\/localhost:3306\//g,
      'jdbc:mysql://${MYSQL_HOST:localhost}:${MYSQL_PORT:3306}/'
    );

    if (after === before) {
      continue;
    }

    if (!fs.existsSync(ORIGIN_DIR)) {
      fs.mkdirSync(ORIGIN_DIR, {recursive: true});
    }
    fs.writeFileSync(path.join(ORIGIN_DIR, dataId + '.yml'), before, 'utf8');

    if (APPLY) {
      const res = await publish(dataId, after);
      if (res.status !== 200 || res.body.trim() !== 'true') {
        console.error('[FAIL] ' + dataId + ' status=' + res.status + ' body=' + res.body.slice(0, 120));
        process.exit(1);
      }
      const check = await getConfig(dataId);
      if (check.indexOf('${MYSQL_HOST:localhost}') < 0) {
        console.error('[FAIL] ' + dataId + ' 写回后校验不通过');
        process.exit(1);
      }
    }
    changed.push(dataId);
    console.log((APPLY ? '[UPDATED] ' : '[DRY-RUN] ') + dataId);
  }

  console.log('---');
  console.log('共 ' + changed.length + ' 个配置' + (APPLY ? '已更新' : '待更新') + '：' + changed.join(', '));
  if (!APPLY && changed.length) {
    console.log('加 --apply 才会写回 Nacos。');
  }
})().catch((e) => {
  console.error('FAILED', e.message);
  process.exit(1);
});
