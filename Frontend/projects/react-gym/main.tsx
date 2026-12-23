// Playground: `npm run dev`, then render whichever exercise you are working on.
import { createRoot } from "react-dom/client";
import { StarRating } from "#gym/1-StarRating";

createRoot(document.getElementById("root")!).render(<StarRating onChange={console.log} />);
