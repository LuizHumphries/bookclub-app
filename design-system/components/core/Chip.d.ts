export interface ChipProps extends React.HTMLAttributes<HTMLSpanElement> {
  /** Selected chips fill Electric Cobalt with white text. */
  selected?: boolean;
  icon?: string;
  size?: 'md' | 'sm';
  /** Renders a trailing x. */
  onDismiss?: () => void;
  children?: React.ReactNode;
}
export function Chip(props: ChipProps): JSX.Element;
