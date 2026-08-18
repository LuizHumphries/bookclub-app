const { SearchField, Chip, BookCover, Card, Icon, Button } = window.VividSocialLibraryDesignSystem_958712;

function RatingPill({ value }) {
  return (
    <span style={{ position: 'absolute', top: 8, right: 8, display: 'inline-flex', alignItems: 'center', gap: 4, height: 26, padding: '0 10px', borderRadius: 'var(--radius-pill)', background: 'rgba(25,28,29,.55)', backdropFilter: 'blur(6px)', color: '#fff', fontFamily: 'var(--font-body)', fontSize: 12, fontWeight: 700 }}>
      <Icon name="star" size={12} color="var(--secondary-container)" />{value}
    </span>
  );
}

function DiscoverScreen({ onOpenBook }) {
  const D = window.VSL_DATA;
  const [q, setQ] = React.useState('');
  const [genre, setGenre] = React.useState('All Time Hype');
  const [hyped, setHyped] = React.useState({});
  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 'var(--stack-lg)', padding: 'var(--stack-md) var(--container-margin) var(--stack-md)' }}>
      <div style={{ display: 'flex', flexDirection: 'column', gap: 'var(--stack-sm)' }}>
        <SearchField value={q} onChange={setQ} placeholder="Search books, genres…" />
        <div style={{ display: 'flex', gap: 8, overflowX: 'auto', paddingBottom: 4 }}>
          {D.genres.map((g) => (
            <Chip key={g.label} selected={g.label === genre} onClick={() => setGenre(g.label)} style={{ flex: '0 0 auto' }}>{g.emoji + ' ' + g.label}</Chip>
          ))}
        </div>
      </div>

      <div>
        <SectionHeader title="New & Noteworthy" action="See All" />
        <div style={{ display: 'flex', gap: 'var(--gutter)', overflowX: 'auto', paddingBottom: 4 }}>
          {D.noteworthy.map((b) => (
            <div key={b.title} onClick={onOpenBook} style={{ width: 148, flex: '0 0 auto', cursor: 'pointer' }}>
              <div style={{ position: 'relative' }}>
                <BookCover title={b.title} width={148} ratio={1.42} />
                <RatingPill value={b.rating} />
              </div>
              <div style={{ marginTop: 8, fontFamily: 'var(--font-body)', fontSize: 15, fontWeight: 700, color: 'var(--on-surface)', whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>{b.title}</div>
              <div style={{ fontFamily: 'var(--font-body)', fontSize: 13, color: 'var(--on-surface-variant)' }}>{b.author}</div>
            </div>
          ))}
        </div>
      </div>

      <div>
        <SectionHeader title="The Hype List" />
        <Card padding="0" style={{ overflow: 'hidden' }}>
          {D.hypeList.map((b, i) => (
            <div key={b.title} style={{ display: 'flex', alignItems: 'center', gap: 14, padding: '12px 14px', borderBottom: i < 2 ? '1px solid var(--surface-container-high)' : 'none' }}>
              <span style={{ fontFamily: 'var(--font-display)', fontSize: 20, fontWeight: 800, color: 'var(--outline)', width: 18 }}>{i + 1}</span>
              <BookCover title={b.title} width={44} />
              <div style={{ flex: 1, minWidth: 0 }}>
                <div style={{ fontFamily: 'var(--font-body)', fontSize: 15, fontWeight: 500, color: 'var(--on-surface)', whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>{b.title}</div>
                <div style={{ fontFamily: 'var(--font-body)', fontSize: 13, color: 'var(--on-surface-variant)' }}>{b.author}</div>
              </div>
              <button onClick={() => setHyped((h) => ({ ...h, [b.title]: !h[b.title] }))}
                style={{ display: 'inline-flex', alignItems: 'center', gap: 6, height: 36, padding: '0 14px', border: 'none', borderRadius: 'var(--radius-pill)', cursor: 'pointer', fontFamily: 'var(--font-body)', fontSize: 14, fontWeight: 700, background: hyped[b.title] ? 'var(--secondary-fixed)' : 'var(--surface-container)', color: hyped[b.title] ? 'var(--on-secondary-fixed-variant)' : 'var(--primary)' }}>
                <Icon name="flame" size={14} />Hype
              </button>
            </div>
          ))}
        </Card>
      </div>
    </div>
  );
}

Object.assign(window, { DiscoverScreen, RatingPill });
