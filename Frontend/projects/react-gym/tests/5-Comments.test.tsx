import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { type Comment, Comments } from "#gym/5-Comments";

const make = (): Comment[] => [
  { id: "1", text: "Root", replies: [{ id: "2", text: "Child", replies: [{ id: "3", text: "Grandchild", replies: [] }] }] },
  { id: "4", text: "Other", replies: [] },
];
const item = (text: string) => screen.getByText(text).closest("li")!;

test("renders every depth, nested", () => {
  render(<Comments initial={make()} />);
  expect(item("Root")).toContainElement(item("Grandchild"));
  expect(item("Root")).not.toContainElement(item("Other"));
});

test("replies to a deep comment without mutating the prop", async () => {
  const initial = make();
  render(<Comments initial={initial} />);
  await userEvent.click(within(item("Grandchild")).getByRole("button", { name: "Reply" }));
  expect(screen.getAllByRole("textbox")).toHaveLength(1);
  await userEvent.type(screen.getByRole("textbox", { name: "Your reply" }), "Deep reply");
  await userEvent.click(screen.getByRole("button", { name: "Send" }));
  expect(item("Grandchild")).toContainElement(item("Deep reply"));
  expect(screen.queryByRole("textbox")).not.toBeInTheDocument();
  expect(initial).toEqual(make());
});

test("ignores a blank reply", async () => {
  render(<Comments initial={make()} />);
  await userEvent.click(within(item("Other")).getByRole("button", { name: "Reply" }));
  await userEvent.type(screen.getByRole("textbox"), "   ");
  await userEvent.click(screen.getByRole("button", { name: "Send" }));
  expect(screen.getAllByRole("listitem")).toHaveLength(4);
});
