import React from 'react';
import { Badge } from '../core/Badge.jsx';

/** Book cover tile — the one sharp-cornered surface in the system (4px). */
export function BookCover({ src, title = '', author = '', width = 104, ratio = 1.5, badge, style, ...rest }) {
  const height = Math.round(width * ratio);
  return (
    <div style={{ position: 'relative', width, flex: '0 0 auto', ...style }} {...rest}>
      <div style={{
        width, height, borderRadius: 'var(--radius-cover)', overflow: 'hidden', boxShadow: 'var(--elevation-1)',
        background: src ? `center/cover no-repeat url(${src})` : 'var(--gradient-hype)',
        display: 'flex', alignItems: 'flex-end', padding: src ? 0 : 10, boxSizing: 'border-box',
      }}>
        {!src && width >= 64 && (
          <span style={{ fontFamily: 'var(--font-display)', fontWeight: 900, fontSize: Math.max(11, Math.round(width * 0.12)), lineHeight: 1.15, letterSpacing: '-0.01em', color: 'var(--on-primary)', textTransform: 'uppercase', overflowWrap: 'break-word', wordBreak: 'normal', hyphens: 'none', display: '-webkit-box', WebkitBoxOrient: 'vertical', WebkitLineClamp: 3, overflow: 'hidden' }}>{title}</span>
        )}
      </div>
      {badge && <span style={{ position: 'absolute', top: -8, left: -6 }}><Badge tone="secondary" icon="flame">{badge}</Badge></span>}
      {author && <div style={{ marginTop: 8, fontFamily: 'var(--font-body)', fontSize: 'var(--label-sm-size)', fontWeight: 500, color: 'var(--on-surface-variant)' }}>{author}</div>}
    </div>
  );
}
