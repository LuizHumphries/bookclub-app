/**
 * The artwork mirrors `design-system/design-tokens.json`. These are the only literal colors in
 * the composition: everything drawn inside a device screen is a stylized product surface, never a
 * screenshot, so the page art stays legible when it is scaled down into the native modal.
 */
export const artColors = {
  ink: '#191c1d',
  muted: '#414755',
  card: '#ffffff',
  surface: '#f8f9fa',
  low: '#f3f4f5',
  container: '#edeeef',
  high: '#e1e3e4',
  cobalt: '#2447e0',
  cobaltFixed: '#dde1ff',
  onCobaltFixedVariant: '#0a2bb3',
  mint: '#00685c',
  mintContainer: '#008375',
  outline: '#757a8a',
  outlineVariant: '#c6cad8',
  deviceBody: '#0f1114',
  deviceEdge: '#31353b',
  star: '#c98f00',
} as const;

export const serif = 'Fraunces';
export const sans = 'Plus Jakarta Sans';
