// A place to try your code with curl or a browser: `npm run dev`, then `curl -i localhost:3000/notes`.
import { createNotesServer } from "./exercises/1-http-api.ts";

createNotesServer().listen(3000, () => console.log("http://localhost:3000"));
