/**
 * Pill-shaped action button.
 * @startingPoint section="Core" subtitle="Gradient, solid, ghost, tonal and text buttons" viewport="700x220"
 */
export interface ButtonProps extends React.ButtonHTMLAttributes<HTMLButtonElement> {
  /** primary = brand gradient + heavy shadow (one per view); ghost = 2px cobalt outline. */
  variant?: 'primary' | 'solid' | 'ghost' | 'tonal' | 'text';
  size?: 'lg' | 'md' | 'sm';
  /** Lucide icon name rendered before the label. */
  iconLeft?: string;
  /** Lucide icon name rendered after the label. */
  iconRight?: string;
  fullWidth?: boolean;
  disabled?: boolean;
  children?: React.ReactNode;
}
export function Button(props: ButtonProps): JSX.Element;
