const { Button, Icon } = window.VividSocialLibraryDesignSystem_958712;

function SiteHeader({ onSignup }) {
  const [open, setOpen] = React.useState(false);
  const links = ['Discover', 'Clubs', 'Sprints', 'Creators'];
  return (
    <header style={{ position: 'sticky', top: 0, zIndex: 20, background: 'var(--glass-white)', backdropFilter: 'blur(var(--blur-modal))', borderBottom: '1px solid var(--surface-container-high)' }}>
      <div style={{ maxWidth: 'var(--max-width-desktop)', margin: '0 auto', padding: '14px 32px', display: 'flex', alignItems: 'center', gap: 32 }}>
        <a href="#" style={{ fontFamily: 'var(--font-display)', fontWeight: 900, fontSize: 22, letterSpacing: '-0.02em', textDecoration: 'none', backgroundImage: 'var(--gradient-hype)', WebkitBackgroundClip: 'text', backgroundClip: 'text', color: 'transparent' }}>Vivid Social Library</a>
        <nav style={{ display: 'flex', gap: 24, flex: 1 }}>
          {links.map((l) => (
            <a key={l} href="#" onMouseEnter={() => setOpen(l)} onMouseLeave={() => setOpen(false)}
              style={{ fontFamily: 'var(--font-body)', fontSize: 15, fontWeight: 700, textDecoration: 'none', color: open === l ? 'var(--primary)' : 'var(--on-surface-variant)', transition: 'color var(--duration-base) linear' }}>{l}</a>
          ))}
        </nav>
        <a href="#" style={{ fontFamily: 'var(--font-body)', fontSize: 15, fontWeight: 700, textDecoration: 'none', color: 'var(--on-surface)' }}>Log in</a>
        <Button variant="primary" size="sm" iconRight="arrow-right" onClick={onSignup}>Get the app</Button>
      </div>
    </header>
  );
}

Object.assign(window, { SiteHeader });
