export interface CardProps extends React.HTMLAttributes<HTMLDivElement> {
  /** Ambient shadow step, 0-3. Default 1. */
  level?: 0 | 1 | 2 | 3;
  /** CSS padding, default var(--card-padding-lg) = 24px. Minimum 16px. */
  padding?: string;
  /** Adds the tactile 98% press effect. */
  interactive?: boolean;
  /** Override radius (book-cover tiles use var(--radius-cover)). */
  radius?: string;
  children?: React.ReactNode;
}
export function Card(props: CardProps): JSX.Element;
