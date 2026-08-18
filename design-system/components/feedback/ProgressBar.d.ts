export interface ProgressBarProps extends React.HTMLAttributes<HTMLDivElement> {
  /** 0-100. */
  value: number;
  label?: string;
  showValue?: boolean;
  /** mint = reading progress (default); gradient = sprint / streak goals. */
  tone?: 'mint' | 'gradient';
}
export function ProgressBar(props: ProgressBarProps): JSX.Element;
