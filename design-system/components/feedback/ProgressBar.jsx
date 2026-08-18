import React from 'react';

/** 12px reading progress bar: cobalt-tint track, Neon Mint fill. */
export function ProgressBar({ value = 0, label, showValue, tone = 'mint', style, ...rest }) {
  const pct = Math.max(0, Math.min(100, value));
  const fill = tone === 'mint' ? 'var(--tertiary-container)' : 'var(--gradient-hype)';
  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 6, fontFamily: 'var(--font-body)', ...style }} {...rest}>
      {(label || showValue) && (
        <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 'var(--label-sm-size)', fontWeight: 700, color: 'var(--on-surface-variant)' }}>
          <span>{label}</span>{showValue && <span>{Math.round(pct)}%</span>}
        </div>
      )}
      <div role="progressbar" aria-valuenow={pct} style={{ height: 'var(--progress-height)', borderRadius: 'var(--radius-pill)', background: 'var(--primary-tint-10)', overflow: 'hidden' }}>
        <div style={{ width: pct + '%', height: '100%', borderRadius: 'var(--radius-pill)', background: fill, transition: 'width var(--duration-slow) var(--ease-out-expressive)' }} />
      </div>
    </div>
  );
}
