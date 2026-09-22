import {readFile, stat} from 'node:fs/promises';
import {resolve} from 'node:path';

const root = resolve(new URL('..', import.meta.url).pathname);
const html = await readFile(resolve(root, 'public/index.html'), 'utf8');
const redirects = JSON.parse(await readFile(resolve(root, 'vercel.json'), 'utf8')).redirects;

const requiredFiles = [
  'public/email/bookclub-update-hero-v2.jpg',
  'public/email/apple-official-v2.png',
  'public/email/apple-icon.png',
  'public/email/google-play.png',
];
for (const relative of requiredFiles) {
  const info = await stat(resolve(root, relative));
  if (info.size === 0) throw new Error(`${relative} is empty`);
}
const hero = await readFile(resolve(root, 'public/email/bookclub-update-hero-v2.jpg'));
if (!hero.subarray(0, 3).equals(Buffer.from([0xff, 0xd8, 0xff]))) {
  throw new Error('hero must be the optimized JPEG v2 asset');
}
if (hero.byteLength > 500_000) throw new Error(`hero is too large: ${hero.byteLength} bytes`);
const apple = await readFile(resolve(root, 'public/email/apple-official-v2.png'));
const appleSource = await readFile(resolve(root, 'assets-source/applelogo.png'));
if (!apple.equals(appleSource)) {
  throw new Error('apple-official-v2.png must match the exact downloaded applelogo.png asset');
}
const appleIcon = await readFile(resolve(root, 'public/email/apple-icon.png'));
const appleIconSource = await readFile(resolve(root, 'assets-source/apple-icon.png'));
if (!appleIcon.equals(appleIconSource)) {
  throw new Error('apple-icon.png must match the generated email-safe Apple icon asset');
}
try {
  await stat(resolve(root, 'public/email/apple.png'));
  throw new Error('old apple.png asset must be absent after cache-busting rotation');
} catch (error) {
  if (error.code !== 'ENOENT') throw error;
}
const googlePlay = await readFile(resolve(root, 'public/email/google-play.png'));
const googlePlaySource = await readFile(resolve(root, 'assets-source/google-play.png'));
if (!googlePlay.equals(googlePlaySource)) {
  throw new Error('google-play.png must match the exact downloaded Google Play PNG asset');
}
if (!html.includes('/email/bookclub-update-hero-v2.jpg')) throw new Error('landing page is missing the v2 hero asset');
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
