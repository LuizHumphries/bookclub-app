export interface BookCoverProps extends React.HTMLAttributes<HTMLDivElement> {
  /** Cover art URL. Without it the tile falls back to a gradient type-set placeholder. */
  src?: string;
  title?: string;
  /** Rendered as a caption under the cover. */
  author?: string;
  /** Cover width in px; height derives from ratio. Default 104. */
  width?: number;
  /** height / width, default 1.5. */
  ratio?: number;
  /** Corner badge label, e.g. "TRENDING". */
  badge?: string;
}
export function BookCover(props: BookCoverProps): JSX.Element;
