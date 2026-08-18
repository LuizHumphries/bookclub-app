The system's action button — always a full pill; use `primary` (gradient) for the single most important action on a screen.

```jsx
<Button variant="primary" size="lg" iconLeft="sparkles">Start a sprint</Button>
<Button variant="ghost">Maybe later</Button>
```

Variants: primary (gradient + `--elevation-cta`), solid (flat cobalt), ghost (2px cobalt border), tonal (`--primary-fixed`), text. Sizes lg/md/sm = 56/48/40px. Presses scale to 98% and drop shadow blur.
