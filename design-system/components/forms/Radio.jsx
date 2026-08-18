import React from 'react';

export function Radio({ checked, onChange, label, name, value, disabled, style, ...rest }) {
  return (
    <label style={{ display: 'inline-flex', alignItems: 'center', gap: 12, cursor: disabled ? 'not-allowed' : 'pointer', opacity: disabled ? 0.38 : 1, fontFamily: 'var(--font-body)', fontSize: 'var(--body-md-size)', color: 'var(--on-surface)', ...style }} {...rest}>
      <input type="radio" name={name} value={value} checked={!!checked} disabled={disabled} onChange={() => onChange && onChange(value)} style={{ position: 'absolute', opacity: 0, width: 0, height: 0 }} />
      <span style={{ width: 24, height: 24, borderRadius: 'var(--radius-full)', display: 'inline-flex', alignItems: 'center', justifyContent: 'center', border: checked ? '2px solid var(--primary)' : '2px solid var(--outline)', background: 'var(--surface-container-lowest)', flex: '0 0 auto', transition: 'border-color var(--duration-fast) linear' }}>
        {checked && <span style={{ width: 12, height: 12, borderRadius: 'var(--radius-full)', background: 'var(--gradient-hype)' }} />}
      </span>
      {label}
    </label>
  );
}
