import React from 'react';
import { Icon } from './Icon.jsx';

/** Circular icon-only control. */
export function IconButton({ icon, variant = 'tonal', size = 44, label, disabled, style, ...rest }) {
  const [pressed, setPressed] = React.useState(false);
  const skin = {
    tonal: { background: 'var(--surface-container-high)', color: 'var(--on-surface-variant)' },
    primary: { background: 'var(--gradient-hype)', color: 'var(--on-primary)', boxShadow: 'var(--elevation-cta)' },
    ghost: { background: 'transparent', color: 'var(--primary)', border: '2px solid var(--primary)' },
    plain: { background: 'transparent', color: 'var(--on-surface-variant)' },
  }[variant] || {};
  return (
    <button
      aria-label={label}
      disabled={disabled}
      onPointerDown={() => setPressed(true)}
      onPointerUp={() => setPressed(false)}
      onPointerLeave={() => setPressed(false)}
      style={{
        display: 'inline-flex', alignItems: 'center', justifyContent: 'center',
        width: size, height: size, borderRadius: 'var(--radius-full)', border: 'none',
        cursor: disabled ? 'not-allowed' : 'pointer', opacity: disabled ? 0.38 : 1,
        transition: 'transform var(--duration-fast) var(--ease-standard), background var(--duration-base) linear',
        transform: pressed && !disabled ? 'scale(var(--press-scale))' : 'scale(1)',
        ...skin, ...style,
      }}
      {...rest}
    >
      <Icon name={icon} size={Math.round(size * 0.45)} />
    </button>
  );
}
