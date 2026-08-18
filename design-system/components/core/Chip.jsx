import React from 'react';
import { Icon } from './Icon.jsx';

/** Selectable pill for genres and filters. Labels read as hashtags: #Fantasy. */
export function Chip({ selected, icon, size = 'md', onDismiss, children, style, ...rest }) {
  const h = size === 'sm' ? 28 : 36;
  return (
    <span
      role="button"
      tabIndex={0}
      style={{
        display: 'inline-flex', alignItems: 'center', gap: 6, height: h, padding: onDismiss ? '0 8px 0 14px' : '0 14px',
        borderRadius: 'var(--radius-pill)', fontFamily: 'var(--font-body)', fontSize: 'var(--label-bold-size)', fontWeight: 700, cursor: 'pointer', whiteSpace: 'nowrap',
        background: selected ? 'var(--primary)' : 'var(--surface-container-lowest)',
        color: selected ? 'var(--on-primary)' : 'var(--on-surface-variant)',
        border: selected ? '1px solid transparent' : '1px solid var(--outline-variant)',
        transition: 'background var(--duration-base) linear, color var(--duration-base) linear',
        ...style,
      }}
      {...rest}
    >
      {icon && <Icon name={icon} size={14} />}
      {children}
      {onDismiss && (
        <button onClick={(e) => { e.stopPropagation(); onDismiss(); }} aria-label="Remove" style={{ display: 'inline-flex', border: 'none', background: 'transparent', color: 'inherit', cursor: 'pointer', padding: 2 }}>
          <Icon name="x" size={14} />
        </button>
      )}
    </span>
  );
}
