Write a file slug.py with a function slug(title, limit=40). It makes the last part of a web address from a title:
- small letters a to z, digits and single hyphens only; every other character separates words
- letters with accents become plain letters, for example é becomes e, and ß becomes ss
- no hyphen at the start or at the end
- at most `limit` characters, and never cut inside a word, except when the first word alone is longer than the limit
- if nothing is left, return "untitled"
Use only the Python standard library.
