import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { Tabs } from "#gym/3-Tabs";

const items = [
  { id: "a", title: "Overview", content: "First panel" },
  { id: "b", title: "Specs", content: "Second panel" },
  { id: "c", title: "Reviews", content: "Third panel" },
];
const tab = (name: string) => screen.getByRole("tab", { name });

test("starts on the first tab with correct roles", () => {
  render(<Tabs label="Product" items={items} />);
  expect(screen.getByRole("tablist", { name: "Product" })).toBeInTheDocument();
  expect(tab("Overview")).toHaveAttribute("aria-selected", "true");
  expect(tab("Specs")).toHaveAttribute("aria-selected", "false");
  expect(screen.getByRole("tabpanel", { name: "Overview" })).toHaveTextContent("First panel");
});

test("click switches the panel", async () => {
  render(<Tabs label="Product" items={items} />);
  await userEvent.click(tab("Reviews"));
  expect(screen.getByRole("tabpanel", { name: "Reviews" })).toHaveTextContent("Third panel");
  expect(screen.getAllByRole("tabpanel")).toHaveLength(1);
});

test("arrow keys, Home and End move focus and selection", async () => {
  const user = userEvent.setup();
  render(<Tabs label="Product" items={items} />);
  await user.click(tab("Overview"));
  await user.keyboard("{ArrowLeft}");
  expect(tab("Reviews")).toHaveFocus();
  expect(tab("Reviews")).toHaveAttribute("aria-selected", "true");
  await user.keyboard("{ArrowRight}");
  expect(tab("Overview")).toHaveFocus();
  await user.keyboard("{End}");
  expect(tab("Reviews")).toHaveFocus();
  await user.keyboard("{Home}");
  expect(tab("Overview")).toHaveFocus();
});

test("only the selected tab is in the Tab order", () => {
  render(<Tabs label="Product" items={items} />);
  expect(screen.getAllByRole("tab").map((t) => t.tabIndex)).toEqual([0, -1, -1]);
});
