import React from 'react';
import { Icon } from '../core/Icon.jsx';

/** Pill search bar used in discovery headers. */
export function SearchField({ value, onChange, placeholder = 'Search books, people, clubs', style, ...rest }) {
  const [focus, setFocus] = React.useState(false);
  return (
    <div style={{
      display: 'flex', alignItems: 'center', gap: 10, height: 'var(--control-height)', padding: '0 20px',
      background: 'var(--surface-container-lowest)', borderRadius: 'var(--radius-pill)',
      border: `1px solid ${focus ? 'var(--primary)' : 'transparent'}`,
      boxShadow: focus ? '0 0 0 4px var(--primary-tint-16)' : 'var(--elevation-1)',
      transition: 'box-shadow var(--duration-base) var(--ease-standard)', ...style,
    }}>
      <Icon name="search" size={20} color="var(--primary)" />
      <input value={value} placeholder={placeholder} onChange={(e) => onChange && onChange(e.target.value)}
        onFocus={() => setFocus(true)} onBlur={() => setFocus(false)}
        style={{ flex: 1, minWidth: 0, border: 'none', outline: 'none', background: 'transparent', fontFamily: 'var(--font-body)', fontSize: 'var(--body-md-size)', color: 'var(--on-surface)' }}
        {...rest} />
      {value ? <button onClick={() => onChange && onChange('')} aria-label="Clear" style={{ border: 'none', background: 'transparent', cursor: 'pointer', display: 'inline-flex' }}><Icon name="x" size={18} color="var(--on-surface-variant)" /></button> : null}
    </div>
  );
}
