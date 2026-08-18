export interface ToastProps extends React.HTMLAttributes<HTMLDivElement> {
  message: React.ReactNode;
  /** Lucide icon name; pass null to omit. */
  icon?: string | null;
  /** Trailing text action label. */
  action?: string;
  onAction?: () => void;
  tone?: 'inverse' | 'success' | 'error';
}
export function Toast(props: ToastProps): JSX.Element;
