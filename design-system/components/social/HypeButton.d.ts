/**
 * The signature "Hype" (like) interaction.
 * @startingPoint section="Social" subtitle="Hype, Discuss and Share footer actions" viewport="700x160"
 */
export interface HypeButtonProps extends React.ButtonHTMLAttributes<HTMLButtonElement> {
  /** Shows the count when > 0, otherwise the word "Hype". */
  count?: number;
  hyped?: boolean;
  onToggle?: (next: boolean) => void;
}
export function HypeButton(props: HypeButtonProps): JSX.Element;
