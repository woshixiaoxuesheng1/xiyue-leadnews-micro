/**
 * 扫描 Nacos 配置中的 localhost:3306（数据库连接串），只读，不修改。
 * 用法：node deploy/nacos-scan.js
 */
'use strict';

const http = require('http');

const HOST = process.env.NACOS_HOST || '192.168.200.128';
const PORT = Number(process.env.NACOS_PORT || 8848);
const GROUP = 'DEFAULT_GROUP';

function request(method, path, body) {
  return new Promise((resolve, reject) => {
    const req = http.request({
      host: HOST,
      port: PORT,
      path,
      method,
      headers: body
        ? {'Content-Type': 'application/x-www-form-urlencoded', 'Content-Length': Buffer.byteLength(body)}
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

(async () => {
  const list = await request('GET', '/nacos/v1/cs/configs?search=accurate&dataId=&group=&pageNo=1&pageSize=100');
  const parsed = JSON.parse(list.body);
  const ids = (parsed.pageItems || []).map((i) => i.dataId);

  const report = [];
  for (const dataId of ids) {
    const res = await request('GET', '/nacos/v1/cs/configs?dataId=' + encodeURIComponent(dataId) + '&group=' + GROUP);
    const content = res.body || '';
    const hits = content.split('\n')
      .map((line, idx) => ({idx: idx + 1, line}))
      .filter((item) => item.line.indexOf('localhost:3306') >= 0);
    report.push({
      dataId,
      size: content.length,
      hasLocalhost: hits.length > 0,
      lines: hits.map((h) => h.idx + ': ' + h.line.trim())
    });
  }

  report.forEach((r) => {
    console.log((r.hasLocalhost ? '[HIT ] ' : '[    ] ') + r.dataId + ' (' + r.size + ' bytes)');
    r.lines.forEach((l) => console.log('        ' + l));
  });
})().catch((e) => {
  console.error('FAILED', e.message);
  process.exit(1);
});
