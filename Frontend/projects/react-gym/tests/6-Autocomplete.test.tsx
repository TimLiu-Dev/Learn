import { act, fireEvent, render, screen } from "@testing-library/react";
import { Autocomplete } from "#gym/6-Autocomplete";

interface Call { query: string; signal: AbortSignal; resolve: (items: string[]) => void; reject: (e: Error) => void }

function setup() {
  const calls: Call[] = [];
  const search = (query: string, signal: AbortSignal) =>
    new Promise<string[]>((resolve, reject) => void calls.push({ query, signal, resolve, reject }));
  render(<Autocomplete search={search} />);
  return calls;
}
const type = (value: string) => fireEvent.change(screen.getByLabelText("Search"), { target: { value } });
const wait = (ms: number) => act(() => vi.advanceTimersByTimeAsync(ms));

beforeEach(() => void vi.useFakeTimers());
afterEach(() => void vi.useRealTimers());

test("debounces, trims, and shows loading then results", async () => {
  const calls = setup();
  type("r"); await wait(200);
  type("re"); await wait(299);
  expect(calls).toHaveLength(0);
  type(" react "); await wait(300);
  expect(calls.map((c) => c.query)).toEqual(["react"]);
  expect(screen.getByRole("status")).toHaveTextContent("Loading");
  await act(async () => calls[0]!.resolve(["react", "react-dom"]));
  expect(screen.getAllByRole("listitem")).toHaveLength(2);
  expect(screen.queryByRole("status")).not.toBeInTheDocument();
});

test("aborts the old request and ignores its late response", async () => {
  const calls = setup();
  type("a"); await wait(300);
  type("ab"); await wait(300);
  expect(calls[0]!.signal.aborted).toBe(true);
  await act(async () => calls[1]!.resolve(["new"]));
  await act(async () => calls[0]!.resolve(["old"]));
  expect(screen.getByRole("listitem")).toHaveTextContent("new");
});

test("empty and error states", async () => {
  const calls = setup();
  type("zzz"); await wait(300);
  await act(async () => calls[0]!.resolve([]));
  expect(screen.getByText("No matches")).toBeInTheDocument();
  type("boom"); await wait(300);
  await act(async () => calls[1]!.reject(new Error("500")));
  expect(screen.getByRole("alert")).toHaveTextContent("Something went wrong");
  expect(screen.queryByText("No matches")).not.toBeInTheDocument();
});

test("clearing the input clears results and sends nothing", async () => {
  const calls = setup();
  type("a"); await wait(300);
  await act(async () => calls[0]!.resolve(["apple"]));
  type("  "); await wait(1000);
  expect(screen.queryByRole("listitem")).not.toBeInTheDocument();
  expect(calls).toHaveLength(1);
});
