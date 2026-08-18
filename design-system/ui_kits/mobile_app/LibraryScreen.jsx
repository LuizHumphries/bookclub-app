const { Card, BookCover, Tabs, Button, Icon, ProgressBar } = window.VividSocialLibraryDesignSystem_958712;

function LibraryScreen({ onOpenBook }) {
  const D = window.VSL_DATA;
  const [shelf, setShelf] = React.useState('Read');
  const books = D.shelf[shelf] || [];
  const b = D.currentRead;
  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 'var(--stack-md)', padding: 'var(--stack-md) var(--container-margin) var(--stack-md)' }}>
      <h1 style={{ margin: 0, fontFamily: 'var(--font-display)', fontWeight: 900, fontSize: 32, letterSpacing: '-0.02em', color: 'var(--on-surface)' }}>My Shelf</h1>

      <Card padding="var(--card-padding)" style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
        <div style={{ display: 'flex', gap: 14 }}>
          <BookCover title={b.title} width={70} />
          <div style={{ flex: 1, minWidth: 0 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start' }}>
              <div style={{ fontFamily: 'var(--font-display)', fontSize: 17, fontWeight: 800, color: 'var(--on-surface)' }}>{b.title}</div>
              <Icon name="more-horizontal" size={20} color="var(--on-surface-variant)" />
            </div>
            <div style={{ fontFamily: 'var(--font-body)', fontSize: 14, color: 'var(--on-surface-variant)', marginBottom: 12 }}>{b.author}</div>
            <div style={{ fontFamily: 'var(--font-body)', fontSize: 12, fontWeight: 700, letterSpacing: '.06em', color: 'var(--on-surface-variant)', marginBottom: 6 }}>{b.pct}% COMPLETED</div>
            <ProgressBar value={b.pct} tone="gradient" />
          </div>
        </div>
        <Button variant="tonal" size="md" fullWidth onClick={onOpenBook}>Continue Reading</Button>
      </Card>

      <Tabs fullWidth items={[{ id: 'Read', label: 'Read' }, { id: 'Want to Read', label: 'Want to Read' }, { id: 'DNF', label: 'DNF' }]} value={shelf} onChange={setShelf} />

      <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 'var(--gutter)' }}>
        {books.map((bk) => (
          <div key={bk.title} onClick={onOpenBook} style={{ cursor: 'pointer' }}>
            <BookCover title={bk.title} width={163} ratio={1.5} />
            <div style={{ marginTop: 8, fontFamily: 'var(--font-body)', fontSize: 15, fontWeight: 700, color: 'var(--on-surface)' }}>{bk.title}</div>
            <div style={{ fontFamily: 'var(--font-body)', fontSize: 13, color: 'var(--on-surface-variant)' }}>{bk.author}</div>
          </div>
        ))}
        <div style={{ display: 'flex', flexDirection: 'column', gap: 10, alignItems: 'center' }}>
          <div style={{ width: 163, height: 245, borderRadius: 'var(--radius-md)', border: '2px dashed var(--outline-variant)', background: 'var(--surface-container-lowest)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
            <Icon name="plus" size={28} color="var(--outline)" />
          </div>
          <span style={{ fontFamily: 'var(--font-body)', fontSize: 15, fontWeight: 700, color: 'var(--primary)' }}>Add Book</span>
        </div>
      </div>
    </div>
  );
}

Object.assign(window, { LibraryScreen });
