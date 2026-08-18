const { Card, BookCover, ProgressBar, Avatar, Icon, HypeButton } = window.VividSocialLibraryDesignSystem_958712;

function CurrentReadCard({ onOpen }) {
  const b = window.VSL_DATA.currentRead;
  return (
    <Card padding="var(--card-padding)" interactive onClick={onOpen} style={{ display: 'flex', gap: 14 }}>
      <BookCover title={b.title} width={78} />
      <div style={{ flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column', gap: 4 }}>
        <span style={{ fontFamily: 'var(--font-body)', fontSize: 12, fontWeight: 700, letterSpacing: '.08em', color: 'var(--primary)' }}>{b.genre}</span>
        <span style={{ fontFamily: 'var(--font-display)', fontSize: 18, fontWeight: 800, letterSpacing: '-0.01em', color: 'var(--on-surface)' }}>{b.title}</span>
        <span style={{ fontFamily: 'var(--font-body)', fontSize: 14, color: 'var(--on-surface-variant)' }}>{b.author}</span>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'baseline', marginTop: 6 }}>
          <span style={{ fontFamily: 'var(--font-body)', fontSize: 14, fontWeight: 700, color: 'var(--primary)', whiteSpace: 'nowrap' }}>{b.pct}% Read</span>
          <span style={{ fontFamily: 'var(--font-body)', fontSize: 13, color: 'var(--on-surface-variant)', whiteSpace: 'nowrap' }}>{b.page} / {b.pages} pages</span>
        </div>
        <ProgressBar value={b.pct} tone="gradient" />
      </div>
    </Card>
  );
}

function TrendingRail({ onOpen }) {
  return (
    <div style={{ display: 'flex', gap: 'var(--gutter)', overflowX: 'auto', paddingBottom: 4 }}>
      {window.VSL_DATA.trending.map((b) => (
        <div key={b.title} onClick={onOpen} style={{ width: 116, flex: '0 0 auto', cursor: 'pointer' }}>
          <div style={{ position: 'relative' }}>
            <BookCover title={b.title} width={116} ratio={1.35} />
            <span style={{ position: 'absolute', left: 8, bottom: 8, display: 'inline-flex', alignItems: 'center', gap: 4, height: 24, padding: '0 8px', borderRadius: 'var(--radius-pill)', background: 'rgba(25,28,29,.55)', backdropFilter: 'blur(6px)', color: '#fff', fontFamily: 'var(--font-body)', fontSize: 12, fontWeight: 700 }}>
              <Icon name="flame" size={12} color="var(--secondary-container)" />{b.hype}
            </span>
          </div>
          <div style={{ marginTop: 8, fontFamily: 'var(--font-body)', fontSize: 14, fontWeight: 700, color: 'var(--on-surface)', whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>{b.title}</div>
          <div style={{ fontFamily: 'var(--font-body)', fontSize: 12, color: 'var(--on-surface-variant)' }}>{b.author}</div>
        </div>
      ))}
    </div>
  );
}

function ActivityCard({ a }) {
  const [hyped, setHyped] = React.useState(false);
  return (
    <Card padding="var(--card-padding)" style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
        <Avatar name={a.name} size={40} live={!a.rating} />
        <div style={{ flex: 1, minWidth: 0 }}>
          <div style={{ fontFamily: 'var(--font-body)', fontSize: 15, color: 'var(--on-surface)' }}>
            <strong style={{ fontWeight: 700 }}>{a.name}</strong> {a.action}
          </div>
          <div style={{ fontFamily: 'var(--font-body)', fontSize: 12, color: 'var(--on-surface-variant)' }}>{a.time}</div>
        </div>
        {a.rating != null
          ? <span style={{ display: 'flex', gap: 2 }}>{[0,1,2,3,4].map((i) => <Icon key={i} name="star" size={14} color={i < a.rating ? 'var(--secondary-container)' : 'var(--outline-variant)'} />)}</span>
          : <button onClick={() => setHyped(!hyped)} aria-label="Hype" style={{ border: 'none', background: 'transparent', cursor: 'pointer', display: 'inline-flex' }}><Icon name="heart" size={20} color={hyped ? 'var(--secondary)' : 'var(--outline)'} /></button>}
      </div>
      <div style={{ display: 'flex', gap: 12, padding: 12, borderRadius: 'var(--radius-default)', background: 'var(--surface-container-low)' }}>
        <BookCover title={a.book} width={52} />
        <div style={{ minWidth: 0 }}>
          <div style={{ fontFamily: 'var(--font-display)', fontSize: 15, fontWeight: 700, color: 'var(--on-surface)' }}>{a.book}</div>
          <div style={{ fontFamily: 'var(--font-body)', fontSize: 13, lineHeight: '20px', color: 'var(--on-surface-variant)', textWrap: 'pretty' }}>{a.quote ? '"' + a.quote + '"' : a.note}</div>
        </div>
      </div>
    </Card>
  );
}

function HomeScreen({ onOpenBook, onSeeAll }) {
  const D = window.VSL_DATA;
  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 'var(--stack-lg)', padding: 'var(--stack-md) var(--container-margin) var(--stack-md)' }}>
      <div><SectionHeader title="Your Current Read" /><CurrentReadCard onOpen={onOpenBook} /></div>
      <div><SectionHeader title="What's Trending" action="See All" onAction={onSeeAll} /><TrendingRail onOpen={onOpenBook} /></div>
      <div>
        <SectionHeader title="Friend Activity" />
        <div style={{ display: 'flex', flexDirection: 'column', gap: 'var(--stack-sm)' }}>
          {D.friendActivity.map((a) => <ActivityCard key={a.name} a={a} />)}
        </div>
      </div>
    </div>
  );
}

Object.assign(window, { HomeScreen, CurrentReadCard, TrendingRail, ActivityCard });
