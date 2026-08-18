import React from 'react';

/** Hover/focus tooltip on the inverse surface. */
export function Tooltip({ content, placement = 'top', children, style, ...rest }) {
  const [show, setShow] = React.useState(false);
  const pos = {
    top: { bottom: '100%', left: '50%', transform: 'translate(-50%,-8px)' },
    bottom: { top: '100%', left: '50%', transform: 'translate(-50%,8px)' },
    left: { right: '100%', top: '50%', transform: 'translate(-8px,-50%)' },
    right: { left: '100%', top: '50%', transform: 'translate(8px,-50%)' },
  }[placement];
  return (
    <span style={{ position: 'relative', display: 'inline-flex', ...style }}
      onMouseEnter={() => setShow(true)} onMouseLeave={() => setShow(false)} onFocus={() => setShow(true)} onBlur={() => setShow(false)} {...rest}>
      {children}
      <span role="tooltip" style={{
        position: 'absolute', ...pos, whiteSpace: 'nowrap', pointerEvents: 'none', zIndex: 30,
        background: 'var(--inverse-surface)', color: 'var(--inverse-on-surface)', padding: '6px 12px',
        borderRadius: 'var(--radius-sm)', fontFamily: 'var(--font-body)', fontSize: 'var(--label-sm-size)', fontWeight: 500,
        opacity: show ? 1 : 0, transition: 'opacity var(--duration-fast) linear',
      }}>{content}</span>
    </span>
  );
}
