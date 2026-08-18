const { Icon, Avatar, Badge } = window.VividSocialLibraryDesignSystem_958712;

function StatusBar() {
  return (
    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', padding: '10px 24px 0', fontFamily: 'var(--font-body)', fontSize: 13, fontWeight: 700, color: 'var(--on-surface)' }}>
      <span>9:41</span>
      <span style={{ display: 'flex', gap: 6, alignItems: 'center' }}><Icon name="signal" size={14} /><Icon name="wifi" size={14} /><Icon name="battery-full" size={16} /></span>
    </div>
  );
}

function TopBar({ title, wordmark, onCompose }) {
  return (
    <div style={{ display: 'flex', alignItems: 'center', gap: 12, padding: '10px var(--container-margin) 14px', background: 'var(--surface-container-lowest)', borderBottom: '1px solid var(--surface-container-high)' }}>
      {wordmark
        ? <div style={{ flex: 1, fontFamily: 'var(--font-display)', fontWeight: 900, fontSize: 22, letterSpacing: '-0.02em', color: 'var(--on-surface)' }}>Bookclub</div>
        : <div style={{ flex: 1, textAlign: 'center', fontFamily: 'var(--font-display)', fontWeight: 800, fontSize: 18, color: 'var(--on-surface)' }}>{title}</div>}
      <span style={{ position: 'relative', display: 'inline-flex' }}>
        <Icon name="bell" size={22} color="var(--primary)" />
        <span style={{ position: 'absolute', top: -2, right: -2, width: 8, height: 8, borderRadius: 'var(--radius-full)', background: 'var(--secondary-container)' }} />
      </span>
      {onCompose && <button onClick={onCompose} aria-label="New post" style={{ border: 'none', background: 'transparent', cursor: 'pointer', display: 'inline-flex' }}><Icon name="plus" size={22} color="var(--primary)" /></button>}
      <Avatar name={window.VSL_DATA.me.name} size={32} />
    </div>
  );
}

const NAV = [
  { id: 'home', icon: 'house', label: 'Home' },
  { id: 'discover', icon: 'compass', label: 'Discover' },
  { id: 'library', icon: 'book-open', label: 'Library' },
  { id: 'clubs', icon: 'users', label: 'Clubs' },
  { id: 'account', icon: 'settings', label: 'Account' },
];

function BottomNav({ tab, onTab }) {
  return (
    <div style={{ display: 'flex', gap: 2, padding: '10px 8px 22px', background: 'var(--surface-container-lowest)', borderTop: '1px solid var(--surface-container-high)' }}>
      {NAV.map((n) => {
        const on = n.id === tab;
        return (
          <button key={n.id} onClick={() => onTab(n.id)} style={{ flex: 1, minHeight: 'var(--tap-target)', border: 'none', background: 'transparent', cursor: 'pointer', display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 4, fontFamily: 'var(--font-body)', fontSize: 11, fontWeight: on ? 700 : 500, color: on ? 'var(--primary)' : 'var(--on-surface-variant)' }}>
            <Icon name={n.icon} size={22} />{n.label}
          </button>
        );
      })}
    </div>
  );
}

function Phone({ children }) {
  return (
    <div style={{ width: 390, height: 844, background: 'var(--surface)', borderRadius: 44, boxShadow: 'var(--elevation-3)', overflow: 'hidden', position: 'relative', display: 'flex', flexDirection: 'column' }}>{children}</div>
  );
}

function SectionHeader({ title, action, onAction }) {
  return (
    <div style={{ display: 'flex', alignItems: 'baseline', justifyContent: 'space-between', marginBottom: 'var(--stack-sm)' }}>
      <h2 style={{ margin: 0, fontFamily: 'var(--font-display)', fontSize: 22, fontWeight: 800, letterSpacing: '-0.02em', color: 'var(--on-surface)' }}>{title}</h2>
      {action && <span onClick={onAction} style={{ fontFamily: 'var(--font-body)', fontSize: 14, fontWeight: 700, color: 'var(--primary)', cursor: 'pointer' }}>{action}</span>}
    </div>
  );
}

Object.assign(window, { StatusBar, TopBar, BottomNav, Phone, SectionHeader, NAV });
