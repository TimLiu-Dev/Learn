import { type SubmitEvent, useState } from "react";

export interface Comment {
  id: string;
  text: string;
  replies: Comment[];
}

type OnReply = (parentId: string, text: string) => void;

function addReply(list: Comment[], parentId: string, reply: Comment): Comment[] {
  return list.map((c) =>
    c.id === parentId
      ? { ...c, replies: [...c.replies, reply] }
      : { ...c, replies: addReply(c.replies, parentId, reply) });
}

export function Comments({ initial }: { initial: Comment[] }) {
  const [comments, setComments] = useState(initial);
  const onReply: OnReply = (parentId, text) => {
    const reply = { id: crypto.randomUUID(), text, replies: [] };
    setComments((list) => addReply(list, parentId, reply));
  };
  return <CommentList comments={comments} onReply={onReply} />;
}

function CommentList({ comments, onReply }: { comments: Comment[]; onReply: OnReply }) {
  return (
    <ul>
      {comments.map((c) => <CommentItem key={c.id} comment={c} onReply={onReply} />)}
    </ul>
  );
}

function CommentItem({ comment, onReply }: { comment: Comment; onReply: OnReply }) {
  const [replying, setReplying] = useState(false);

  function onSubmit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault();
    const text = String(new FormData(event.currentTarget).get("text")).trim();
    if (!text) return;
    onReply(comment.id, text);
    setReplying(false);
  }

  return (
    <li>
      <p>{comment.text}</p>
      <button type="button" onClick={() => setReplying(true)}>Reply</button>
      {replying && (
        <form onSubmit={onSubmit}>
          <label>Your reply <textarea name="text" /></label>
          <button type="submit">Send</button>
        </form>
      )}
      {comment.replies.length > 0 && <CommentList comments={comment.replies} onReply={onReply} />}
    </li>
  );
}
