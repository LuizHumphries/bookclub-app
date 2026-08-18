export interface IconProps {
  /** Lucide icon name, kebab-case (e.g. "flame", "message-circle"). */
  name: string;
  /** Pixel box, default 20. */
  size?: number;
  /** Defaults to currentColor. */
  color?: string;
  /** Lucide stroke width, default 2 (brand default). */
  strokeWidth?: number;
  style?: React.CSSProperties;
}
export function Icon(props: IconProps): JSX.Element;
