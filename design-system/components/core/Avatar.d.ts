export interface AvatarProps extends React.HTMLAttributes<HTMLDivElement> {
  src?: string;
  /** Falls back to initials when src is absent. */
  name?: string;
  /** Diameter, default 44. */
  size?: number;
  /** Gradient "active story / live reading" ring. */
  live?: boolean;
}
export function Avatar(props: AvatarProps): JSX.Element;
