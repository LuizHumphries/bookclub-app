const { Card, Avatar, Badge, Chip, Switch, Button, Icon, ProgressBar, BookCover } = window.VividSocialLibraryDesignSystem_958712;

function Stat({ n, l }) {
  return (
    <div style={{ flex: 1, textAlign: 'center' }}>
      <div style={{ fontFamily: 'var(--font-display)', fontWeight: 900, fontSize: 22, letterSpacing: '-0.01em', color: 'var(--on-surface)' }}>{n}</div>
      <div style={{ fontFamily: 'var(--font-body)', fontSize: 11, fontWeight: 500, color: 'var(--on-surface-variant)' }}>{l}</div>
    </div>
  );
}

function AccountScreen() {
  const D = window.VSL_DATA;
  const [pub, setPub] = React.useState(true);
  const [notify, setNotify] = React.useState(true);
  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 'var(--stack-md)', padding: 'var(--stack-md) var(--container-margin) var(--stack-md)' }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: 16 }}>
        <Avatar name={D.me.name} size={76} live />
        <div style={{ flex: 1, minWidth: 0 }}>
          <div style={{ fontFamily: 'var(--font-display)', fontWeight: 800, fontSize: 22, letterSpacing: '-0.01em' }}>{D.me.name}</div>
          <div style={{ fontFamily: 'var(--font-body)', fontSize: 13, color: 'var(--on-surface-variant)', marginBottom: 8 }}>{D.me.handle} · 3-book streak</div>
          <div style={{ display: 'flex', gap: 6 }}><Badge tone="tertiary" icon="trending-up">Level 7</Badge><Badge tone="secondary" icon="flame">Sprinter</Badge></div>
        </div>
      </div>

      <Card padding="var(--card-padding)" style={{ display: 'flex' }}>
        <Stat n="128" l="Books" /><Stat n="41" l="Clubs" /><Stat n="12.4k" l="Hypes" /><Stat n="892" l="Friends" />
      </Card>

      <div>
        <SectionHeader title="Reading Goal" />
        <Card padding="var(--card-padding)" style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          <ProgressBar value={72} label="36 of 50 books this year" showValue />
          <div style={{ display: 'flex', alignItems: 'center', gap: 10, fontFamily: 'var(--font-body)', fontSize: 13, color: 'var(--on-surface-variant)' }}>
            <Icon name="zap" size={16} color="var(--tertiary)" />7-day streak. 22 pages to beat yesterday.
          </div>
        </Card>
      </div>

      <div>
        <SectionHeader title="Your Genres" />
        <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
          {D.genres.map((g) => <Chip key={g.label} selected>{g.emoji + ' ' + g.label}</Chip>)}
          <Chip icon="plus">Add</Chip>
        </div>
      </div>

      <Card padding="var(--card-padding)" style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
        <Switch checked={pub} onChange={setPub} label="Public reading activity" />
        <Switch checked={notify} onChange={setNotify} label="Squad notifications" />
        <div style={{ display: 'flex', alignItems: 'center', gap: 10, fontFamily: 'var(--font-body)', fontSize: 15, color: 'var(--on-surface-variant)' }}>
          <Icon name="settings" size={18} />Settings and privacy
        </div>
        <Button variant="ghost" fullWidth>Share profile</Button>
      </Card>
    </div>
  );
}

Object.assign(window, { AccountScreen, Stat });
