// Usage: node render3d.js <outDir> [t1,t2,...]   (no times => every frame of the timeline)
const { chromium } = require('playwright');
const fs = require('fs'), path = require('path');
(async () => {
  const out = process.argv[2]; fs.mkdirSync(out, { recursive: true });
  const tl = JSON.parse(fs.readFileSync('timeline.json', 'utf8'));
  const html = fs.readFileSync('index.html', 'utf8').replace('__TIMELINE__', JSON.stringify(tl));
  const b = await chromium.launch({ args: ['--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist'] });
  const p = await b.newPage({ viewport: { width: 216, height: 384 } });
  p.on('console', (m) => console.log('[page]', m.text())); p.on('pageerror', (e) => console.log('[error]', e.message));
  await p.route('http://app.local/**', (r) => {
    const u = new URL(r.request().url()); const f = u.pathname === '/' ? null : path.join(__dirname, u.pathname);
    if (!f) return r.fulfill({ body: html, contentType: 'text/html' });
    r.fulfill({ body: fs.readFileSync(f), contentType: f.endsWith('.js') ? 'text/javascript' : 'application/octet-stream' });
  });
  await p.goto('http://app.local/'); await p.waitForFunction(() => window.ready === true, null, { timeout: 60000 });
  const times = process.argv[3] ? process.argv[3].split(',').map(Number) : Array.from({ length: Math.round(tl.total * tl.fps) }, (_, k) => k / tl.fps);
  const t0 = Date.now();
  for (let k = 0; k < times.length; k++) {
    const url = await p.evaluate((t) => window.renderAt(t), times[k]);
    fs.writeFileSync(path.join(out, `f_${String(k).padStart(5, '0')}.png`), Buffer.from(url.split(',')[1], 'base64'));
    if (k % 150 === 0) console.log(`frame ${k}/${times.length} ${((Date.now() - t0) / 1000).toFixed(1)}s`);
  }
  await b.close();
})();
