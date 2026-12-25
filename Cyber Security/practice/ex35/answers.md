# Answers for the interviews

Read this only after your own attempt.

## Interview A, part 1: PasswordReset.kt

Worst first:

1. **The link is built from the `Host` header.** An attacker asks for a new password for Ana and sends their own host name. Ana gets a real mail from SplitSafe with a link to the attacker. If she taps it, the attacker has the token. Repair: a fixed address from the configuration.
2. **The token never expires and is not deleted after use.** Whoever finds an old mail can take over the account at any time. Repair: valid for a short time, and once.
3. **The token is stored readable.** A copy of the database is enough to take over every account with an open request. Repair: store only a SHA-256 hash.
4. **Old sessions stay valid** after the change. An attacker who is already inside stays inside. Repair: end all sessions, and inform the user by mail.
5. **`forgot` tells whether an account exists.** Repair: always the same answer, also with the same timing as far as possible.
6. **No limit** for requests: anybody can flood Ana with mails.
7. **Password with four characters.** Repair: a longer minimum, and a check against known leaked passwords.

Good things that you should mention: Argon2, parameters in the SQL, and a random token. In Java, `UUID.randomUUID()` comes from a cryptographically strong generator, with 122 random bits. Whoever calls it "predictable" reports a false alarm.

## Interview A, part 2: ShareActivity.kt

1. **`startsWith` is the wrong check:** `https://splitsafe.example.evil.test/` and `https://splitsafe.example@evil.test/` pass. Any app or web page can start this with a link. The page of the attacker then calls `app.token()`, and has the session. In addition, the token is sent directly in the header. Repair: parse the address, compare scheme and host exactly.
2. **The bridge gives the token to every page** in this WebView, also to later pages and frames. Repair: remove `token()`. The page should have its own session.
3. **Without `autoVerify`**, the link is not a verified App Link, so another app can offer itself for it.
4. Is JavaScript needed? If this is only a help page, switch it off.

## Interview B: scooter rental, a possible top three

1. **Unlocking without paying.** The app says "ride finished", or sends a wrong position. Protection: the server decides with data from the scooter, not from the phone.
2. **Movement profiles.** The rides show where people live, and whom they visit. Protection: short storage, few people with access, each look logged, coarse positions for old rides.
3. **Commands to scooters.** If one key fits all scooters, one opened scooter is enough to stop thousands during the ride. Protection: one key for each device, signed commands, and the scooter itself refuses to stop at full speed.

Others are just as good, if you give a reason. Did you ask what hurts the company most? Did you name something that you leave out?
