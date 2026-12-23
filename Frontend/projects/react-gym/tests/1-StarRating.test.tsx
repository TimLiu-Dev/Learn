import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { StarRating } from "#gym/1-StarRating";

test("renders five labelled radios in a Rating group", () => {
  render(<StarRating />);
  const group = screen.getByRole("group", { name: "Rating" });
  expect(within(group).getAllByRole("radio")).toHaveLength(5);
  expect(screen.getByRole("radio", { name: "1 star" })).not.toBeChecked();
});

test("honours defaultValue", () => {
  render(<StarRating defaultValue={3} />);
  expect(screen.getByRole("radio", { name: "3 stars" })).toBeChecked();
});

test("selects a star and reports it", async () => {
  const onChange = vi.fn();
  render(<StarRating onChange={onChange} />);
  await userEvent.click(screen.getByRole("radio", { name: "4 stars" }));
  expect(screen.getByRole("radio", { name: "4 stars" })).toBeChecked();
  expect(onChange).toHaveBeenCalledExactlyOnceWith(4);
});

test("two instances are independent", async () => {
  render(<><StarRating defaultValue={2} /><StarRating /></>);
  const [first, second] = screen.getAllByRole("group");
  await userEvent.click(within(second!).getByRole("radio", { name: "5 stars" }));
  expect(within(first!).getByRole("radio", { name: "2 stars" })).toBeChecked();
});
