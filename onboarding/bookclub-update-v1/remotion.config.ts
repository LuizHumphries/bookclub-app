import {Config} from '@remotion/cli/config';

Config.setCodec('h264');
if (process.env.REMOTION_CODEC !== 'gif') {
  Config.setCrf(18);
}
Config.setConcurrency(2);
Config.setPixelFormat('yuv420p');
