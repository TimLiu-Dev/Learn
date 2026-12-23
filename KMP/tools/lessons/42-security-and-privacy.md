title: Security and privacy in review
win: review a mobile change for the mistakes that end up in the news.
minutes: 35
read: OWASP MASVS, the mobile security standard | https://mas.owasp.org/MASVS/
also: [Android security checklist](https://developer.android.com/privacy-and-security/security-tips)
also: [App security](../../IOS/lessons/0042-app-security-and-cryptokit.html) in your iOS course
---
You do not need to be a security specialist. You need to know the ten questions that prevent most incidents, and to ask them in every review.

## Start from one fact

**The app runs on a phone that you do not control.** Its owner can read the app, change it, and see its traffic. It follows that:

- An API key in the app is public. R8 does not hide it, and neither does Kotlin/Native. Keep secrets on the server.
- A check in the app is a convenience for honest users. Prices, permissions and limits must be checked on the server **as well**.
- Input from links, notifications, files and other apps may be hostile.

## Questions for a review

1. Does a log line contain a token, an email or a message text?
2. Is anything sensitive stored outside Keystore or Keychain?
3. Can a deep link trigger an action without a confirmation?
4. Is all traffic HTTPS, with no exception left over from debugging?
5. Does a web view load an address from outside, with JavaScript turned on?
6. Are backups and screenshots a problem on this screen?
7. Do we ask for a permission we could do without?
8. Is SQL built by joining strings?
9. Who maintains the new library, and what does it collect?
10. Can the user delete this data, everywhere?

## Certificate pinning: think twice

Pinning means that the app accepts only certificates you know. It protects against a false certificate that the phone would otherwise trust, for example one issued by a hacked authority. It does not help if your own key is stolen. It also breaks **every installed app** when the certificate changes and the pin does not. Google does not recommend it for Android apps. If you must do it, pin a backup key too and have a way to turn it off.

## Data you do not have cannot leak

For each field ask: do we need it, for how long, and who can see it? The best fix for a leaked analytics field is never to have collected it. PulseSync's migration reports contain ids and never content, for this reason.

:::drill Clean log lines before they leave the phone. Remove the secrets, and leave the rest useful.
hint: One regular expression per rule is easier to read than a single large one.
hint: For `Bearer`, match everything up to the next whitespace with `\S+`, and ignore case.
hint: For JSON and query values, capture the name and the separator in groups, and put them back with `$1`.
why: Redacting is the second line of defence. The first is not logging it. A list of field names always misses the next new field, so log ids and event names, not whole requests.
:::

:::quiz A map service needs an API key in the app. How do you protect it?
- Hide it in Kotlin/Native code, where it is safe | A string in a binary takes minutes to find.
* Limit it to your app and to one use, at the vendor | Right. It will be seen, so make it worthless elsewhere. Set a spending limit too.
- Encrypt it, and keep the password in the source | Then the password is the secret, and it is in the app.
:::

:::quiz The app hides the "Delete team" button from normal members. Is that enough?
- Yes, because users cannot tap what is not there | They can send the request without your app.
- Yes, if the check is in shared code on both phones | It is still running on a phone you do not control.
* No, the server must refuse the request as well | Right. Hiding it is good design. Refusing it is security.
:::
