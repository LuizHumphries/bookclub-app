export interface BadgeProps extends React.HTMLAttributes<HTMLSpanElement> {
  tone?: 'primary' | 'secondary' | 'tertiary' | 'error' | 'neutral' | 'gradient';
  /** Lucide icon name shown at 12px before the label. */
  icon?: string;
  children?: React.ReactNode;
}
export function Badge(props: BadgeProps): JSX.Element;
