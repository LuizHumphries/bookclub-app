import React from 'react';
import { Icon } from './Icon.jsx';

const SIZES = {
  lg: { height: 56, padding: '0 28px', font: 'var(--body-md-size)', icon: 20 },
  md: { height: 48, padding: '0 24px', font: 'var(--label-bold-size)', icon: 18 },
  sm: { height: 40, padding: '0 18px', font: 'var(--label-bold-size)', icon: 16 },
};

/** Pill button. `primary` carries the brand gradient; `ghost` is a 2px cobalt outline. */
export function Button({ variant = 'primary', size = 'md', iconLeft, iconRight, fullWidth, disabled, children, style, ...rest }) {
  const [pressed, setPressed] = React.useState(false);
  const s = SIZES[size] || SIZES.md;
  const skin = {
    primary: { background: 'var(--gradient-hype)', color: 'var(--on-primary)', border: '2px solid transparent', boxShadow: 'var(--elevation-cta)' },
    solid: { background: 'var(--primary)', color: 'var(--on-primary)', border: '2px solid transparent', boxShadow: 'var(--elevation-1)' },
    ghost: { background: 'transparent', color: 'var(--primary)', border: '2px solid var(--primary)', boxShadow: 'none' },
    tonal: { background: 'var(--primary-fixed)', color: 'var(--on-primary-fixed-variant)', border: '2px solid transparent', boxShadow: 'none' },
    text: { background: 'transparent', color: 'var(--primary)', border: '2px solid transparent', boxShadow: 'none' },
  }[variant] || {};
  return (
    <button
      disabled={disabled}
      onPointerDown={() => setPressed(true)}
      onPointerUp={() => setPressed(false)}
      onPointerLeave={() => setPressed(false)}
      style={{
        display: 'inline-flex', alignItems: 'center', justifyContent: 'center', gap: 8,
        height: s.height, padding: s.padding, width: fullWidth ? '100%' : undefined,
        fontFamily: 'var(--font-body)', fontSize: s.font, fontWeight: 700, lineHeight: 1,
        borderRadius: 'var(--radius-pill)', cursor: disabled ? 'not-allowed' : 'pointer',
        transition: 'transform var(--duration-fast) var(--ease-standard), box-shadow var(--duration-base) var(--ease-standard), opacity var(--duration-fast) linear',
        transform: pressed && !disabled ? 'scale(var(--press-scale))' : 'scale(1)',
        opacity: disabled ? 0.38 : 1,
        ...skin,
        boxShadow: pressed && !disabled ? 'var(--elevation-press)' : skin.boxShadow,
        ...style,
      }}
      {...rest}
    >
      {iconLeft && <Icon name={iconLeft} size={s.icon} />}
      {children}
      {iconRight && <Icon name={iconRight} size={s.icon} />}
    </button>
  );
}
