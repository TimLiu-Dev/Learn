/**
 * Five native radio inputs inside a <fieldset> whose <legend> is "Rating".
 * - Labels: "1 star", "2 stars" ... "5 stars".
 * - `defaultValue` preselects a rating (0 = none).
 * - Choosing a star selects it and calls onChange with the number.
 * - Two StarRatings on one page must not affect each other (radio `name`: see useId).
 */
export interface StarRatingProps {
  defaultValue?: number;
  onChange?: (value: number) => void;
}

export function StarRating(props: StarRatingProps) {
  return null;
}
