import React from 'react';
import {loadFont} from '@remotion/fonts';
import {fade} from '@remotion/transitions/fade';
import {TransitionSeries, linearTiming} from '@remotion/transitions';
import {
  AbsoluteFill,
  Easing,
  Img,
  interpolate,
  spring,
  staticFile,
  useCurrentFrame,
} from 'remotion';
import {Pointer, TapDot} from './components/Cursor';
import {Device, Glow} from './artwork/Device';
import {artColors, sans, serif} from './artwork/tokens';
import {
  IntroScreen,
  JoinScreen,
  NotesScreen,
  NotificationsScreen,
  RulesScreen,
} from './artwork/screens';

loadFont({family: 'Fraunces', url: staticFile('fonts/Fraunces-Variable.ttf'), weight: '400'});
loadFont({family: 'Plus Jakarta Sans', url: staticFile('fonts/PlusJakartaSans-Variable.ttf'), weight: '400'});

export type BookclubUpdateProps = {language: 'en-US' | 'pt-BR'};
export type UpdateStepIndex = 0 | 1 | 2 | 3 | 4;

type StepCopy = {
  title: string;
  body: string;
};

type Copy = {
  modalTitle: string;
  dismiss: string;
  check: string;
  back: string;
  next: string;
  complete: string;
  steps: [StepCopy, StepCopy, StepCopy, StepCopy, StepCopy];
};

const copy: Record<BookclubUpdateProps['language'], Copy> = {
  'en-US': {
    modalTitle: 'What’s new',
    dismiss: 'Dismiss',
    check: 'Check updates',
    back: 'Back',
    next: 'Next',
    complete: 'Done',
    steps: [
      {
        title: 'A few things changed',
        body: 'Four small changes, one short tour. You can stop any time.',
      },
      {
        title: 'Notes that know their audience',
        body: 'Keep your notes private or public, whichever you prefer.',
      },
      {
        title: 'Entering a Club is obvious now',
        body: 'The way in sits where you look first, on every Club page.',
      },
      {
        title: 'Notifications you choose',
        body: 'Pick what reaches you, and when. Everything else stays quiet.',
      },
      {
        title: 'Club rules, made simpler',
        body: 'Reading mode, pace, and late entry now live in one clear place.',
      },
    ],
  },
  'pt-BR': {
    modalTitle: 'Novidades',
    dismiss: 'Dispensar',
    check: 'Ver novidades',
    back: 'Voltar',
    next: 'Próximo',
    complete: 'Concluir',
    steps: [
      {
        title: 'Algumas coisas mudaram',
        body: 'Quatro mudanças pequenas, um tour curto. Você pode parar quando quiser.',
      },
      {
        title: 'Anotações com o público certo',
        body: 'Mantenha suas notas privadas ou públicas, do jeito que você preferir.',
      },
      {
        title: 'Entrar no clube ficou óbvio',
        body: 'A porta de entrada agora fica onde você olha primeiro, em todo clube.',
      },
      {
        title: 'Notificações que você escolhe',
        body: 'Escolha o que chega até você, e quando. O resto fica quieto.',
      },
      {
        title: 'Regras do clube, mais simples',
        body: 'Modo de leitura, ritmo e entrada tardia agora ficam em um só lugar.',
      },
    ],
  },
};

const colors = {
  ink: artColors.ink,
  muted: artColors.muted,
  paper: artColors.surface,
  card: artColors.card,
  low: artColors.low,
  cobalt: artColors.cobalt,
  outline: artColors.outlineVariant,
  scrim: 'rgba(25, 28, 29, .32)',
};

const steps: UpdateStepIndex[] = [0, 1, 2, 3, 4];
// Five beats plus four 10-frame crossfades fill the declared 18-second timeline exactly.
const stepDurations = [116, 116, 116, 116, 116] as const;

const ModalArtwork: React.FC<{
  src: string;
  width?: number;
  height?: number;
}> = ({src, width = 760, height = 560}) => {
  const frame = useCurrentFrame();
  const enter = spring({frame: frame - 14, fps: 30, config: {damping: 180}});
  return (
    <div style={{
      position: 'relative',
      width,
      height,
      overflow: 'hidden',
      transform: `translateY(${interpolate(enter, [0, 1], [48, 0])}px)`,
      opacity: enter,
    }}>
      <Img
        src={staticFile(src)}
        style={{position: 'absolute', inset: 0, width: '100%', height: '100%', objectFit: 'cover', objectPosition: 'top center'}}
      />
    </div>
  );
};

const ModalFrame: React.FC<{
  copy: Copy;
  language: BookclubUpdateProps['language'];
  step: UpdateStepIndex;
  artwork: string;
}> = ({copy: localized, language, step, artwork}) => {
  const frame = useCurrentFrame();
  const modalIn = spring({frame, fps: 30, config: {damping: 170}});
  const pointerStartX = 540;
  const pointerStartY = 900;
  const pointerTargetX = 760;
  const pointerTargetY = 1600;
  const tapAt = 62;
  const pointerTravel = interpolate(frame, [18, tapAt], [0, 1], {
    easing: Easing.bezier(0.16, 1, 0.3, 1),
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });
  const pointerOpacity = interpolate(frame, [12, 22, tapAt + 10, tapAt + 22], [0, 1, 1, 0], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });
  const pointerX = interpolate(pointerTravel, [0, 1], [pointerStartX, pointerTargetX]);
  const pointerY = interpolate(pointerTravel, [0, 1], [pointerStartY, pointerTargetY]);
  const content = localized.steps[step];
  const isLast = step === steps.length - 1;
  const homeSrc = language === 'pt-BR' ? 'stills/home-pt-light.png' : 'stills/home-en.png';

  return (
    <AbsoluteFill style={{background: colors.paper}}>
      <Img
        src={staticFile(homeSrc)}
        style={{position: 'absolute', inset: -34, width: 'calc(100% + 68px)', height: 'calc(100% + 68px)', objectFit: 'cover', filter: 'blur(10px)', opacity: .30}}
      />
      <AbsoluteFill style={{background: colors.scrim, opacity: .48}} />
      <div style={{
        position: 'absolute',
        left: 80,
        top: 300,
        width: 920,
        height: 1380,
        borderRadius: 88,
        background: colors.card,
        boxShadow: '0 34px 96px rgba(36, 71, 224, .20), 0 10px 22px rgba(25, 28, 29, .10)',
        transform: `scale(${interpolate(modalIn, [0, 1], [.96, 1], {easing: Easing.bezier(.16, 1, .3, 1)})})`,
        opacity: modalIn,
        overflow: 'hidden',
      }}>
        <div style={{position: 'absolute', left: 0, right: 0, top: 0, height: 840, display: 'flex', justifyContent: 'center'}}>
          <ModalArtwork src={artwork} width={920} height={840} />
        </div>
        <div style={{position: 'absolute', left: 56, right: 56, top: 870}}>
          <div style={{fontFamily: sans, fontSize: 20, fontWeight: 800, letterSpacing: 3.4, textTransform: 'uppercase', color: colors.cobalt}}>
            {localized.modalTitle} · {String(step + 1).padStart(2, '0')}/{String(steps.length).padStart(2, '0')}
          </div>
          <div style={{marginTop: 20, fontFamily: serif, fontSize: 56, fontWeight: 700, lineHeight: 1.03, color: colors.ink}}>{content.title}</div>
          <div style={{marginTop: 18, fontFamily: sans, fontSize: 27, lineHeight: 1.32, fontWeight: 500, color: colors.muted}}>{content.body}</div>
        </div>
        <div style={{position: 'absolute', left: 56, right: 56, bottom: 56}}>
          <div style={{display: 'flex', alignItems: 'center', gap: 8, marginBottom: 34}}>
            {steps.map((item) => (
              <div key={item} style={{flex: 1, height: 8, borderRadius: 8, background: item <= step ? colors.cobalt : colors.outline}} />
            ))}
          </div>
          <div style={{display: 'flex', gap: 18}}>
            <div style={{flex: 1, height: 88, borderRadius: 44, display: 'flex', alignItems: 'center', justifyContent: 'center', fontFamily: sans, fontSize: 26, fontWeight: 700, color: colors.muted, boxShadow: `inset 0 0 0 2px ${colors.outline}`}}>
              {step === 0 ? localized.dismiss : localized.back}
            </div>
            <div style={{flex: 1.4, height: 88, borderRadius: 44, background: colors.cobalt, color: '#fff', display: 'flex', alignItems: 'center', justifyContent: 'center', gap: 16, paddingRight: 12, fontFamily: sans, fontSize: 26, fontWeight: 700, boxShadow: '0 14px 32px rgba(36, 71, 224, .34)'}}>
              {step === 0 ? localized.check : isLast ? localized.complete : localized.next}
              <span style={{width: 60, height: 60, borderRadius: '50%', background: 'rgba(255,255,255,.18)', display: 'flex', alignItems: 'center', justifyContent: 'center', fontSize: 28}}>
                {isLast ? '✓' : '→'}
              </span>
            </div>
          </div>
        </div>
      </div>
      <Pointer x={pointerX} y={pointerY} opacity={pointerOpacity} />
      <TapDot tapAt={tapAt} x={pointerTargetX} y={pointerTargetY} size={116} color="rgba(36, 71, 224, .58)" />
    </AbsoluteFill>
  );
};

const artworkPath = (step: UpdateStepIndex, language: BookclubUpdateProps['language']): string => {
  const locale = language === 'pt-BR' ? 'pt' : 'en';
  return `artwork/step${step + 1}-${locale}.png`;
};

export const BookclubUpdate: React.FC<BookclubUpdateProps> = ({language}) => {
  const localized = copy[language];
  return (
    <AbsoluteFill style={{fontFamily: sans}}>
      <TransitionSeries>
        {steps.map((step, index) => (
          <React.Fragment key={step}>
            {index > 0 && <TransitionSeries.Transition presentation={fade()} timing={linearTiming({durationInFrames: 10})} />}
            <TransitionSeries.Sequence durationInFrames={stepDurations[index]} name={`Modal step ${step + 1}`}>
              <ModalFrame copy={localized} language={language} step={step} artwork={artworkPath(step, language)} />
            </TransitionSeries.Sequence>
          </React.Fragment>
        ))}
      </TransitionSeries>
    </AbsoluteFill>
  );
};

export type PageArtworkProps = {
  language: BookclubUpdateProps['language'];
  step: UpdateStepIndex;
};

const screenFor = (step: UpdateStepIndex, width: number, language: BookclubUpdateProps['language']) => {
  switch (step) {
    case 0: return <IntroScreen w={width} language={language} />;
    case 1: return <NotesScreen w={width} language={language} />;
    case 2: return <JoinScreen w={width} language={language} />;
    case 3: return <NotificationsScreen w={width} language={language} />;
    default: return <RulesScreen w={width} language={language} />;
  }
};

/** The step whose device stands behind the hero, so every page reads as a pair in motion. */
const trailingStep = (step: UpdateStepIndex): UpdateStepIndex =>
  (step === 0 ? 1 : ((step - 1) as UpdateStepIndex));

const trailingScreenFor = (
  step: UpdateStepIndex,
  width: number,
  language: BookclubUpdateProps['language'],
) => screenFor(trailingStep(step), width, language);

const accentFor = (step: UpdateStepIndex): string =>
  step === 4 ? artColors.mint : artColors.cobalt;

const HERO_WIDTH = 596;
const TRAILING_WIDTH = 426;

/**
 * Page art for native bundling. The background is deliberately transparent: the modal paints its
 * own surface behind this image, so the devices fuse with the card in light and dark alike and the
 * bleed off the frame is the card's crop, not a baked-in edge.
 */
export const PageArtwork: React.FC<PageArtworkProps> = ({language, step}) => {
  const accent = accentFor(step);
  // The lower edge dissolves in alpha rather than into a painted colour, so the art fuses with a
  // light card and a dark one with the same bytes.
  const fade = 'linear-gradient(to bottom, #000 0%, #000 56%, rgba(0,0,0,.55) 80%, transparent 97%)';
  return (
    <AbsoluteFill
      style={{
        background: 'transparent',
        overflow: 'hidden',
        fontFamily: sans,
        maskImage: fade,
        WebkitMaskImage: fade,
      }}
    >
      <Glow left={-160} top={40} size={860} color={accent} opacity={0.16} />
      <Glow left={720} top={-140} size={760} color={artColors.cobalt} opacity={0.13} />
      <Device
        width={TRAILING_WIDTH}
        height={Math.round(TRAILING_WIDTH * 2.1)}
        rotate={9}
        left={84}
        top={286}
        dim={0.28}
      >
        {trailingScreenFor(step, TRAILING_WIDTH, language)}
      </Device>
      <Device
        width={HERO_WIDTH}
        height={Math.round(HERO_WIDTH * 2.1)}
        rotate={-8}
        left={548}
        top={150}
      >
        {screenFor(step, HERO_WIDTH, language)}
      </Device>
    </AbsoluteFill>
  );
};
