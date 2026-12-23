import { useId, useState } from "react";

export interface StarRatingProps {
  defaultValue?: number;
  onChange?: (value: number) => void;
}

export function StarRating({ defaultValue = 0, onChange }: StarRatingProps) {
  const [value, setValue] = useState(defaultValue);
  const name = useId();

  return (
    <fieldset>
      <legend>Rating</legend>
      {[1, 2, 3, 4, 5].map((n) => (
        <label key={n}>
          <input
            type="radio"
            name={name}
            checked={value === n}
            onChange={() => {
              setValue(n);
              onChange?.(n);
            }}
          />
          {n} {n === 1 ? "star" : "stars"}
        </label>
      ))}
    </fieldset>
  );
}
