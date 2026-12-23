/**
 * Accessible tabs (https://www.w3.org/WAI/ARIA/apg/patterns/tabs/), automatic activation.
 * - Container role="tablist" named by `label`; buttons role="tab"; one visible role="tabpanel" named by its tab.
 * - First tab selected at start; aria-selected is true on the selected tab and false on the others.
 * - ArrowRight/ArrowLeft move focus AND selection, wrapping at the ends. Home/End go to first/last.
 * - Only the selected tab is in the Tab order (others tabIndex -1).
 */
import type { ReactNode } from "react";

export interface TabItem {
  id: string;
  title: string;
  content: ReactNode;
}

export function Tabs(props: { label: string; items: TabItem[] }) {
  return null;
}
