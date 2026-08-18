const { Input, Button, Icon } = window.VividSocialLibraryDesignSystem_958712;

function SiteFooter() {
  const [email, setEmail] = React.useState('');
  const cols = [
    { h: 'Product', l: ['Discover', 'Clubs', 'Sprints', 'Shelves'] },
    { h: 'Community', l: ['Creators', 'Guidelines', 'Safety', 'Status'] },
    { h: 'Company', l: ['About', 'Careers', 'Press', 'Contact'] },
  ];
  return (
    <footer style={{ background: 'var(--inverse-surface)', color: 'var(--inverse-on-surface)', marginTop: 40 }}>
      <div style={{ maxWidth: 'var(--max-width-desktop)', margin: '0 auto', padding: '56px 32px 32px', display: 'grid', gridTemplateColumns: '1.4fr 1fr 1fr 1fr', gap: 40 }}>
        <div>
          <div style={{ fontFamily: 'var(--font-display)', fontWeight: 900, fontSize: 22, letterSpacing: '-0.02em', marginBottom: 12 }}>Vivid Social Library</div>
          <p style={{ margin: '0 0 16px', fontFamily: 'var(--font-body)', fontSize: 14, lineHeight: '22px', opacity: .78, maxWidth: 300 }}>Weekly: three books the feed is losing its mind over.</p>
          <div style={{ display: 'flex', gap: 10, alignItems: 'flex-start' }}>
            <Input value={email} onChange={setEmail} placeholder="you@readmail.com" iconLeft="mail" style={{ flex: 1 }} />
            <Button variant="primary" size="lg">Join</Button>
          </div>
        </div>
        {cols.map((c) => (
          <div key={c.h}>
            <div style={{ fontFamily: 'var(--font-body)', fontSize: 12, fontWeight: 700, letterSpacing: '.1em', textTransform: 'uppercase', opacity: .6, marginBottom: 14 }}>{c.h}</div>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
              {c.l.map((l) => <a key={l} href="#" style={{ fontFamily: 'var(--font-body)', fontSize: 14, color: 'var(--inverse-on-surface)', textDecoration: 'none', opacity: .82 }}>{l}</a>)}
            </div>
          </div>
        ))}
      </div>
      <div style={{ maxWidth: 'var(--max-width-desktop)', margin: '0 auto', padding: '20px 32px 40px', borderTop: '1px solid rgba(255,255,255,.14)', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <span style={{ fontFamily: 'var(--font-body)', fontSize: 12, opacity: .6 }}>© 2026 Vivid Social Library</span>
        <span style={{ display: 'flex', gap: 16, opacity: .8 }}>{['instagram', 'youtube', 'twitch'].map((i) => <Icon key={i} name={i} size={18} />)}</span>
      </div>
    </footer>
  );
}

Object.assign(window, { SiteFooter });
