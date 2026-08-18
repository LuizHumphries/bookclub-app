import React from 'react';
import { Icon } from '../core/Icon.jsx';

/** Native select styled as a 56px pill field. */
export function Select({ label, value, onChange, options = [], disabled, style, ...rest }) {
  const [focus, setFocus] = React.useState(false);
  return (
    <label style={{ display: 'flex', flexDirection: 'column', gap: 6, fontFamily: 'var(--font-body)', ...style }}>
      {label && <span style={{ fontSize: 'var(--label-bold-size)', fontWeight: 700, color: 'var(--on-surface-variant)' }}>{label}</span>}
      <span style={{ position: 'relative', display: 'flex', alignItems: 'center' }}>
        <select value={value} disabled={disabled} onChange={(e) => onChange && onChange(e.target.value)}
          onFocus={() => setFocus(true)} onBlur={() => setFocus(false)}
          style={{
            appearance: 'none', width: '100%', height: 'var(--control-height)', padding: '0 52px 0 20px',
            background: 'var(--surface-container-lowest)', color: 'var(--on-surface)',
            border: `1px solid ${focus ? 'var(--primary)' : 'var(--outline-variant)'}`, borderRadius: 'var(--radius-input)',
            boxShadow: focus ? '0 0 0 4px var(--primary-tint-16)' : 'none', outline: 'none',
            fontFamily: 'var(--font-body)', fontSize: 'var(--body-md-size)', cursor: disabled ? 'not-allowed' : 'pointer', opacity: disabled ? 0.6 : 1,
          }} {...rest}>
          {options.map((o) => <option key={o.value} value={o.value}>{o.label}</option>)}
        </select>
        <span style={{ position: 'absolute', right: 20, pointerEvents: 'none', display: 'inline-flex' }}><Icon name="chevron-down" size={20} color="var(--primary)" /></span>
      </span>
    </label>
  );
}
