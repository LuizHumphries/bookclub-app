import React from 'react';
import { Card } from '../core/Card.jsx';
import { Avatar } from '../core/Avatar.jsx';
import { Chip } from '../core/Chip.jsx';
import { Icon } from '../core/Icon.jsx';
import { IconButton } from '../core/IconButton.jsx';
import { HypeButton } from './HypeButton.jsx';
import { BookCover } from './BookCover.jsx';

/** Social feed card: avatar header, content body, Hype / Discuss / Share footer. */
export function InteractionCard({ user = {}, timestamp, body, book, tags = [], hypeCount = 0, hyped, onToggleHype, commentCount = 0, onDiscuss, onShare, style, ...rest }) {
  return (
    <Card padding="var(--card-padding-lg)" style={{ display: 'flex', flexDirection: 'column', gap: 'var(--stack-sm)', ...style }} {...rest}>
      <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
        <Avatar name={user.name} src={user.avatar} size={44} live={user.live} />
        <div style={{ flex: 1, minWidth: 0 }}>
          <div style={{ fontFamily: 'var(--font-body)', fontSize: 'var(--label-bold-size)', fontWeight: 700, color: 'var(--on-surface)' }}>{user.name}</div>
          <div style={{ fontFamily: 'var(--font-body)', fontSize: 'var(--label-sm-size)', fontWeight: 500, color: 'var(--on-surface-variant)' }}>{user.handle ? user.handle + ' · ' : ''}{timestamp}</div>
        </div>
        <IconButton icon="more-horizontal" label="More" variant="plain" size={36} />
      </div>

      {body && <p style={{ margin: 0, fontFamily: 'var(--font-body)', fontSize: 'var(--body-md-size)', lineHeight: 'var(--body-md-lh)', color: 'var(--on-surface)', textWrap: 'pretty' }}>{body}</p>}

      {book && (
        <div style={{ display: 'flex', gap: 16, alignItems: 'center', padding: 12, borderRadius: 'var(--radius-default)', background: 'var(--surface-container-low)' }}>
          <BookCover src={book.cover} title={book.title} width={64} />
          <div style={{ minWidth: 0 }}>
            <div style={{ fontFamily: 'var(--font-display)', fontSize: 'var(--body-md-size)', fontWeight: 700, color: 'var(--on-surface)' }}>{book.title}</div>
            <div style={{ fontFamily: 'var(--font-body)', fontSize: 'var(--label-sm-size)', color: 'var(--on-surface-variant)' }}>{book.author}</div>
            {book.rating != null && (
              <div style={{ display: 'flex', gap: 2, marginTop: 6 }}>
                {[0,1,2,3,4].map((i) => <Icon key={i} name="star" size={14} color={i < book.rating ? 'var(--secondary-container)' : 'var(--outline-variant)'} />)}
              </div>
            )}
          </div>
        </div>
      )}

      {tags.length > 0 && (
        <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
          {tags.map((t) => <Chip key={t} size="sm">{t}</Chip>)}
        </div>
      )}

      <div style={{ display: 'flex', alignItems: 'center', gap: 4, borderTop: '1px solid var(--surface-container-high)', paddingTop: 8, marginTop: 4 }}>
        <HypeButton count={hypeCount} hyped={hyped} onToggle={onToggleHype} />
        <button onClick={onDiscuss} style={{ display: 'inline-flex', alignItems: 'center', gap: 8, height: 40, padding: '0 16px', border: 'none', background: 'transparent', borderRadius: 'var(--radius-pill)', cursor: 'pointer', fontFamily: 'var(--font-body)', fontSize: 'var(--label-bold-size)', fontWeight: 700, color: 'var(--on-surface-variant)' }}>
          <Icon name="message-circle" size={18} />{commentCount > 0 ? commentCount : 'Discuss'}
        </button>
        <button onClick={onShare} style={{ display: 'inline-flex', alignItems: 'center', gap: 8, height: 40, padding: '0 16px', border: 'none', background: 'transparent', borderRadius: 'var(--radius-pill)', cursor: 'pointer', fontFamily: 'var(--font-body)', fontSize: 'var(--label-bold-size)', fontWeight: 700, color: 'var(--on-surface-variant)', marginLeft: 'auto' }}>
          <Icon name="share-2" size={18} />Share
        </button>
      </div>
    </Card>
  );
}
