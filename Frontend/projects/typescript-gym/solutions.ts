type Equal<A, B> = (<T>() => T extends A ? 1 : 2) extends (<T>() => T extends B ? 1 : 2) ? true : false;
type Expect<T extends true> = T;

// 1. Discriminated union: make impossible states impossible.
type Remote<T> =
  | { status: "loading" }
  | { status: "error"; error: Error }
  | { status: "ready"; data: T };
// Tests
const r1: Remote<number> = { status: "ready", data: 1 };
// @ts-expect-error ready needs data
const r2: Remote<number> = { status: "ready" };
// @ts-expect-error loading has no error
const r3: Remote<number> = { status: "loading", error: new Error() };

// 2. Narrow the union, and make adding a new status a compile error here.
function label(r: Remote<string>): string {
  switch (r.status) {
    case "loading": return "Loading";
    case "error": return r.error.message;
    case "ready": return r.data.toUpperCase();
    default: {
      const unreachable: never = r;
      return unreachable;
    }
  }
}
// Tests
const l1: string = label({ status: "loading" });

// 3. noUncheckedIndexedAccess: return the first item, or the fallback for an empty list.
function firstOr<T>(items: readonly T[], fallback: T): T {
  const first = items[0];
  return first === undefined ? fallback : first;
}
// Tests
type T3 = Expect<Equal<ReturnType<typeof firstOr<number>>, number>>;

// 4. Type guard: unknown JSON in, User out.
interface User { id: number; name: string }
function isUser(value: unknown): value is User {
  return typeof value === "object" && value !== null
    && "id" in value && typeof value.id === "number"
    && "name" in value && typeof value.name === "string";
}
// Tests
function greet(json: unknown): string {
  return isUser(json) ? json.name : "Guest";
}

// 5. Generic constraint: pluck one property, with the exact property type.
function pluck<T, K extends keyof T>(items: readonly T[], key: K): T[K][] {
  return items.map((item) => item[key]);
}
// Tests
const names = pluck([{ id: 1, name: "Ana" }], "name");
type T5 = Expect<Equal<typeof names, string[]>>;
// @ts-expect-error no such key
pluck([{ id: 1 }], "nope");

// 6. satisfies: check every route is a path, but keep the literal keys and values.
const routes = { home: "/", user: "/users/:id" } as const satisfies Record<string, `/${string}`>;
// Tests
type T6 = Expect<Equal<keyof typeof routes, "home" | "user">>;
type T6b = Expect<Equal<(typeof routes)["home"], "/">>;

// 7. Mapped type: every field becomes a string error message, all optional.
type FormErrors<T> = { [K in keyof T]?: string };
// Tests
type T7 = Expect<Equal<FormErrors<{ age: number; email: string }>, { age?: string; email?: string }>>;

// 8. infer: the resolved return type of an async function (do not use Awaited).
type Resolved<F> = F extends (...args: never[]) => Promise<infer R> ? R : never;
// Tests
type T8 = Expect<Equal<Resolved<(id: number) => Promise<User>>, User>>;
type T8b = Expect<Equal<Resolved<() => number>, never>>;

export {};
