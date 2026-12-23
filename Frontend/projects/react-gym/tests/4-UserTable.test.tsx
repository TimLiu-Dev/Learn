import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { UserTable } from "#gym/4-UserTable";

const users = [
  { id: 1, name: "Mia", age: 9 },
  { id: 2, name: "Ana", age: 100 },
  { id: 3, name: "Liam", age: 25 },
];
const names = () => screen.queryAllByRole("cell").filter((_, i) => i % 2 === 0).map((c) => c.textContent);

test("filters by name", async () => {
  render(<UserTable users={users} />);
  await userEvent.type(screen.getByLabelText("Filter by name"), " IA ");
  expect(names()).toEqual(["Mia", "Liam"]);
});

test("sorts numbers as numbers, then reverses", async () => {
  render(<UserTable users={users} />);
  const age = screen.getByRole("button", { name: "Age" });
  await userEvent.click(age);
  expect(names()).toEqual(["Mia", "Liam", "Ana"]);
  expect(screen.getByRole("columnheader", { name: "Age" })).toHaveAttribute("aria-sort", "ascending");
  await userEvent.click(age);
  expect(names()).toEqual(["Ana", "Liam", "Mia"]);
  expect(screen.getByRole("columnheader", { name: "Age" })).toHaveAttribute("aria-sort", "descending");
  expect(screen.getByRole("columnheader", { name: "Name" })).not.toHaveAttribute("aria-sort");
});

test("does not mutate the prop and follows new props", async () => {
  const input = [...users];
  const { rerender } = render(<UserTable users={input} />);
  await userEvent.click(screen.getByRole("button", { name: "Name" }));
  expect(names()).toEqual(["Ana", "Liam", "Mia"]);
  expect(input).toEqual(users);
  rerender(<UserTable users={[...users, { id: 4, name: "Bo", age: 1 }]} />);
  expect(names()).toEqual(["Ana", "Bo", "Liam", "Mia"]);
});

test("shows an empty state", async () => {
  render(<UserTable users={users} />);
  await userEvent.type(screen.getByLabelText("Filter by name"), "zzz");
  expect(screen.getByText("No users found")).toBeInTheDocument();
  expect(names()).toEqual([]);
});
