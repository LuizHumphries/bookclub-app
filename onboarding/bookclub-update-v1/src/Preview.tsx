import React from 'react';
import {AbsoluteFill} from 'remotion';
import {PageArtwork, type UpdateStepIndex} from './BookclubUpdate';
import {artColors, sans, serif} from './artwork/tokens';

/**
 * Not a release artifact. This composition previews the native modal geometry on a light and a
 * dark surface at once, so the transparent page art can be judged the way the app will show it.
 */

const CARD_W = 420;
const CARD_H = 705;
const ART_H = Math.round(CARD_W * (1200 / 1280));
const ART_SCALE = CARD_W / 1280;
const PAD = 24;

type Theme = {
  surface: string;
  ink: string;
  muted: string;
  track: string;
  ground: string;
};

const light: Theme = {
  surface: '#ffffff',
  ink: artColors.ink,
  muted: artColors.muted,
  track: '#dfe2e8',
  ground: '#e9ebef',
};

const dark: Theme = {
  surface: '#15181b',
  ink: '#e7e9ea',
  muted: '#c0c5d2',
  track: '#333a40',
  ground: '#070809',
};

const pages = [
  {title: 'A few things changed', body: 'Four small changes, one short tour. You can stop any time.'},
  {title: 'Notes that know their audience', body: 'Keep your notes private or public, whichever you prefer.'},
  {title: 'Entering a Club is obvious now', body: 'The way in sits where you look first, on every Club page.'},
  {title: 'Notifications you choose', body: 'Pick what reaches you, and when. Everything else stays quiet.'},
  {title: 'Club rules, made simpler', body: 'Reading mode, pace, and late entry now live in one clear place.'},
];

const Card: React.FC<{theme: Theme; step: UpdateStepIndex}> = ({theme, step}) => {
  const isFirst = step === 0;
  const isLast = step === 4;
  const page = pages[step];
  return (
    <div
      style={{
        width: CARD_W,
        height: CARD_H,
        borderRadius: 36,
        background: theme.surface,
        overflow: 'hidden',
        position: 'relative',
        boxShadow: '0 20px 28px rgba(36, 71, 224, .16), 0 4px 10px rgba(0,0,0,.12)',
      }}
    >
      <div style={{position: 'absolute', left: 0, top: 0, width: CARD_W, height: ART_H, overflow: 'hidden'}}>
        <div style={{position: 'absolute', left: 0, top: 0, width: 1280, height: 1200, transform: `scale(${ART_SCALE})`, transformOrigin: 'top left'}}>
          <PageArtwork language="en-US" step={step} />
        </div>
      </div>
      <div style={{position: 'absolute', left: PAD, right: PAD, top: ART_H + 16}}>
        <div style={{fontFamily: sans, fontSize: 14, fontWeight: 700, letterSpacing: 1.4, color: artColors.cobalt}}>
          What’s new · {step + 1} of 5
        </div>
        <div style={{marginTop: 12, fontFamily: serif, fontSize: 24, lineHeight: '32px', fontWeight: 700, color: theme.ink}}>
          {page.title}
        </div>
        <div style={{marginTop: 12, fontFamily: sans, fontSize: 16, lineHeight: '24px', color: theme.muted}}>
          {page.body}
        </div>
      </div>
      <div style={{position: 'absolute', left: PAD, right: PAD, bottom: PAD}}>
        <div style={{display: 'flex', gap: 4, marginBottom: 16}}>
          {[0, 1, 2, 3, 4].map((i) => (
            <div key={i} style={{flex: 1, height: 4, borderRadius: 4, background: i <= step ? artColors.cobalt : theme.track}} />
          ))}
        </div>
        <div style={{display: 'flex', gap: 16}}>
          <div style={{flex: 1, height: 56, borderRadius: 28, display: 'flex', alignItems: 'center', justifyContent: 'center', fontFamily: sans, fontSize: 16, fontWeight: 700, color: artColors.cobalt, boxShadow: `inset 0 0 0 2px ${artColors.cobalt}`}}>
            {isFirst ? 'Dismiss' : 'Back'}
          </div>
          <div style={{flex: 1.35, height: 56, borderRadius: 28, background: artColors.cobalt, color: '#fff', display: 'flex', alignItems: 'center', justifyContent: 'center', gap: 8, fontFamily: sans, fontSize: 16, fontWeight: 700, boxShadow: '0 6px 16px rgba(36, 71, 224, .30)'}}>
            {isFirst ? 'Check updates' : isLast ? 'Done' : 'Next'}
            <span style={{width: 32, height: 32, borderRadius: '50%', background: 'rgba(255,255,255,.18)', display: 'flex', alignItems: 'center', justifyContent: 'center', fontSize: 15}}>
              {isLast ? '✓' : '→'}
            </span>
          </div>
        </div>
      </div>
    </div>
  );
};

export const ModalPreview: React.FC = () => (
  <AbsoluteFill style={{flexDirection: 'row'}}>
    <div style={{flex: 1, background: light.ground, display: 'flex', alignItems: 'center', justifyContent: 'center'}}>
      <Card theme={light} step={0} />
    </div>
    <div style={{flex: 1, background: dark.ground, display: 'flex', alignItems: 'center', justifyContent: 'center'}}>
      <Card theme={dark} step={3} />
    </div>
  </AbsoluteFill>
);
