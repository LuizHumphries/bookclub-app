const { Card, BookCover, Chip, Button, Icon, Avatar, IconButton } = window.VividSocialLibraryDesignSystem_958712;

function SquadCard({ s, onOpen }) {
  return (
    <Card padding="var(--card-padding)" interactive onClick={onOpen} style={{ width: 268, flex: '0 0 auto', display: 'flex', flexDirection: 'column', gap: 12 }}>
      <div style={{ position: 'relative', height: 112, borderRadius: 'var(--radius-default)', background: 'var(--gradient-hype)', overflow: 'hidden' }}>
        <span style={{ position: 'absolute', top: 10, left: 10, display: 'inline-flex', alignItems: 'center', gap: 6, height: 26, padding: '0 10px', borderRadius: 'var(--radius-pill)', background: 'var(--surface-container-lowest)', fontFamily: 'var(--font-body)', fontSize: 12, fontWeight: 700, color: 'var(--on-surface)' }}>
          {s.status === 'Active now' && <span style={{ width: 8, height: 8, borderRadius: 'var(--radius-full)', background: 'var(--tertiary-fixed-dim)' }} />}{s.status}
        </span>
      </div>
      <div>
        <div style={{ fontFamily: 'var(--font-display)', fontSize: 18, fontWeight: 800, letterSpacing: '-0.01em', color: 'var(--on-surface)' }}>{s.name}</div>
        <div style={{ fontFamily: 'var(--font-body)', fontSize: 14, color: 'var(--on-surface-variant)' }}>{s.body}</div>
      </div>
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
        <span style={{ display: 'flex', alignItems: 'center' }}>
          {['Mira O', 'Jae L', 'Priya S'].slice(0, s.members).map((n, i) => <span key={n} style={{ marginLeft: i ? -10 : 0 }}><Avatar name={n} size={30} /></span>)}
          {s.extra > 0 && <span style={{ marginLeft: -10, width: 30, height: 30, borderRadius: 'var(--radius-full)', background: 'var(--secondary-fixed)', color: 'var(--on-secondary-fixed-variant)', fontFamily: 'var(--font-body)', fontSize: 12, fontWeight: 700, display: 'inline-flex', alignItems: 'center', justifyContent: 'center' }}>+{s.extra}</span>}
        </span>
        <span style={{ position: 'relative', display: 'inline-flex' }}>
          <IconButton icon="message-circle" label="Open thread" variant="tonal" size={38} />
          {s.unread && <span style={{ position: 'absolute', top: 0, right: 0, width: 10, height: 10, borderRadius: 'var(--radius-full)', background: 'var(--secondary-container)', boxShadow: '0 0 0 2px var(--surface-container-lowest)' }} />}
        </span>
      </div>
    </Card>
  );
}

function ClubsScreen({ onOpen }) {
  const D = window.VSL_DATA;
  const [joined, setJoined] = React.useState({});
  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 'var(--stack-lg)', padding: 'var(--stack-md) 0 var(--stack-md)' }}>
      <div style={{ padding: '0 var(--container-margin)' }}>
        <SectionHeader title="Your Squads" action="View All" />
      </div>
      <div style={{ display: 'flex', gap: 'var(--gutter)', overflowX: 'auto', padding: '0 var(--container-margin)', marginTop: 'calc(-1 * var(--stack-lg) + var(--stack-sm))' }}>
        {D.squads.map((s) => <SquadCard key={s.name} s={s} onOpen={onOpen} />)}
      </div>

      <div style={{ padding: '0 var(--container-margin)' }}>
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 'var(--stack-sm)' }}>
          <h2 style={{ margin: 0, fontFamily: 'var(--font-display)', fontSize: 22, fontWeight: 800, letterSpacing: '-0.02em', color: 'var(--on-surface)' }}>Trending Nooks</h2>
          <IconButton icon="sliders-horizontal" label="Filter" variant="tonal" size={38} />
        </div>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 'var(--stack-sm)' }}>
          {D.nooks.map((n) => (
            <Card key={n.title} padding="var(--card-padding)" style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
              <div style={{ display: 'flex', gap: 14 }}>
                <BookCover title={n.title} width={72} />
                <div style={{ flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column', gap: 8 }}>
                  <div style={{ display: 'flex', gap: 8 }}>
                    {n.tags.map((t, i) => (
                      <span key={t} style={{ height: 26, padding: '0 10px', borderRadius: 'var(--radius-pill)', display: 'inline-flex', alignItems: 'center', fontFamily: 'var(--font-body)', fontSize: 13, fontWeight: 700, background: i === 0 ? 'var(--tertiary-fixed)' : 'var(--secondary-fixed)', color: i === 0 ? 'var(--on-tertiary-fixed-variant)' : 'var(--on-secondary-fixed-variant)' }}>{t}</span>
                    ))}
                  </div>
                  <div style={{ fontFamily: 'var(--font-display)', fontSize: 18, fontWeight: 800, letterSpacing: '-0.01em', color: 'var(--on-surface)' }}>{n.title}</div>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 6, fontFamily: 'var(--font-body)', fontSize: 14, color: 'var(--on-surface-variant)' }}>
                    <Icon name="users" size={16} />{n.members}
                  </div>
                </div>
              </div>
              <Button variant={n.cta === 'Join Nook' ? 'primary' : 'tonal'} size="md" fullWidth onClick={() => setJoined((j) => ({ ...j, [n.title]: true }))}>
                {joined[n.title] ? 'Joined' : n.cta}
              </Button>
            </Card>
          ))}
        </div>
      </div>
    </div>
  );
}

Object.assign(window, { ClubsScreen, SquadCard });
