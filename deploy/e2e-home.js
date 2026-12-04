/**
 * 用 CDP 驱动无头 Chrome 验证首页交互（切频道 / 点卡片 / 下拉刷新）
 * 用法：node deploy/e2e-home.js [port]
 */
'use strict';

const http = require('http');

const PORT = Number(process.argv[2] || 9333);
const HOME = 'http://127.0.0.1:8802/leadnews/index.html';

function getJSON(path) {
  return new Promise((resolve, reject) => {
    http.get({host: '127.0.0.1', port: PORT, path: path}, (res) => {
      let body = '';
      res.on('data', (d) => body += d);
      res.on('end', () => {
        try {
          resolve(JSON.parse(body));
        } catch (e) {
          reject(e);
        }
      });
    }).on('error', reject);
  });
}

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

(async () => {
  const targets = await getJSON('/json/list');
  const page = targets.find((t) => t.type === 'page');
  if (!page) {
    throw new Error('没有找到可用的页面目标');
  }

  const ws = new WebSocket(page.webSocketDebuggerUrl);
  await new Promise((resolve) => { ws.onopen = resolve; });

  let seq = 0;
  const waiting = {};
  ws.onmessage = (event) => {
    const msg = JSON.parse(event.data);
    if (msg.id && waiting[msg.id]) {
      waiting[msg.id](msg);
      delete waiting[msg.id];
    }
  };

  const send = (method, params) => new Promise((resolve) => {
    const id = ++seq;
    waiting[id] = resolve;
    ws.send(JSON.stringify({id, method, params}));
  });

  const evaluate = async (expression) => {
    const res = await send('Runtime.evaluate', {
      expression,
      awaitPromise: true,
      returnByValue: true
    });
    if (res.result && res.result.exceptionDetails) {
      return {__error: res.result.exceptionDetails.text};
    }
    return res.result && res.result.result ? res.result.result.value : null;
  };

  await send('Page.enable');
  await send('Runtime.enable');
  await send('Page.navigate', {url: HOME});
  await sleep(4000);

  const home = await evaluate(`(function () {
    var items = document.querySelectorAll('.feed-item');
    return {
      channels: Array.prototype.map.call(document.querySelectorAll('.channel-item'), function (el) {
        return el.textContent.trim();
      }),
      count: items.length,
      firstTitle: items.length ? items[0].querySelector('.feed-title').textContent.trim() : '',
      firstId: window.__lastOpen || '',
      finished: !!document.querySelector('.van-list__finished-text'),
      hasThumb: document.querySelectorAll('.feed-thumb img').length,
      hasThreeImgs: document.querySelectorAll('.feed-imgs').length
    };
  })()`);

  const beforeScroll = await evaluate(`(function () {
    return {count: document.querySelectorAll('.feed-item').length, height: document.body.scrollHeight};
  })()`);
  await evaluate('window.scrollTo(0, document.body.scrollHeight)');
  await sleep(3000);
  const afterScroll = await evaluate(`(function () {
    return {count: document.querySelectorAll('.feed-item').length, scrollY: Math.round(window.scrollY)};
  })()`);
  await evaluate('window.scrollTo(0, 0)');
  await sleep(500);

  const switchRes = await evaluate(`(function () {
    var el = document.querySelectorAll('.channel-item')[3];
    if (!el) return 'no-channel';
    el.click();
    return el.textContent.trim();
  })()`);
  await sleep(2500);

  const afterSwitch = await evaluate(`(function () {
    var items = document.querySelectorAll('.feed-item');
    var active = document.querySelector('.channel-item--active');
    return {
      active: active ? active.textContent.trim() : '',
      count: items.length,
      firstTitle: items.length ? items[0].querySelector('.feed-title').textContent.trim() : ''
    };
  })()`);

  const beforeUrl = await evaluate('location.href');
  await evaluate(`(function () {
    var el = document.querySelector('.feed-item');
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

  console.log(JSON.stringify({
    home,
    beforeScroll,
    afterScroll,
    switchedTo: switchRes,
    afterSwitch,
    beforeClickUrl: beforeUrl,
    afterClick
  }, null, 2));

  ws.close();
  process.exit(0);
})().catch((e) => {
  console.error('FAILED', e && e.message);
  process.exit(1);
});
