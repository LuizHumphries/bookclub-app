export interface InputProps extends Omit<React.InputHTMLAttributes<HTMLInputElement>, 'onChange' | 'value' | 'style'> {
  label?: string;
  value?: string;
  onChange?: (value: string) => void;
  placeholder?: string;
  /** Lucide icon names inside the field. */
  iconLeft?: string;
  iconRight?: string;
  /** Message text; also turns the border red. */
  error?: string;
  helper?: string;
  disabled?: boolean;
  style?: React.CSSProperties;
}
export function Input(props: InputProps): JSX.Element;
