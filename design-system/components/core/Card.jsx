import React from 'react';

/** Level-1 surface: white, ultra-rounded, cobalt-tinted ambient shadow. */
export function Card({ level = 1, padding = 'var(--card-padding-lg)', interactive, radius = 'var(--radius-card)', children, style, ...rest }) {
  const [pressed, setPressed] = React.useState(false);
  const shadow = ['var(--elevation-0)', 'var(--elevation-1)', 'var(--elevation-2)', 'var(--elevation-3)'][level] || 'var(--elevation-1)';
  return (
    <div
      onPointerDown={interactive ? () => setPressed(true) : undefined}
      onPointerUp={interactive ? () => setPressed(false) : undefined}
      onPointerLeave={interactive ? () => setPressed(false) : undefined}
      style={{
        background: 'var(--surface-container-lowest)', borderRadius: radius, padding,
        boxShadow: pressed ? 'var(--elevation-press)' : shadow,
        transform: pressed ? 'scale(var(--press-scale))' : 'scale(1)',
        transition: 'transform var(--duration-fast) var(--ease-standard), box-shadow var(--duration-base) var(--ease-standard)',
        cursor: interactive ? 'pointer' : undefined,
        ...style,
      }}
      {...rest}
    >
      {children}
    </div>
  );
}
