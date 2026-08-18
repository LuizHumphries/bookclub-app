import React from 'react';
import { IconButton } from '../core/IconButton.jsx';

/** Glassmorphic modal: blurred white scrim over the feed. */
export function Dialog({ open, onClose, title, children, footer, width = 440, style, ...rest }) {
  if (!open) return null;
  return (
    <div onClick={onClose} style={{ position: 'absolute', inset: 0, display: 'flex', alignItems: 'center', justifyContent: 'center', padding: 'var(--container-margin)', background: 'var(--glass-white)', backdropFilter: 'blur(var(--blur-modal))', WebkitBackdropFilter: 'blur(var(--blur-modal))', zIndex: 40 }}>
      <div onClick={(e) => e.stopPropagation()} role="dialog" aria-modal="true"
        style={{ width: '100%', maxWidth: width, background: 'var(--surface-container-lowest)', borderRadius: 'var(--radius-md)', boxShadow: 'var(--elevation-3)', padding: 'var(--card-padding-lg)', display: 'flex', flexDirection: 'column', gap: 'var(--stack-sm)', ...style }} {...rest}>
        <div style={{ display: 'flex', alignItems: 'flex-start', justifyContent: 'space-between', gap: 12 }}>
          <h2 style={{ margin: 0, fontFamily: 'var(--font-display)', fontSize: 'var(--headline-md-size)', fontWeight: 700, lineHeight: 'var(--headline-md-lh)', color: 'var(--on-surface)' }}>{title}</h2>
          {onClose && <IconButton icon="x" label="Close" variant="plain" size={36} onClick={onClose} />}
        </div>
        <div style={{ fontFamily: 'var(--font-body)', fontSize: 'var(--body-md-size)', lineHeight: 'var(--body-md-lh)', color: 'var(--on-surface-variant)' }}>{children}</div>
        {footer && <div style={{ display: 'flex', gap: 12, justifyContent: 'flex-end', marginTop: 8 }}>{footer}</div>}
      </div>
    </div>
  );
}
