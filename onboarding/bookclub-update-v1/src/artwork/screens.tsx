import React from 'react';
import {artColors, sans, serif} from './tokens';
import {ScreenChrome} from './Device';

export type ArtLanguage = 'en-US' | 'pt-BR';

const pick = <T,>(language: ArtLanguage, en: T, pt: T): T => (language === 'pt-BR' ? pt : en);

type ScreenProps = {w: number; language: ArtLanguage};

const Frame: React.FC<{w: number; children: React.ReactNode}> = ({w, children}) => (
  <div style={{position: 'absolute', inset: 0, display: 'flex', flexDirection: 'column'}}>
    <ScreenChrome width={w} />
    <div
      style={{
        flex: 1,
        display: 'flex',
        flexDirection: 'column',
        gap: w * 0.045,
        padding: `${w * 0.03}px ${w * 0.062}px`,
      }}
    >
      {children}
    </div>
  </div>
);

const Title: React.FC<{w: number; children: React.ReactNode}> = ({w, children}) => (
  <div style={{fontFamily: serif, fontSize: w * 0.115, fontWeight: 700, lineHeight: 1.05, color: artColors.ink}}>
    {children}
  </div>
);

const Eyebrow: React.FC<{w: number; children: React.ReactNode}> = ({w, children}) => (
  <div
    style={{
      fontFamily: sans,
      fontSize: w * 0.042,
      fontWeight: 800,
      letterSpacing: w * 0.006,
      textTransform: 'uppercase',
      color: artColors.muted,
    }}
  >
    {children}
  </div>
);

const Card: React.FC<{w: number; children: React.ReactNode; style?: React.CSSProperties}> = ({w, children, style}) => (
  <div
    style={{
      background: artColors.card,
      borderRadius: w * 0.085,
      padding: w * 0.055,
      boxShadow: `0 ${w * 0.03}px ${w * 0.08}px rgba(36, 71, 224, .08)`,
      ...style,
    }}
  >
    {children}
  </div>
);

/** A selectable audience row: the whole point of the notes page is which one is lit. */
const ChoiceRow: React.FC<{w: number; label: string; selected?: boolean}> = ({w, label, selected}) => (
  <div
    style={{
      display: 'flex',
      alignItems: 'center',
      justifyContent: 'space-between',
      gap: w * 0.04,
      padding: `${w * 0.045}px ${w * 0.05}px`,
      borderRadius: w * 0.07,
      background: selected ? artColors.cobaltFixed : artColors.card,
      boxShadow: selected ? `inset 0 0 0 ${w * 0.008}px ${artColors.cobalt}` : `inset 0 0 0 1.5px ${artColors.outlineVariant}`,
      fontFamily: sans,
      fontSize: w * 0.058,
      fontWeight: selected ? 800 : 600,
      color: selected ? artColors.onCobaltFixedVariant : artColors.muted,
    }}
  >
    <span>{label}</span>
    <span
      style={{
        width: w * 0.075,
        height: w * 0.075,
        borderRadius: '50%',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        background: selected ? artColors.cobalt : 'transparent',
        boxShadow: selected ? 'none' : `inset 0 0 0 1.5px ${artColors.outlineVariant}`,
        color: '#fff',
        fontSize: w * 0.045,
        fontWeight: 900,
      }}
    >
      {selected ? '✓' : ''}
    </span>
  </div>
);

const ToggleRow: React.FC<{w: number; label: string; caption: string; on: boolean}> = ({w, label, caption, on}) => (
  <div style={{display: 'flex', alignItems: 'center', gap: w * 0.04, padding: `${w * 0.035}px 0`}}>
    <div style={{flex: 1, minWidth: 0}}>
      <div style={{fontFamily: sans, fontSize: w * 0.056, fontWeight: 700, color: artColors.ink}}>{label}</div>
      <div style={{fontFamily: sans, fontSize: w * 0.042, fontWeight: 500, color: artColors.muted, marginTop: w * 0.012}}>
        {caption}
      </div>
    </div>
    <div
      style={{
        width: w * 0.155,
        height: w * 0.09,
        borderRadius: 999,
        background: on ? artColors.cobalt : artColors.high,
        display: 'flex',
        alignItems: 'center',
        justifyContent: on ? 'flex-end' : 'flex-start',
        padding: w * 0.011,
      }}
    >
      <div
        style={{
          width: w * 0.068,
          height: w * 0.068,
          borderRadius: '50%',
          background: '#fff',
          boxShadow: `0 ${w * 0.006}px ${w * 0.014}px rgba(25, 28, 29, .28)`,
        }}
      />
    </div>
  </div>
);

const ValueRow: React.FC<{w: number; label: string; value: string; last?: boolean}> = ({w, label, value, last}) => (
  <div
    style={{
      display: 'flex',
      alignItems: 'center',
      justifyContent: 'space-between',
      gap: w * 0.03,
      padding: `${w * 0.042}px 0`,
      borderBottom: last ? 'none' : `1.5px solid ${artColors.outlineVariant}`,
    }}
  >
    <span style={{fontFamily: sans, fontSize: w * 0.055, fontWeight: 600, color: artColors.muted}}>{label}</span>
    <span
      style={{
        fontFamily: sans,
        fontSize: w * 0.05,
        fontWeight: 800,
        color: artColors.onCobaltFixedVariant,
        background: artColors.cobaltFixed,
        borderRadius: 999,
        padding: `${w * 0.018}px ${w * 0.042}px`,
      }}
    >
      {value}
    </span>
  </div>
);

/** The primary action the release made obvious. The bloom behind it is the page's whole argument. */
const PrimaryAction: React.FC<{w: number; label: string; emphasised?: boolean}> = ({w, label, emphasised}) => (
  <div style={{position: 'relative', marginTop: 'auto', marginBottom: w * 0.05}}>
    {emphasised && (
      <div
        style={{
          position: 'absolute',
          inset: -w * 0.06,
          borderRadius: 999,
          background: artColors.cobalt,
          opacity: 0.22,
          filter: `blur(${w * 0.05}px)`,
        }}
      />
    )}
    <div
      style={{
        position: 'relative',
        height: w * 0.155,
        borderRadius: 999,
        background: artColors.cobalt,
        color: '#fff',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        fontFamily: sans,
        fontSize: w * 0.06,
        fontWeight: 800,
        boxShadow: `0 ${w * 0.03}px ${w * 0.07}px rgba(36, 71, 224, .32)`,
      }}
    >
      {label}
    </div>
  </div>
);

export const NotesScreen: React.FC<ScreenProps> = ({w, language}) => (
  <Frame w={w}>
    <Title w={w}>{pick(language, 'Who can see this?', 'Quem pode ver?')}</Title>
    <Card w={w} style={{background: '#dff0bd', boxShadow: 'none'}}>
      <div style={{fontFamily: sans, fontSize: w * 0.055, lineHeight: 1.3, fontWeight: 600, color: '#405d2f'}}>
        {pick(language, 'The deal with the dark keeps changing shape.', 'O acordo com o escuro muda de forma.')}
      </div>
    </Card>
    <Eyebrow w={w}>{pick(language, 'Audience', 'Público')}</Eyebrow>
    <div style={{display: 'flex', flexDirection: 'column', gap: w * 0.032}}>
      <ChoiceRow w={w} label={pick(language, 'Everything private', 'Tudo privado')} selected />
      <ChoiceRow w={w} label={pick(language, 'Per club', 'Por clube')} />
      <ChoiceRow w={w} label={pick(language, 'All clubs', 'Todos os clubes')} />
    </div>
  </Frame>
);

/** The chain mark that rides inside the Clubs bar's join pill. Drawn, never an emoji. */
const LinkGlyph: React.FC<{w: number; color: string}> = ({w, color}) => (
  <span style={{position: 'relative', width: w * 0.072, height: w * 0.072, display: 'inline-block'}}>
    {[-1, 1].map((side) => (
      // The two halves slide along their own axis until they interlock: a chain, not two ovals.
      <span
        key={side}
        style={{
          position: 'absolute',
          left: '50%',
          top: '50%',
          width: w * 0.05,
          height: w * 0.03,
          borderRadius: 999,
          boxShadow: `inset 0 0 0 ${Math.max(1.4, w * 0.0075)}px ${color}`,
          transform: `translate(-50%, -50%) rotate(-45deg) translateX(${side * w * 0.016}px)`,
        }}
      />
    ))}
  </span>
);

/** A Clubs list row, the way the real screen draws it: cover, name, members, one status line. */
const ClubRow: React.FC<{w: number; name: string; members: string; status: string; cover: string}> = ({
  w,
  name,
  members,
  status,
  cover,
}) => (
  <Card w={w} style={{padding: w * 0.04}}>
    <div style={{display: 'flex', gap: w * 0.04, alignItems: 'flex-start'}}>
      <div
        style={{
          width: w * 0.17,
          height: w * 0.225,
          borderRadius: w * 0.025,
          background: cover,
          flexShrink: 0,
        }}
      />
      <div style={{flex: 1, minWidth: 0}}>
        <div style={{fontFamily: serif, fontSize: w * 0.068, fontWeight: 700, color: artColors.ink, lineHeight: 1.1}}>
          {name}
        </div>
        <div style={{fontFamily: sans, fontSize: w * 0.042, fontWeight: 600, color: artColors.muted, marginTop: w * 0.018}}>
          {members}
        </div>
        <div
          style={{
            fontFamily: sans,
            fontSize: w * 0.046,
            fontWeight: 500,
            color: artColors.muted,
            marginTop: w * 0.028,
            lineHeight: 1.25,
          }}
        >
          {status}
        </div>
      </div>
    </div>
  </Card>
);

/**
 * The real Clubs screen. The release's change is the bar at the foot of it: the way into someone
 * else's Club is a lit pill sitting beside the create action, not a link buried in a menu — so the
 * bloom is on the pill, and the rest of the screen is drawn plainly around it.
 */
export const JoinScreen: React.FC<ScreenProps> = ({w, language}) => (
  <Frame w={w}>
    <Title w={w}>{pick(language, 'Clubs', 'Clubes')}</Title>
    <div style={{display: 'flex', flexDirection: 'column', gap: w * 0.04}}>
      <ClubRow
        w={w}
        name={pick(language, 'After Hours', 'Depois das horas')}
        members={pick(language, '8 members', '8 integrantes')}
        status={pick(language, 'Piranesi · week 2', 'Piranesi · semana 2')}
        cover={artColors.cobalt}
      />
      <ClubRow
        w={w}
        name={pick(language, 'Thursday Readers', 'Leitores de quinta')}
        members={pick(language, '2 members', '2 integrantes')}
        status={pick(language, 'The Hunger Games', 'The Hunger Games')}
        cover={artColors.mint}
      />
    </div>
    {/* The bar sits just under the list rather than at the screen's foot: the modal crops the
        device well above its home indicator, and this is the one control the page is about. */}
    <div style={{position: 'relative', marginTop: w * 0.04}}>
      {/* The bloom is the page's whole argument: this is the control that got easy to find. */}
      <div
        style={{
          position: 'absolute',
          left: -w * 0.02,
          right: w * 0.26,
          top: -w * 0.05,
          bottom: -w * 0.05,
          borderRadius: 999,
          background: artColors.cobalt,
          opacity: 0.28,
          filter: `blur(${w * 0.055}px)`,
        }}
      />
      <div style={{position: 'relative', display: 'flex', alignItems: 'center', gap: w * 0.04}}>
        <div
          style={{
            flex: 1,
            height: w * 0.155,
            borderRadius: 999,
            background: artColors.cobaltFixed,
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            gap: w * 0.03,
            fontFamily: sans,
            fontSize: w * 0.056,
            fontWeight: 800,
            color: artColors.cobalt,
            boxShadow: `0 ${w * 0.02}px ${w * 0.055}px rgba(36, 71, 224, .22)`,
          }}
        >
          <LinkGlyph w={w} color={artColors.cobalt} />
          <span>{pick(language, 'Enter club', 'Entrar no clube')}</span>
        </div>
        <div
          style={{
            width: w * 0.185,
            height: w * 0.155,
            borderRadius: w * 0.055,
            background: artColors.cobalt,
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            boxShadow: `0 ${w * 0.02}px ${w * 0.05}px rgba(36, 71, 224, .30)`,
          }}
        >
          <span style={{position: 'relative', width: w * 0.06, height: w * 0.06}}>
            <span style={{position: 'absolute', left: 0, top: '50%', width: '100%', height: Math.max(1.6, w * 0.009), marginTop: -Math.max(0.8, w * 0.0045), borderRadius: 999, background: '#fff'}} />
            <span style={{position: 'absolute', top: 0, left: '50%', height: '100%', width: Math.max(1.6, w * 0.009), marginLeft: -Math.max(0.8, w * 0.0045), borderRadius: 999, background: '#fff'}} />
          </span>
        </div>
      </div>
    </div>
  </Frame>
);

export const NotificationsScreen: React.FC<ScreenProps> = ({w, language}) => (
  <Frame w={w}>
    <Title w={w}>{pick(language, 'Notifications', 'Notificações')}</Title>
    <Card w={w} style={{padding: `${w * 0.02}px ${w * 0.055}px`}}>
      <ToggleRow
        w={w}
        label={pick(language, 'Reading streak', 'Sequência de leitura')}
        caption={pick(language, 'Every day at 20:00', 'Todo dia às 20:00')}
        on
      />
      <div style={{height: 1.5, background: artColors.outlineVariant}} />
      <ToggleRow
        w={w}
        label={pick(language, 'New Club book', 'Novo livro do clube')}
        caption={pick(language, 'When a Club starts one', 'Quando um clube começa')}
        on
      />
      <div style={{height: 1.5, background: artColors.outlineVariant}} />
      <ToggleRow
        w={w}
        label={pick(language, 'Club invitations', 'Convites de clube')}
        caption={pick(language, 'Off', 'Desativada')}
        on={false}
      />
    </Card>
  </Frame>
);

export const RulesScreen: React.FC<ScreenProps> = ({w, language}) => (
  <Frame w={w}>
    <Title w={w}>{pick(language, 'Club rules', 'Regras do clube')}</Title>
    <Card w={w} style={{padding: `${w * 0.02}px ${w * 0.055}px`}}>
      <ValueRow w={w} label={pick(language, 'Reading mode', 'Modo de leitura')} value={pick(language, 'Together', 'Junto')} />
      <ValueRow w={w} label={pick(language, 'Pace', 'Ritmo')} value={pick(language, '30 days', '30 dias')} />
      <ValueRow w={w} label={pick(language, 'Late entry', 'Entrada tardia')} value={pick(language, 'Allowed', 'Permitida')} last />
    </Card>
    <div
      style={{
        fontFamily: sans,
        fontSize: w * 0.046,
        lineHeight: 1.35,
        fontWeight: 500,
        color: artColors.muted,
      }}
    >
      {pick(language, 'Three choices, one screen.', 'Três escolhas, uma tela.')}
    </div>
  </Frame>
);

/** The intro page's screen is a table of contents for the release, not a feature. */
export const IntroScreen: React.FC<ScreenProps> = ({w, language}) => (
  <Frame w={w}>
    <Eyebrow w={w}>{pick(language, 'This release', 'Esta versão')}</Eyebrow>
    <Title w={w}>{pick(language, 'Four changes', 'Quatro mudanças')}</Title>
    <div style={{display: 'flex', flexDirection: 'column', gap: w * 0.03, marginTop: w * 0.02}}>
      {[
        pick(language, 'Note privacy', 'Privacidade das notas'),
        pick(language, 'Entering a Club', 'Entrar no clube'),
        pick(language, 'Notifications', 'Notificações'),
        pick(language, 'Club rules', 'Regras do clube'),
      ].map((label, index) => (
        <div
          key={label}
          style={{
            display: 'flex',
            alignItems: 'center',
            gap: w * 0.045,
            padding: `${w * 0.038}px ${w * 0.05}px`,
            borderRadius: w * 0.06,
            background: artColors.card,
            boxShadow: `0 ${w * 0.016}px ${w * 0.045}px rgba(36, 71, 224, .07)`,
          }}
        >
          <span
            style={{
              width: w * 0.085,
              height: w * 0.085,
              borderRadius: '50%',
              background: artColors.cobaltFixed,
              color: artColors.onCobaltFixedVariant,
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              fontFamily: sans,
              fontSize: w * 0.048,
              fontWeight: 800,
            }}
          >
            {index + 1}
          </span>
          <span style={{fontFamily: sans, fontSize: w * 0.052, fontWeight: 700, color: artColors.ink}}>{label}</span>
        </div>
      ))}
    </div>
  </Frame>
);
