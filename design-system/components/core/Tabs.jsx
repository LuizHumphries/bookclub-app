import React from 'react';

/** Pill-track segmented tabs. */
export function Tabs({ items = [], value, onChange, fullWidth, style, ...rest }) {
  const active = value ?? items[0]?.id;
  return (
    <div style={{ display: 'inline-flex', gap: 4, padding: 4, background: 'var(--surface-container)', borderRadius: 'var(--radius-pill)', width: fullWidth ? '100%' : undefined, ...style }} {...rest}>
      {items.map((it) => {
        const on = it.id === active;
        return (
          <button key={it.id} onClick={() => onChange && onChange(it.id)}
            style={{
              flex: fullWidth ? 1 : undefined, height: 40, padding: '0 14px', border: 'none', cursor: 'pointer', whiteSpace: 'nowrap',
              borderRadius: 'var(--radius-pill)', fontFamily: 'var(--font-body)', fontSize: 'var(--label-bold-size)', fontWeight: 700,
              background: on ? 'var(--surface-container-lowest)' : 'transparent',
              color: on ? 'var(--primary)' : 'var(--on-surface-variant)',
              boxShadow: on ? 'var(--elevation-1)' : 'none',
              transition: 'background var(--duration-base) linear, color var(--duration-base) linear',
            }}>
            {it.label}
          </button>
        );
      })}
    </div>
  );
}
