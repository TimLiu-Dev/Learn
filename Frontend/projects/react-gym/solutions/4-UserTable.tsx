import { useState } from "react";

export interface User {
  id: number;
  name: string;
  age: number;
}

type SortKey = "name" | "age";
type Sort = { key: SortKey; dir: "ascending" | "descending" };

const COLUMNS: { key: SortKey; title: string }[] = [
  { key: "name", title: "Name" },
  { key: "age", title: "Age" },
];

export function UserTable({ users }: { users: User[] }) {
  const [query, setQuery] = useState("");
  const [sort, setSort] = useState<Sort | null>(null);

  const q = query.trim().toLowerCase();
  let rows = users.filter((u) => u.name.toLowerCase().includes(q));
  if (sort) {
    const sign = sort.dir === "ascending" ? 1 : -1;
    rows = rows.toSorted((a, b) =>
      sign * (sort.key === "age" ? a.age - b.age : a.name.localeCompare(b.name)));
  }

  function toggle(key: SortKey) {
    setSort((s) => ({ key, dir: s?.key === key && s.dir === "ascending" ? "descending" : "ascending" }));
  }

  return (
    <div>
      <label>
        Filter by name <input type="search" value={query} onChange={(e) => setQuery(e.target.value)} />
      </label>
      <table>
        <thead>
          <tr>
            {COLUMNS.map(({ key, title }) => (
              <th key={key} scope="col" aria-sort={sort?.key === key ? sort.dir : undefined}>
                <button type="button" onClick={() => toggle(key)}>{title}</button>
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {rows.map((u) => (
            <tr key={u.id}><td>{u.name}</td><td>{u.age}</td></tr>
          ))}
        </tbody>
      </table>
      {rows.length === 0 && <p>No users found</p>}
    </div>
  );
}
