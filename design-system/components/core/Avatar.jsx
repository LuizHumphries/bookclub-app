import React from 'react';

/** Circular avatar. `live` adds the 2px cobalt-to-orange story ring. */
export function Avatar({ src, name = '', size = 44, live, style, ...rest }) {
  const initials = name.split(' ').filter(Boolean).slice(0, 2).map((n) => n[0].toUpperCase()).join('');
  const inner = (
    <div style={{
      width: live ? size - 6 : size, height: live ? size - 6 : size, borderRadius: 'var(--radius-full)',
      background: src ? `center/cover no-repeat url(${src})` : 'var(--primary-fixed)',
      color: 'var(--on-primary-fixed)', display: 'flex', alignItems: 'center', justifyContent: 'center',
      fontFamily: 'var(--font-display)', fontWeight: 800, fontSize: Math.round(size * 0.36),
      boxShadow: live ? '0 0 0 2px var(--surface-container-lowest)' : undefined, overflow: 'hidden', flex: '0 0 auto',
    }}>{!src && initials}</div>
  );
  if (!live) return <div style={{ display: 'inline-flex', ...style }} {...rest}>{inner}</div>;
  return (
    <div style={{ display: 'inline-flex', alignItems: 'center', justifyContent: 'center', width: size, height: size, borderRadius: 'var(--radius-full)', background: 'var(--gradient-story-ring)', flex: '0 0 auto', ...style }} {...rest}>
      {inner}
    </div>
  );
}
