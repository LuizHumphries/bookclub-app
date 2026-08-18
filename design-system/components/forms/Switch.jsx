import React from 'react';

export function Switch({ checked, onChange, label, disabled, style, ...rest }) {
  return (
    <label style={{ display: 'inline-flex', alignItems: 'center', gap: 12, cursor: disabled ? 'not-allowed' : 'pointer', opacity: disabled ? 0.38 : 1, fontFamily: 'var(--font-body)', fontSize: 'var(--body-md-size)', color: 'var(--on-surface)', ...style }} {...rest}>
      <button type="button" role="switch" aria-checked={!!checked} disabled={disabled} onClick={() => onChange && onChange(!checked)}
        style={{ width: 52, height: 32, borderRadius: 'var(--radius-pill)', border: 'none', padding: 4, cursor: 'inherit', display: 'inline-flex', justifyContent: checked ? 'flex-end' : 'flex-start', alignItems: 'center', background: checked ? 'var(--gradient-hype)' : 'var(--surface-container-highest)', transition: 'background var(--duration-base) linear', flex: '0 0 auto' }}>
        <span style={{ width: 24, height: 24, borderRadius: 'var(--radius-full)', background: 'var(--surface-container-lowest)', boxShadow: 'var(--elevation-press)', transition: 'transform var(--duration-base) var(--ease-spring)' }} />
      </button>
      {label}
    </label>
  );
}
