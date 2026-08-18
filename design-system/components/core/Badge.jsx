import React from 'react';
import { Icon } from './Icon.jsx';

/** Small status pill: trending, live, count. */
export function Badge({ tone = 'secondary', icon, children, style, ...rest }) {
  const skin = {
    primary: { background: 'var(--primary)', color: 'var(--on-primary)' },
    secondary: { background: 'var(--secondary-container)', color: 'var(--on-secondary-container)' },
    tertiary: { background: 'var(--tertiary-fixed)', color: 'var(--on-tertiary-fixed)' },
    error: { background: 'var(--error)', color: 'var(--on-error)' },
    neutral: { background: 'var(--surface-container-high)', color: 'var(--on-surface-variant)' },
    gradient: { background: 'var(--gradient-hype)', color: 'var(--on-primary)' },
  }[tone] || {};
  return (
    <span style={{ display: 'inline-flex', alignItems: 'center', gap: 4, height: 24, padding: '0 10px', borderRadius: 'var(--radius-pill)', fontFamily: 'var(--font-body)', fontSize: 'var(--label-sm-size)', fontWeight: 700, letterSpacing: '.02em', ...skin, ...style }} {...rest}>
      {icon && <Icon name={icon} size={12} />}
      {children}
    </span>
  );
}
