// 生成 tabBar 占位图标（线性风格 PNG，RGBA）。后续可直接用 iconfont 下载的同名图片替换。
const zlib = require('zlib');
const fs = require('fs');
const path = require('path');

const SIZE = 81;
const STROKE = 5.5;

const crcTable = (() => {
  const t = new Int32Array(256);
  for (let n = 0; n < 256; n++) {
    let c = n;
    for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
    t[n] = c;
  }
  return t;
})();
function crc32(buf) {
  let c = -1;
  for (let i = 0; i < buf.length; i++) c = crcTable[(c ^ buf[i]) & 0xff] ^ (c >>> 8);
  return (c ^ -1) >>> 0;
}
function chunk(type, data) {
  const len = Buffer.alloc(4);
  len.writeUInt32BE(data.length);
  const body = Buffer.concat([Buffer.from(type), data]);
  const crc = Buffer.alloc(4);
  crc.writeUInt32BE(crc32(body));
  return Buffer.concat([len, body, crc]);
}
function encodePNG(alpha) {
  const ihdr = Buffer.alloc(13);
  ihdr.writeUInt32BE(SIZE, 0);
  ihdr.writeUInt32BE(SIZE, 4);
  ihdr[8] = 8; ihdr[9] = 6; // 8bit RGBA
  const raw = Buffer.alloc(SIZE * (SIZE * 4 + 1));
  for (let y = 0; y < SIZE; y++) {
    raw[y * (SIZE * 4 + 1)] = 0; // filter none
    for (let x = 0; x < SIZE; x++) {
      const a = Math.max(0, Math.min(1, alpha[y * SIZE + x]));
      const o = y * (SIZE * 4 + 1) + 1 + x * 4;
      raw[o] = 255; raw[o + 1] = 255; raw[o + 2] = 255;
      raw[o + 3] = Math.round(a * 255);
    }
  }
  return Buffer.concat([
    Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]),
    chunk('IHDR', ihdr),
    chunk('IDAT', zlib.deflateSync(raw, { level: 9 })),
    chunk('IEND', Buffer.alloc(0)),
  ]);
}

function newCanvas() { return new Float32Array(SIZE * SIZE); }
function seg(a, x1, y1, x2, y2, w = STROKE) {
  const hw = w / 2;
  const dx = x2 - x1, dy = y2 - y1;
  const len2 = dx * dx + dy * dy || 1;
  for (let y = 0; y < SIZE; y++) for (let x = 0; x < SIZE; x++) {
    let t = ((x - x1) * dx + (y - y1) * dy) / len2;
    t = Math.max(0, Math.min(1, t));
    const px = x1 + t * dx, py = y1 + t * dy;
    const d = Math.hypot(x - px, y - py);
    const v = Math.max(0, hw + 0.5 - d);
    if (v > a[y * SIZE + x]) a[y * SIZE + x] = v;
  }
}
function ring(a, cx, cy, r, w = STROKE, angleFilter = null) {
  const hw = w / 2;
  for (let y = 0; y < SIZE; y++) for (let x = 0; x < SIZE; x++) {
    const dx = x - cx, dy = y - cy;
    const d = Math.hypot(dx, dy);
    if (Math.abs(d - r) > hw + 0.5) continue;
    if (angleFilter) {
      let ang = (Math.atan2(dy, dx) * 180) / Math.PI; // -180..180, 屏幕坐标 y 向下
      if (!angleFilter(ang)) continue;
    }
    const v = Math.max(0, hw + 0.5 - Math.abs(d - r));
    if (v > a[y * SIZE + x]) a[y * SIZE + x] = v;
  }
}
function dot(a, cx, cy, r) {
  for (let y = 0; y < SIZE; y++) for (let x = 0; x < SIZE; x++) {
    const d = Math.hypot(x - cx, y - cy);
    const v = Math.max(0, r + 0.5 - d);
    if (v > a[y * SIZE + x]) a[y * SIZE + x] = v;
  }
}

// 各图标绘制（画布坐标 0-81）
const shapes = {
  home(a) {
    seg(a, 40, 12, 11, 39);
    seg(a, 40, 12, 69, 39);
    seg(a, 17, 34, 17, 68);
    seg(a, 63, 34, 63, 68);
    seg(a, 17, 68, 63, 68);
    seg(a, 33, 68, 33, 51);
    seg(a, 47, 68, 47, 51);
    seg(a, 33, 51, 47, 51);
  },
  booking(a) {
    seg(a, 13, 20, 67, 20);
    seg(a, 13, 66, 13, 20);
    seg(a, 67, 66, 67, 20);
    seg(a, 13, 66, 67, 66);
    seg(a, 13, 33, 67, 33);
    seg(a, 27, 11, 27, 26);
    seg(a, 53, 11, 53, 26);
    dot(a, 29, 46, 3.5);
    dot(a, 40, 46, 3.5);
    dot(a, 51, 46, 3.5);
    dot(a, 29, 57, 3.5);
    dot(a, 40, 57, 3.5);
  },
  bounty(a) {
    ring(a, 40.5, 40.5, 28);
    seg(a, 31, 27, 40.5, 41);
    seg(a, 50, 27, 40.5, 41);
    seg(a, 40.5, 41, 40.5, 55);
    seg(a, 32, 43, 49, 43);
    seg(a, 32, 50, 49, 50);
  },
  exchange(a) {
    // 礼物盒：盒身 + 盖子 + 丝带
    seg(a, 17, 36, 64, 36);
    seg(a, 17, 36, 17, 68);
    seg(a, 64, 36, 64, 68);
    seg(a, 17, 68, 64, 68);
    seg(a, 40.5, 36, 40.5, 68);
    seg(a, 18, 47, 63, 47);
    ring(a, 29, 26, 8);
    ring(a, 52, 26, 8);
    seg(a, 40.5, 34, 40.5, 18);
  },
  mine(a) {
    ring(a, 40.5, 27, 12);
    ring(a, 40.5, 66, 22, STROKE, (ang) => ang < 0); // 上半圆作肩膀
  },
};

const outDir = path.join(__dirname, '..', 'static', 'tabbar');
fs.mkdirSync(outDir, { recursive: true });
const colors = { '': [140, 140, 140], '-active': [0, 122, 255] };
for (const [name, draw] of Object.entries(shapes)) {
  for (const [suffix, [r, g, b]] of Object.entries(colors)) {
    const a = newCanvas();
    draw(a);
    // 按 RGB 着色编码
    const ihdr = Buffer.alloc(13);
    ihdr.writeUInt32BE(SIZE, 0); ihdr.writeUInt32BE(SIZE, 4); ihdr[8] = 8; ihdr[9] = 6;
    const raw = Buffer.alloc(SIZE * (SIZE * 4 + 1));
    for (let y = 0; y < SIZE; y++) for (let x = 0; x < SIZE; x++) {
      const o = y * (SIZE * 4 + 1) + 1 + x * 4;
      raw[o] = r; raw[o + 1] = g; raw[o + 2] = b;
      raw[o + 3] = Math.round(Math.max(0, Math.min(1, a[y * SIZE + x])) * 255);
    }
    const colored = Buffer.concat([
      Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]),
      chunk('IHDR', ihdr),
      chunk('IDAT', zlib.deflateSync(raw, { level: 9 })),
      chunk('IEND', Buffer.alloc(0)),
    ]);
    fs.writeFileSync(path.join(outDir, name + suffix + '.png'), colored);
  }
}
console.log('icons generated:', fs.readdirSync(outDir).join(', '));
