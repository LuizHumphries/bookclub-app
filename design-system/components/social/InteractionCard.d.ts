export interface InteractionCardUser { name?: string; handle?: string; avatar?: string; live?: boolean }
export interface InteractionCardBook { title?: string; author?: string; cover?: string; rating?: number }
/**
 * Social feed post.
 * @startingPoint section="Social" subtitle="Feed post with book, tags and Hype footer" viewport="700x420"
 */
export interface InteractionCardProps extends React.HTMLAttributes<HTMLDivElement> {
  user?: InteractionCardUser;
  /** Relative time string, e.g. "2h". */
  timestamp?: string;
  /** Review or status text. */
  body?: React.ReactNode;
  /** Attached book; renders an inline tonal book row with optional 0-5 rating. */
  book?: InteractionCardBook;
  /** Genre tags, written with a leading #. */
  tags?: string[];
  hypeCount?: number;
  hyped?: boolean;
  onToggleHype?: (next: boolean) => void;
  commentCount?: number;
  onDiscuss?: () => void;
  onShare?: () => void;
}
export function InteractionCard(props: InteractionCardProps): JSX.Element;
