import React from 'react';
import {
  AbsoluteFill,
  Easing,
  Img,
  interpolate,
  staticFile,
  useCurrentFrame,
  useVideoConfig,
} from 'remotion';

const TAU = Math.PI * 2;

type SparkleProps = {
  left: string;
  top: string;
  size: number;
  phase: number;
  color?: string;
};

const Sparkle: React.FC<SparkleProps> = ({left, top, size, phase, color = '#f5aa1b'}) => {
  const frame = useCurrentFrame();
  const {durationInFrames} = useVideoConfig();
  const loopLength = Math.max(1, durationInFrames - 1);
  const twinkle = Math.sin((frame / loopLength) * TAU + phase);

  return (
    <div
      aria-hidden="true"
      style={{
        position: 'absolute',
        left,
        top,
        width: size,
        height: size,
        opacity: interpolate(twinkle, [-1, 1], [0.18, 0.94]),
        scale: interpolate(twinkle, [-1, 1], [0.68, 1.08], {easing: Easing.inOut(Easing.ease)}),
        rotate: `${interpolate(twinkle, [-1, 1], [-8, 8])}deg`,
      }}
    >
      <span style={{position: 'absolute', left: '50%', top: 0, width: 2, height: '100%', translate: '-50% 0', borderRadius: 2, backgroundColor: color}} />
      <span style={{position: 'absolute', left: 0, top: '50%', width: '100%', height: 2, translate: '0 -50%', borderRadius: 2, backgroundColor: color}} />
    </div>
  );
};

/** A silent, seamless email hero: the source illustration breathes while its existing palette twinkles. */
export const BookclubEmailHero: React.FC = () => {
  const frame = useCurrentFrame();
  const {durationInFrames} = useVideoConfig();
  const loopLength = Math.max(1, durationInFrames - 1);
  const cycle = Math.sin((frame / loopLength) * TAU);

  return (
    <AbsoluteFill style={{overflow: 'hidden', backgroundColor: '#fffaf0'}}>
      <Img
        src={staticFile('email-hero/ClubLimitComingSoon.png')}
        style={{
          width: '100%',
          height: '100%',
          objectFit: 'cover',
          display: 'block',
          transformOrigin: '50% 50%',
          scale: interpolate(cycle, [-1, 1], [0.996, 1.008]),
          translate: `0px ${interpolate(cycle, [-1, 1], [1.5, -1.5])}px`,
        }}
      />
      <Sparkle left="29.5%" top="22.5%" size={18} phase={0.1} />
      <Sparkle left="67.5%" top="22.5%" size={18} phase={2.3} />
      <Sparkle left="48.2%" top="7.5%" size={26} phase={4.1} color="#ffc44d" />
      <Sparkle left="16.5%" top="38%" size={12} phase={1.4} color="#f5c65f" />
      <Sparkle left="84%" top="38%" size={12} phase={5.2} color="#f5c65f" />
    </AbsoluteFill>
  );
};
