export interface TabItem { id: string; label: string }
export interface TabsProps extends React.HTMLAttributes<HTMLDivElement> {
  items: TabItem[];
  /** Controlled active id; defaults to the first item. */
  value?: string;
  onChange?: (id: string) => void;
  fullWidth?: boolean;
}
export function Tabs(props: TabsProps): JSX.Element;
