/**
 * Nested comments, any depth, rendered as nested <ul>/<li>.
 * - Each comment shows its text and a "Reply" button.
 * - "Reply" opens a form (textbox labelled "Your reply", submit button "Send") under that comment only.
 * - Send appends the reply as the last child, closes the form; blank text is ignored.
 * - The `initial` prop must not be mutated.
 */
export interface Comment {
  id: string;
  text: string;
  replies: Comment[];
}

export function Comments(props: { initial: Comment[] }) {
  return null;
}
