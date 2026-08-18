import React from 'react';
import { Icon } from '../core/Icon.jsx';

/** 56px rounded field with a cobalt focus glow. */
export function Input({ label, value, onChange, placeholder, iconLeft, iconRight, error, helper, disabled, type = 'text', style, ...rest }) {
  const [focus, setFocus] = React.useState(false);
  const line = error ? 'var(--error)' : focus ? 'var(--primary)' : 'var(--outline-variant)';
  return (
    <label style={{ display: 'flex', flexDirection: 'column', gap: 6, fontFamily: 'var(--font-body)', ...style }}>
      {label && <span style={{ fontSize: 'var(--label-bold-size)', fontWeight: 700, color: 'var(--on-surface-variant)' }}>{label}</span>}
      <span style={{
        display: 'flex', alignItems: 'center', gap: 10, height: 'var(--control-height)', padding: '0 20px',
        background: disabled ? 'var(--surface-container)' : 'var(--surface-container-lowest)',
        border: `1px solid ${line}`, borderRadius: 'var(--radius-input)',
        boxShadow: focus ? '0 0 0 4px var(--primary-tint-16)' : 'var(--elevation-0)',
        transition: 'box-shadow var(--duration-base) var(--ease-standard), border-color var(--duration-base) linear',
        opacity: disabled ? 0.6 : 1,
      }}>
        {iconLeft && <Icon name={iconLeft} size={20} color="var(--on-surface-variant)" />}
        <input
          type={type} value={value} placeholder={placeholder} disabled={disabled}
          onChange={(e) => onChange && onChange(e.target.value)}
          onFocus={() => setFocus(true)} onBlur={() => setFocus(false)}
          style={{ flex: 1, minWidth: 0, border: 'none', outline: 'none', background: 'transparent', fontFamily: 'var(--font-body)', fontSize: 'var(--body-md-size)', color: 'var(--on-surface)' }}
          {...rest}
        />
        {iconRight && <Icon name={iconRight} size={20} color="var(--on-surface-variant)" />}
      </span>
      {(error || helper) && <span style={{ fontSize: 'var(--label-sm-size)', fontWeight: 500, color: error ? 'var(--error)' : 'var(--on-surface-variant)' }}>{error || helper}</span>}
    </label>
  );
}
