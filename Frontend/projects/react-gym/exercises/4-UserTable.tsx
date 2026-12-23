/**
 * - A search input labelled "Filter by name" (case-insensitive, ignores surrounding spaces).
 * - A table with columns Name and Age; each header contains a button with that text.
 * - Clicking a header sorts ascending; clicking the same one again sorts descending.
 * - The sorted <th> has aria-sort "ascending" or "descending"; the other has no aria-sort.
 * - No match: show "No users found" instead of rows.
 * - Never mutate `users`. Do not keep the filtered list in state or an effect: derive it while rendering.
 */
export interface User {
  id: number;
  name: string;
  age: number;
}

export function UserTable(props: { users: User[] }) {
  return null;
}
