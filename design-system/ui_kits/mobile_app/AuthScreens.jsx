const { Button, Input, Icon, Card } = window.VividSocialLibraryDesignSystem_958712;

function BrandTile() {
  return (
    <div style={{ width: 96, height: 96, borderRadius: 'var(--radius-md)', background: 'var(--surface-container-lowest)', boxShadow: 'var(--elevation-1)', display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center', gap: 4, margin: '0 auto' }}>
      <Icon name="book-heart" size={34} color="var(--primary)" />
      <span style={{ fontFamily: 'var(--font-body)', fontSize: 11, fontWeight: 700, color: 'var(--primary)' }}>Bookclub</span>
    </div>
  );
}

function LoginScreen({ onLogin, onSignup }) {
  return (
    <div style={{ padding: '48px var(--container-margin) var(--stack-md)', display: 'flex', flexDirection: 'column', gap: 'var(--stack-md)' }}>
      <BrandTile />
      <div style={{ textAlign: 'center' }}>
        <h1 style={{ margin: '0 0 6px', fontFamily: 'var(--font-display)', fontWeight: 900, fontSize: 34, letterSpacing: '-0.02em', color: 'var(--on-surface)' }}>Welcome Back</h1>
        <p style={{ margin: 0, fontFamily: 'var(--font-body)', fontSize: 15, color: 'var(--on-surface-variant)' }}>Ready to spill the tea on your latest read?</p>
      </div>
      <Card padding="0" style={{ overflow: 'hidden' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 12, padding: '0 18px', height: 58, borderBottom: '1px solid var(--surface-container-high)' }}>
          <Icon name="mail" size={20} color="var(--on-surface-variant)" />
          <input placeholder="Email Address" style={{ flex: 1, border: 'none', outline: 'none', background: 'transparent', fontFamily: 'var(--font-body)', fontSize: 16, color: 'var(--on-surface)' }} />
        </div>
        <div style={{ display: 'flex', alignItems: 'center', gap: 12, padding: '0 18px', height: 58 }}>
          <Icon name="lock" size={20} color="var(--on-surface-variant)" />
          <input type="password" placeholder="Password" style={{ flex: 1, border: 'none', outline: 'none', background: 'transparent', fontFamily: 'var(--font-body)', fontSize: 16, color: 'var(--on-surface)' }} />
          <Icon name="eye" size={20} color="var(--on-surface-variant)" />
        </div>
      </Card>
      <div style={{ textAlign: 'right', fontFamily: 'var(--font-body)', fontSize: 14, fontWeight: 700, color: 'var(--primary)' }}>Forgot Password?</div>
      <Button variant="primary" size="lg" fullWidth onClick={onLogin}>Login to the Squad</Button>
      <div style={{ textAlign: 'center', fontFamily: 'var(--font-body)', fontSize: 12, fontWeight: 700, letterSpacing: '.1em', color: 'var(--on-surface-variant)' }}>OR CONTINUE WITH</div>
      <div style={{ display: 'flex', gap: 16, justifyContent: 'center' }}>
        {['chrome', 'facebook'].map((i) => (
          <span key={i} style={{ width: 56, height: 56, borderRadius: 'var(--radius-full)', background: 'var(--surface-container-lowest)', boxShadow: 'var(--elevation-1)', display: 'inline-flex', alignItems: 'center', justifyContent: 'center' }}><Icon name={i} size={24} color="var(--on-surface)" /></span>
        ))}
      </div>
      <div style={{ textAlign: 'center', fontFamily: 'var(--font-body)', fontSize: 14, color: 'var(--on-surface-variant)' }}>
        New here? <span onClick={onSignup} style={{ color: 'var(--primary)', fontWeight: 700, cursor: 'pointer' }}>Join the Club</span>
      </div>
    </div>
  );
}

function SignupScreen({ onDone, onLogin }) {
  const rows = [
    { label: 'Full Name', placeholder: 'e.g. Alex Readsalot' },
    { label: 'Email Address', placeholder: 'you@vibes.com' },
    { label: 'Create Secret Cipher', placeholder: '••••••••', eye: true },
  ];
  return (
    <div style={{ padding: '40px var(--container-margin) var(--stack-md)', display: 'flex', flexDirection: 'column', gap: 'var(--stack-md)' }}>
      <div>
        <h1 style={{ margin: '0 0 8px', fontFamily: 'var(--font-display)', fontWeight: 900, fontSize: 38, lineHeight: '42px', letterSpacing: '-0.02em', color: 'var(--on-surface)' }}>Join the Squad 🔥</h1>
        <p style={{ margin: 0, fontFamily: 'var(--font-body)', fontSize: 16, color: 'var(--on-surface-variant)' }}>Start sharing your reading journey with friends.</p>
      </div>
      <Card padding="0" style={{ overflow: 'hidden' }}>
        {rows.map((r, i) => (
          <div key={r.label} style={{ padding: '14px 18px', borderBottom: i < rows.length - 1 ? '1px solid var(--surface-container-high)' : 'none', display: 'flex', flexDirection: 'column', gap: 6 }}>
            <span style={{ fontFamily: 'var(--font-body)', fontSize: 14, fontWeight: 700, color: 'var(--on-surface)' }}>{r.label}</span>
            <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
              <input placeholder={r.placeholder} style={{ flex: 1, border: 'none', outline: 'none', background: 'transparent', fontFamily: 'var(--font-body)', fontSize: 16, color: 'var(--on-surface)' }} />
              {r.eye && <Icon name="eye-off" size={20} color="var(--on-surface-variant)" />}
            </div>
          </div>
        ))}
      </Card>
      <Button variant="primary" size="lg" fullWidth iconRight="rocket" onClick={onDone}>Sign Up &amp; Start Hyping</Button>
      <div style={{ textAlign: 'center', fontFamily: 'var(--font-body)', fontSize: 14, color: 'var(--on-surface-variant)' }}>
        Already a member? <span onClick={onLogin} style={{ color: 'var(--primary)', fontWeight: 700, cursor: 'pointer' }}>Sign in</span>
      </div>
    </div>
  );
}

Object.assign(window, { LoginScreen, SignupScreen, BrandTile });
