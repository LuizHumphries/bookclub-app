import {readFile, stat} from 'node:fs/promises';
import {resolve} from 'node:path';

const root = resolve(new URL('..', import.meta.url).pathname);
const html = await readFile(resolve(root, 'public/index.html'), 'utf8');
const redirects = JSON.parse(await readFile(resolve(root, 'vercel.json'), 'utf8')).redirects;

const requiredFiles = [
  'public/email/bookclub-update-hero.gif',
  'public/email/apple-official-v2.png',
  'public/email/google-play.png',
];
for (const relative of requiredFiles) {
  const info = await stat(resolve(root, relative));
  if (info.size === 0) throw new Error(`${relative} is empty`);
}
const hero = await readFile(resolve(root, 'public/email/bookclub-update-hero.gif'));
if (hero.toString('ascii', 0, 6) !== 'GIF89a' || hero.readUInt16LE(6) !== 600 || hero.readUInt16LE(8) !== 400) {
  throw new Error('hero must be a 600x400 GIF89a asset');
}
if (hero.byteLength > 1_500_000) throw new Error(`hero is too large: ${hero.byteLength} bytes`);
const apple = await readFile(resolve(root, 'public/email/apple-official-v2.png'));
if (apple.toString('ascii', 1, 4) !== 'PNG' || apple.readUInt32BE(16) !== 302 || apple.readUInt32BE(20) !== 302) {
  throw new Error('apple-official-v2.png must be the supplied official 302x302 PNG asset');
}
try {
  await stat(resolve(root, 'public/email/apple.png'));
  throw new Error('old apple.png asset must be absent after cache-busting rotation');
} catch (error) {
  if (error.code !== 'ENOENT') throw error;
}
const googlePlay = await readFile(resolve(root, 'public/email/google-play.png'));
if (googlePlay.toString('ascii', 1, 4) !== 'PNG' || googlePlay.readUInt32BE(16) !== 22 || googlePlay.readUInt32BE(20) !== 22) {
  throw new Error('google-play.png must be a 22x22 PNG asset');
}
if (!html.includes('/email/bookclub-update-hero.gif')) throw new Error('landing page is missing the hero asset');
const expectedRedirects = {
  '/download/ios': 'https://testflight.apple.com/join/wV8DJXBk',
  '/download/android': 'https://play.google.com/apps/internaltest/4701391878431184962',
};
for (const [path, destination] of Object.entries(expectedRedirects)) {
  if (!redirects.some((redirect) => redirect.source === path && redirect.destination === destination)) {
    throw new Error(`missing redirect: ${path} -> ${destination}`);
  }
}
if (!html.includes('Baixar no iPhone') || !html.includes('Baixar no Android')) throw new Error('landing page is missing download actions');
console.log('bookclub-web smoke check passed');
