import React from 'react';
import { Icon } from '../core/Icon.jsx';

const SPARKS = [-70, -35, 0, 35, 70];

/** The "Hype" like button — bursts Sunset Orange sparkles on tap. */
export function HypeButton({ count = 0, hyped, onToggle, style, ...rest }) {
  const [burst, setBurst] = React.useState(0);
  const on = !!hyped;
  const fire = () => { setBurst((b) => b + 1); onToggle && onToggle(!on); };
  return (
    <button onClick={fire} aria-pressed={on}
      style={{ position: 'relative', display: 'inline-flex', alignItems: 'center', gap: 8, height: 40, padding: '0 16px', border: 'none', borderRadius: 'var(--radius-pill)', cursor: 'pointer', fontFamily: 'var(--font-body)', fontSize: 'var(--label-bold-size)', fontWeight: 700, background: on ? 'var(--secondary-fixed)' : 'transparent', color: on ? 'var(--on-secondary-fixed-variant)' : 'var(--on-surface-variant)', transition: 'background var(--duration-base) linear, color var(--duration-base) linear', ...style }} {...rest}>
      <Icon name="flame" size={18} color={on ? 'var(--secondary)' : 'currentColor'} />
      {count > 0 ? count.toLocaleString() : 'Hype'}
      {burst > 0 && (
        <span key={burst} aria-hidden="true" style={{ position: 'absolute', inset: 0, pointerEvents: 'none' }}>
          {SPARKS.map((deg, i) => (
            <span key={i} style={{
              position: 'absolute', left: 20, top: 18, width: 6, height: 6, borderRadius: 'var(--radius-full)',
              background: i % 2 ? 'var(--secondary-container)' : 'var(--primary-container)',
              animation: `vslHypeSpark var(--duration-burst) var(--ease-out-expressive) forwards`,
              transform: `rotate(${deg}deg)`,
            }} />
          ))}
        </span>
      )}
      <style>{'@keyframes vslHypeSpark{0%{opacity:1;translate:0 0;scale:1}100%{opacity:0;translate:0 -26px;scale:.4}}'}</style>
    </button>
  );
}
