const { Card, Icon, ProgressBar, BookCover, Badge, Button, Avatar } = window.VividSocialLibraryDesignSystem_958712;

function SectionTitle({ eyebrow, title, sub }) {
  return (
    <div style={{ maxWidth: 620, marginBottom: 'var(--stack-lg)' }}>
      {eyebrow && <div style={{ fontFamily: 'var(--font-body)', fontSize: 12, fontWeight: 700, letterSpacing: '.1em', textTransform: 'uppercase', color: 'var(--primary)', marginBottom: 10 }}>{eyebrow}</div>}
      <h2 style={{ margin: 0, fontFamily: 'var(--font-display)', fontWeight: 800, fontSize: 'var(--headline-lg-size)', lineHeight: 'var(--headline-lg-lh)', letterSpacing: '-0.01em', color: 'var(--on-surface)' }}>{title}</h2>
      {sub && <p style={{ margin: '12px 0 0', fontFamily: 'var(--font-body)', fontSize: 'var(--body-md-size)', lineHeight: 'var(--body-md-lh)', color: 'var(--on-surface-variant)', textWrap: 'pretty' }}>{sub}</p>}
    </div>
  );
}

function FeatureGrid() {
  const items = [
    { icon: 'flame', title: 'Hype, not likes', body: 'One tap that actually means something — and a sparkle burst to prove it.', tone: 'var(--secondary-fixed)', fg: 'var(--on-secondary-fixed-variant)' },
    { icon: 'timer', title: 'Reading sprints', body: 'Timed sessions with your friends. Pages counted, streaks kept.', tone: 'var(--primary-fixed)', fg: 'var(--on-primary-fixed-variant)' },
    { icon: 'users', title: 'Clubs that move', body: 'Threads per chapter, so nobody spoils and everybody talks.', tone: 'var(--tertiary-fixed)', fg: 'var(--on-tertiary-fixed-variant)' },
  ];
  return (
    <section style={{ maxWidth: 'var(--max-width-desktop)', margin: '0 auto', padding: '40px 32px' }}>
      <SectionTitle eyebrow="Why it's different" title="Built for readers who post" sub="Everything a book club wishes it had, at the pace of a short-form feed." />
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 'var(--gutter)' }}>
        {items.map((it) => (
          <Card key={it.title} interactive style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
            <span style={{ width: 52, height: 52, borderRadius: 'var(--radius-default)', background: it.tone, display: 'inline-flex', alignItems: 'center', justifyContent: 'center' }}><Icon name={it.icon} size={24} color={it.fg} /></span>
            <div style={{ fontFamily: 'var(--font-display)', fontWeight: 700, fontSize: 'var(--headline-md-size)', lineHeight: '30px', letterSpacing: '-0.01em' }}>{it.title}</div>
            <p style={{ margin: 0, fontFamily: 'var(--font-body)', fontSize: 'var(--body-md-size)', lineHeight: 'var(--body-md-lh)', color: 'var(--on-surface-variant)' }}>{it.body}</p>
          </Card>
        ))}
      </div>
    </section>
  );
}

function TrendingStrip() {
  const books = [
    { title: 'Night Static', author: 'K. Mbeki', badge: 'TRENDING' },
    { title: 'Ledger of Small Gods', author: 'H. Idris' },
    { title: 'Paper Cathedral', author: 'S. Nazari' },
    { title: 'Ten Wild Summers', author: 'C. Oyelaran' },
    { title: 'Salt & Signal', author: 'A. Duarte' },
    { title: 'The Ash Alphabet', author: 'R. Vance' },
  ];
  return (
    <section style={{ maxWidth: 'var(--max-width-desktop)', margin: '0 auto', padding: '40px 32px' }}>
      <SectionTitle eyebrow="Trending this week" title="What the feed can't put down" />
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(6, 1fr)', gap: 'var(--gutter)' }}>
        {books.map((b) => <BookCover key={b.title} title={b.title} author={b.author} badge={b.badge} width={168} />)}
      </div>
    </section>
  );
}

function SprintBand() {
  return (
    <section style={{ maxWidth: 'var(--max-width-desktop)', margin: '0 auto', padding: '40px 32px' }}>
      <div style={{ background: 'var(--gradient-hype)', borderRadius: 'var(--radius-lg)', padding: 40, display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 40, alignItems: 'center', boxShadow: 'var(--elevation-3)' }}>
        <div style={{ color: '#fff' }}>
          <h2 style={{ margin: '0 0 12px', fontFamily: 'var(--font-display)', fontWeight: 900, fontSize: 40, lineHeight: '44px', letterSpacing: '-0.02em' }}>Sprint tonight at 9.</h2>
          <p style={{ margin: '0 0 20px', fontFamily: 'var(--font-body)', fontSize: 'var(--body-lg-size)', lineHeight: 'var(--body-lg-lh)', opacity: .92, maxWidth: 420 }}>Sixty minutes, your friends, one shared page count. Bail anytime — the streak forgives once.</p>
          <button style={{ height: 56, padding: '0 28px', borderRadius: 'var(--radius-pill)', border: 'none', background: '#fff', color: 'var(--primary)', fontFamily: 'var(--font-body)', fontWeight: 700, fontSize: 16, cursor: 'pointer', boxShadow: 'var(--elevation-2)' }}>Join the sprint</button>
        </div>
        <Card style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <div style={{ fontFamily: 'var(--font-display)', fontWeight: 800, fontSize: 18 }}>Friday night sprint</div>
            <Badge tone="gradient" icon="radio">LIVE</Badge>
          </div>
          <ProgressBar value={74} label="Group page goal" showValue />
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <span style={{ display: 'flex' }}>{['Mira Okafor', 'Jae Lin', 'Priya Shah'].map((n, i) => <span key={n} style={{ marginLeft: i ? -10 : 0 }}><Avatar name={n} size={32} live /></span>)}</span>
            <span style={{ fontFamily: 'var(--font-body)', fontSize: 13, color: 'var(--on-surface-variant)' }}>+9 readers · 22 min left</span>
          </div>
        </Card>
      </div>
    </section>
  );
}

Object.assign(window, { FeatureGrid, TrendingStrip, SprintBand, SectionTitle });
