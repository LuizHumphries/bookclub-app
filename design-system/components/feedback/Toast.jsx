import React from 'react';
import { Icon } from '../core/Icon.jsx';

/** Inverse-surface snackbar. */
export function Toast({ message, icon = 'sparkles', action, onAction, tone = 'inverse', style, ...rest }) {
  const skin = {
    inverse: { background: 'var(--inverse-surface)', color: 'var(--inverse-on-surface)', accent: 'var(--inverse-primary)' },
    success: { background: 'var(--tertiary)', color: 'var(--on-tertiary)', accent: 'var(--tertiary-fixed)' },
    error: { background: 'var(--error)', color: 'var(--on-error)', accent: 'var(--error-container)' },
  }[tone];
  return (
    <div role="status" style={{ display: 'inline-flex', alignItems: 'center', gap: 12, minHeight: 52, padding: '0 8px 0 20px', borderRadius: 'var(--radius-pill)', background: skin.background, color: skin.color, boxShadow: 'var(--elevation-2)', fontFamily: 'var(--font-body)', fontSize: 'var(--body-md-size)', ...style }} {...rest}>
      {icon && <Icon name={icon} size={18} color={skin.accent} />}
      <span style={{ paddingRight: action ? 0 : 12 }}>{message}</span>
      {action && <button onClick={onAction} style={{ border: 'none', background: 'transparent', color: skin.accent, fontFamily: 'var(--font-body)', fontSize: 'var(--label-bold-size)', fontWeight: 700, padding: '0 16px', height: 40, cursor: 'pointer', borderRadius: 'var(--radius-pill)' }}>{action}</button>}
    </div>
  );
}
