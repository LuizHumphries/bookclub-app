import React from 'react';
import { Icon } from '../core/Icon.jsx';

export function Checkbox({ checked, onChange, label, disabled, style, ...rest }) {
  return (
    <label style={{ display: 'inline-flex', alignItems: 'center', gap: 12, cursor: disabled ? 'not-allowed' : 'pointer', opacity: disabled ? 0.38 : 1, fontFamily: 'var(--font-body)', fontSize: 'var(--body-md-size)', color: 'var(--on-surface)', ...style }} {...rest}>
      <input type="checkbox" checked={!!checked} disabled={disabled} onChange={(e) => onChange && onChange(e.target.checked)} style={{ position: 'absolute', opacity: 0, width: 0, height: 0 }} />
      <span style={{
        width: 24, height: 24, borderRadius: 'var(--radius-sm)', display: 'inline-flex', alignItems: 'center', justifyContent: 'center',
        background: checked ? 'var(--primary)' : 'var(--surface-container-lowest)',
        border: checked ? '2px solid var(--primary)' : '2px solid var(--outline)',
        transition: 'background var(--duration-fast) linear, border-color var(--duration-fast) linear', flex: '0 0 auto',
      }}>
        {checked && <Icon name="check" size={16} color="var(--on-primary)" strokeWidth={3} />}
      </span>
      {label}
    </label>
  );
}
