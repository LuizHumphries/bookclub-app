import {copyFile, mkdir} from 'node:fs/promises';
import {resolve} from 'node:path';

const outputDir = resolve(new URL('../public/email/', import.meta.url).pathname);

await mkdir(outputDir, {recursive: true});
await copyFile(
  resolve(new URL('../assets-source/applelogo.png', import.meta.url).pathname),
  resolve(outputDir, 'apple-official-v2.png'),
);
await copyFile(
  resolve(new URL('../assets-source/apple-icon.png', import.meta.url).pathname),
  resolve(outputDir, 'apple-icon.png'),
);
await copyFile(
  resolve(new URL('../assets-source/google-play.png', import.meta.url).pathname),
  resolve(outputDir, 'google-play.png'),
);
console.log('copied the exact downloaded store assets and built the email-safe Apple icon');
