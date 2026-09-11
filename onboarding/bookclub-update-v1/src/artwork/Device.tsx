import React from 'react';
import {artColors, sans} from './tokens';

/**
 * A tilted device shell. The art is bundled as a transparent PNG and the native modal paints the
 * card surface behind it, so the only thing that must read on both light and dark surfaces is the
 * device itself: a dark body, a bright screen, and an alpha shadow that simply thins out on dark.
 */
export const Device: React.FC<{
  width: number;
  height: number;
  rotate?: number;
  left: number;
  top: number;
  scale?: number;
  dim?: number;
  children?: React.ReactNode;
}> = ({width, height, rotate = 0, left, top, scale = 1, dim = 0, children}) => {
  const bodyRadius = Math.round(width * 0.135);
  const bezel = Math.round(width * 0.026);
  return (
    <div
      style={{
        position: 'absolute',
        left,
        top,
        width,
        height,
        transform: `rotate(${rotate}deg) scale(${scale})`,
        transformOrigin: 'center',
        borderRadius: bodyRadius,
        background: artColors.deviceBody,
        padding: bezel,
        boxShadow: [
          `0 ${Math.round(height * 0.09)}px ${Math.round(height * 0.17)}px -${Math.round(height * 0.06)}px rgba(12, 18, 38, .42)`,
          `0 ${Math.round(height * 0.03)}px ${Math.round(height * 0.07)}px -${Math.round(height * 0.03)}px rgba(36, 71, 224, .30)`,
          `inset 0 0 0 1.5px ${artColors.deviceEdge}`,
        ].join(', '),
      }}
    >
      <div
        style={{
          position: 'relative',
          width: '100%',
          height: '100%',
          borderRadius: bodyRadius - bezel,
          background: artColors.surface,
          overflow: 'hidden',
        }}
      >
        {children}
        <div
          style={{
            position: 'absolute',
            left: '50%',
            top: Math.round(bezel * 0.9),
            width: Math.round(width * 0.3),
            height: Math.round(width * 0.075),
            transform: 'translateX(-50%)',
            borderRadius: 999,
            background: artColors.deviceBody,
          }}
        />
        {dim > 0 && (
          <div style={{position: 'absolute', inset: 0, background: artColors.ink, opacity: dim}} />
        )}
      </div>
    </div>
  );
};

/** A soft, wide accent bloom. Alpha-only so it tints whichever card surface sits behind it. */
export const Glow: React.FC<{
  left: number;
  top: number;
  size: number;
  color: string;
  opacity?: number;
}> = ({left, top, size, color, opacity = 0.16}) => (
  <div
    style={{
      position: 'absolute',
      left,
      top,
      width: size,
      height: size,
      borderRadius: '50%',
      background: color,
      opacity,
      filter: `blur(${Math.round(size * 0.22)}px)`,
    }}
  />
);

/** Status-bar stand-in: presence without pretending to be a real captured screen. */
export const ScreenChrome: React.FC<{width: number}> = ({width}) => (
  <div
    style={{
      display: 'flex',
      justifyContent: 'space-between',
      alignItems: 'center',
      padding: `${Math.round(width * 0.055)}px ${Math.round(width * 0.075)}px ${Math.round(width * 0.02)}px`,
      fontFamily: sans,
      fontSize: Math.round(width * 0.042),
      fontWeight: 700,
      color: artColors.ink,
    }}
  >
    <span>9:41</span>
    <span style={{display: 'flex', gap: Math.round(width * 0.018)}}>
      {[0.34, 0.5, 0.66].map((step) => (
        <span
          key={step}
          style={{
            width: Math.round(width * 0.016),
            height: Math.round(width * 0.016 + width * 0.03 * step),
            alignSelf: 'flex-end',
            borderRadius: 2,
            background: artColors.ink,
            opacity: 0.75,
          }}
        />
      ))}
    </span>
  </div>
);
