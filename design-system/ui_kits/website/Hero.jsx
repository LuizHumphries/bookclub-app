const { Button, Badge, Avatar, InteractionCard, Chip } = window.VividSocialLibraryDesignSystem_958712;

function Hero({ onSignup }) {
  const [hyped, setHyped] = React.useState(true);
  return (
    <section style={{ maxWidth: 'var(--max-width-desktop)', margin: '0 auto', padding: '72px 32px 40px', display: 'grid', gridTemplateColumns: '1.05fr .95fr', gap: 56, alignItems: 'center' }}>
      <div style={{ display: 'flex', flexDirection: 'column', gap: 'var(--stack-md)' }}>
        <div style={{ display: 'flex', gap: 8 }}><Badge tone="secondary" icon="flame">2.1M readers hyping</Badge></div>
        <h1 style={{ margin: 0, fontFamily: 'var(--font-display)', fontWeight: 900, fontSize: 64, lineHeight: '66px', letterSpacing: '-0.02em', color: 'var(--on-surface)', textWrap: 'balance' }}>
          Reading, but at <span style={{ backgroundImage: 'var(--gradient-hype)', WebkitBackgroundClip: 'text', backgroundClip: 'text', color: 'transparent' }}>feed speed</span>.
        </h1>
        <p style={{ margin: 0, maxWidth: 460, fontFamily: 'var(--font-body)', fontSize: 'var(--body-lg-size)', lineHeight: 'var(--body-lg-lh)', color: 'var(--on-surface-variant)', textWrap: 'pretty' }}>
          Hype what you love, sprint with your friends, and turn every finished chapter into something worth sharing.
        </p>
        <div style={{ display: 'flex', gap: 12, alignItems: 'center' }}>
          <Button variant="primary" size="lg" iconLeft="sparkles" onClick={onSignup}>Start your shelf</Button>
          <Button variant="ghost" size="lg" iconLeft="play">See a sprint</Button>
        </div>
        <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
          <span style={{ display: 'flex' }}>{['Mira Okafor', 'Jae Lin', 'Priya Shah', 'Ava Reyes'].map((n, i) => <span key={n} style={{ marginLeft: i ? -12 : 0 }}><Avatar name={n} size={36} live={i < 2} /></span>)}</span>
          <span style={{ fontFamily: 'var(--font-body)', fontSize: 13, fontWeight: 500, color: 'var(--on-surface-variant)' }}>412 readers are in a sprint right now</span>
        </div>
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
          {['Romantasy', 'YALit', 'Horror', 'SciFi'].map((g) => <Chip key={g} size="sm" icon="hash">{g}</Chip>)}
        </div>
      </div>
      <div style={{ position: 'relative' }}>
        <div style={{ position: 'absolute', inset: '-8% -6% 12% 8%', background: 'var(--gradient-hype)', filter: 'blur(60px)', opacity: .22, borderRadius: 'var(--radius-xl)' }} />
        <div style={{ position: 'relative', display: 'flex', flexDirection: 'column', gap: 16 }}>
          <InteractionCard user={{ name: 'Mira Okafor', handle: '@mirareads', live: true }} timestamp="2h" body="Finished at 3am. No regrets." book={{ title: 'The Ash Alphabet', author: 'R. Vance', rating: 5 }} tags={['#Romantasy']} hypeCount={1284} commentCount={92} hyped={hyped} onToggleHype={setHyped} />
        </div>
      </div>
    </section>
  );
}

Object.assign(window, { Hero });
