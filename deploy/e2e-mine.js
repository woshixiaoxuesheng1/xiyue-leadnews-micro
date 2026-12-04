/**
 * 「我的」页面交互回归：收藏 / 历史 / 评论三个 tab
 * 用法：node deploy/e2e-mine.js <cdp-port> <token>
 */
'use strict';

const http = require('http');
const fs = require('fs');

const PORT = Number(process.argv[2] || 9334);
const TOKEN = process.argv[3] || '';
const HOME = 'http://127.0.0.1:8802/leadnews/mine.html?token=' + encodeURIComponent(TOKEN);
const SHOT_DIR = process.env.SHOT_DIR || 'C:/Users/17538/AppData/Local/Temp';

function getJSON(path) {
  return new Promise((resolve, reject) => {
    http.get({host: '127.0.0.1', port: PORT, path}, (res) => {
      let body = '';
      res.on('data', (d) => body += d);
      res.on('end', () => resolve(JSON.parse(body)));
    }).on('error', reject);
  });
}
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

(async () => {
  const targets = await getJSON('/json/list');
  const page = targets.find((t) => t.type === 'page');
  const ws = new WebSocket(page.webSocketDebuggerUrl);
  await new Promise((r) => { ws.onopen = r; });

  let seq = 0;
  const waiting = {};
  ws.onmessage = (e) => {
    const m = JSON.parse(e.data);
    if (m.id && waiting[m.id]) {
      waiting[m.id](m);
      delete waiting[m.id];
    }
  };
  const send = (method, params) => new Promise((r) => {
    const id = ++seq;
    waiting[id] = r;
    ws.send(JSON.stringify({id, method, params}));
  });
  const evaluate = async (expression) => {
    const res = await send('Runtime.evaluate', {expression, awaitPromise: true, returnByValue: true});
    return res.result && res.result.result ? res.result.result.value : null;
  };
  const shot = async (name) => {
    const res = await send('Page.captureScreenshot', {format: 'png'});
    if (res.result && res.result.data) {
      const file = SHOT_DIR + '/' + name;
      fs.writeFileSync(file, Buffer.from(res.result.data, 'base64'));
      return file;
    }
    return null;
  };

  await send('Page.enable');
  await send('Page.navigate', {url: HOME});
  await sleep(5000);

  const initial = await evaluate(`(function () {
    return {
      user: document.querySelector('.mine-name') ? document.querySelector('.mine-name').textContent.trim() : '',
      stats: Array.prototype.map.call(document.querySelectorAll('.mine-stat'), function (el) {
        return el.querySelector('.mine-stat-label').textContent.trim() + '=' + el.querySelector('.mine-stat-num').textContent.trim();
      }),
      tabs: Array.prototype.map.call(document.querySelectorAll('.mine-tab'), function (el) { return el.textContent.trim(); }),
      activeTab: document.querySelector('.mine-tab--active') ? document.querySelector('.mine-tab--active').textContent.trim() : '',
      count: document.querySelectorAll('.mine-item').length,
      firstTitle: document.querySelector('.mine-title') ? document.querySelector('.mine-title').textContent.trim() : ''
    };
  })()`);

  const shots = {};
  shots.collection = await shot('mine-tab-collection.png');

  await evaluate(`document.querySelectorAll('.mine-tab')[1].click()`);
  await sleep(2500);
  const history = await evaluate(`(function () {
    return {
      activeTab: document.querySelector('.mine-tab--active').textContent.trim(),
      count: document.querySelectorAll('.mine-item').length,
      firstTitle: document.querySelector('.mine-title') ? document.querySelector('.mine-title').textContent.trim() : '',
      meta: document.querySelector('.mine-meta') ? document.querySelector('.mine-meta').textContent.replace(/\\s+/g, ' ').trim() : ''
    };
  })()`);
  shots.history = await shot('mine-tab-history.png');

  await evaluate(`document.querySelectorAll('.mine-tab')[2].click()`);
  await sleep(2500);
  const comments = await evaluate(`(function () {
    var items = document.querySelectorAll('.mine-comment');
    return {
      activeTab: document.querySelector('.mine-tab--active').textContent.trim(),
      count: items.length,
      firstContent: items.length ? items[0].querySelector('.mine-comment-text').textContent.trim() : '',
      firstArticle: items.length ? items[0].querySelector('.mine-comment-article').textContent.trim() : ''
    };
  })()`);
  shots.comments = await shot('mine-tab-comments.png');

  const beforeClick = await evaluate('location.href');
  await evaluate(`(function () {
    var el = document.querySelector('.mine-comment-article');
    if (el) el.click();
    return true;
  })()`);
  await sleep(3000);
  const afterClick = await evaluate(`(function () {
    return {
      url: location.href,
      hasBack: !!document.querySelector('.article-nav-back'),
      title: document.querySelector('.article-title') ? document.querySelector('.article-title').textContent.trim() : ''
    };
  })()`);

  console.log(JSON.stringify({initial, history, comments, beforeClick, afterClick, shots}, null, 2));
  ws.close();
  process.exit(0);
})().catch((e) => { console.error('FAILED', e.message); process.exit(1); });
