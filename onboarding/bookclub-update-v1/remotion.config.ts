import {Config} from '@remotion/cli/config';

Config.setCodec('h264');
Config.setCrf(18);
Config.setConcurrency(2);
Config.setPixelFormat('yuv420p');
