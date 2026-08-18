export interface IconButtonProps extends React.ButtonHTMLAttributes<HTMLButtonElement> {
  /** Lucide icon name. */
  icon: string;
  variant?: 'tonal' | 'primary' | 'ghost' | 'plain';
  /** Diameter in px; never below 44 for touch surfaces. Default 44. */
  size?: number;
  /** Accessible label — required, the button has no text. */
  label: string;
  disabled?: boolean;
}
export function IconButton(props: IconButtonProps): JSX.Element;
