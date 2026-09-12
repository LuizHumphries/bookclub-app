import {deflateSync} from 'node:zlib';
import {mkdir, writeFile} from 'node:fs/promises';
import {resolve} from 'node:path';

const width = 22;
const height = 22;
const outputDir = resolve(new URL('../public/email/', import.meta.url).pathname);

function canvas() {
  return new Uint8Array(width * height * 4);
}

function pixel(buffer, x, y, color) {
  x = Math.round(x);
  y = Math.round(y);
  if (x < 0 || y < 0 || x >= width || y >= height) return;
  const offset = (y * width + x) * 4;
  buffer.set(color, offset);
}

function polygon(buffer, points, color) {
  const minY = Math.max(0, Math.floor(Math.min(...points.map((point) => point[1]))));
  const maxY = Math.min(height - 1, Math.ceil(Math.max(...points.map((point) => point[1]))));
  for (let y = minY; y <= maxY; y += 1) {
    const intersections = [];
    for (let index = 0; index < points.length; index += 1) {
      const [x1, y1] = points[index];
      const [x2, y2] = points[(index + 1) % points.length];
      if (y1 === y2 || y < Math.min(y1, y2) || y >= Math.max(y1, y2)) continue;
      intersections.push(x1 + ((y - y1) * (x2 - x1)) / (y2 - y1));
    }
    intersections.sort((left, right) => left - right);
    for (let index = 0; index + 1 < intersections.length; index += 2) {
      for (let x = Math.ceil(intersections[index]); x <= Math.floor(intersections[index + 1]); x += 1) pixel(buffer, x, y, color);
    }
  }
}

function png(buffer) {
  const raw = Buffer.alloc((width * 4 + 1) * height);
  for (let y = 0; y < height; y += 1) {
    raw[y * (width * 4 + 1)] = 0;
    Buffer.from(buffer).copy(raw, y * (width * 4 + 1) + 1, y * width * 4, (y + 1) * width * 4);
  }
  const chunk = (type, data) => {
    const header = Buffer.alloc(8);
    header.writeUInt32BE(data.length, 0);
    header.write(type, 4, 4, 'ascii');
    const crc = Buffer.alloc(4);
    let value = 0xffffffff;
    for (const byte of Buffer.concat([Buffer.from(type), data])) {
      value ^= byte;
      for (let bit = 0; bit < 8; bit += 1) value = (value >>> 1) ^ (value & 1 ? 0xedb88320 : 0);
    }
    crc.writeUInt32BE((value ^ 0xffffffff) >>> 0, 0);
    return Buffer.concat([header, data, crc]);
  };
  const ihdr = Buffer.alloc(13);
  ihdr.writeUInt32BE(width, 0);
  ihdr.writeUInt32BE(height, 4);
  ihdr[8] = 8;
  ihdr[9] = 6;
  return Buffer.concat([Buffer.from('\x89PNG\r\n\x1a\n', 'binary'), chunk('IHDR', ihdr), chunk('IDAT', deflateSync(raw, {level: 9})), chunk('IEND', Buffer.alloc(0))]);
}

function googlePlay() {
  const buffer = canvas();
  polygon(buffer, [[2, 1], [11.2, 11], [2, 21]], [0, 122, 255, 255]);
  polygon(buffer, [[2, 1], [21, 11], [11.2, 11]], [0, 210, 118, 255]);
  polygon(buffer, [[2, 21], [11.2, 11], [21, 11]], [255, 201, 0, 255]);
  polygon(buffer, [[11.2, 11], [21, 11], [11.2, 13]], [255, 70, 70, 255]);
  return png(buffer);
}

await mkdir(outputDir, {recursive: true});
await writeFile(resolve(outputDir, 'google-play.png'), googlePlay());
console.log(`generated google-play.png (${width}x${height}); preserved the supplied official apple-official-v2.png`);
