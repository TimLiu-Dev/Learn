# ex07: tokens, PKCE and refresh (Lesson 7)

Two files in `ex07/starter/src/main/kotlin/ex07/`. Run the commands in the `practice` folder.

## 1. TokenVerifier.kt

It uses [Nimbus JOSE+JWT](https://connect2id.com/products/nimbus-jose-jwt), a widely used Java library that Spring Security also uses. A good library does not help when it is used like this.

1. Read the file. Find the problem behind the comment "Support every algorithm". A public key is public. What happens when somebody uses it as an HMAC secret?
2. `./gradlew :ex07:starter:test --tests '*TokenJudge*'`
3. Repair it. The library already has everything: look for `DefaultJWTProcessor`, `JWSVerificationKeySelector`, `DefaultJWTClaimsVerifier` and `DefaultJOSEObjectTypeVerifier`. Your code should become shorter.

## 2. LoginServer.kt

1. `./gradlew :ex07:starter:test --tests '*LoginServer*'`
2. Add PKCE (S256), exact redirect addresses, and codes that work once and for at most one minute.
3. Add refresh token rotation. When an old refresh token comes back, the whole family ends.

## 3. Compare and write

Compare with `ex07/solution/`. Then write `findings/ex07.md` with one finding: "API accepts tokens signed with its public key". Include steps, impact, fix, and [ASVS 9.1.2](https://github.com/OWASP/ASVS/blob/v5.0.0/5.0/en/0x18-V9-Self-contained-Tokens.md).

**Think further:** a phone loses its connection right after the server has replaced the refresh token, but before the reply arrives. The app tries again with the old one. What happens to the user? How could you soften this without helping thieves?
