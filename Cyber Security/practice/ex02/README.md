# ex02: HTTP and the proxy (Lesson 2)

**Policy:** a debt is settled only for its full amount. Only support staff may open `/support/debts`. The session cookie is protected. Run every command in the `practice` folder.

## 1. Attack with curl

Start the server with `./gradlew :ex02:starter:run`. In a second terminal, log in as Ana. `-c` saves the cookies, `-b` sends them:

```sh
curl -i -c /tmp/ana.txt -d "user=ana&password=ana-demo" http://127.0.0.1:8099/login
curl -i -b /tmp/ana.txt http://127.0.0.1:8099/debts
curl -i -b /tmp/ana.txt -d "debtId=7&amountCents=4500" http://127.0.0.1:8099/payments
```

Restart the server, so that the debt is open again. Now settle it for 1 cent, and open `/support/debts` as Ana. Look at `/tmp/ana.txt` for ideas.

## 2. The same with a proxy

1. Install [Burp Suite Community](https://portswigger.net/burp/communitydownload) or [ZAP](https://www.zaproxy.org/download/) and start it with a temporary project.
2. Both usually listen on `127.0.0.1:8080`. Burp shows the address in its proxy settings. Send curl through it with `-x`:

   ```sh
   curl -i -x http://127.0.0.1:8080 -b /tmp/ana.txt http://127.0.0.1:8099/debts
   ```

3. Find the request in the history. In Burp, send it to **Repeater**. In ZAP, open it in the **Requester**.
4. Repeat both attacks there, without curl. Try strange values too: `0`, `-4500`, `abc`, and no amount at all.

(The curl commands were tested on this computer. The Burp and ZAP steps were not.)

## 3. Fix it

1. Write one failing test per bug in `ex02/starter/src/test/kotlin/ex02/MyTrustTest.kt`.
2. Fix `PaymentApi.kt` until everything is green: `./gradlew :ex02:starter:test`
3. Repeat your attacks against the fixed server. The session cookie is now `Secure`, but curl still sends it to `127.0.0.1` over plain HTTP, because that is your own machine.

## 4. Portfolio

Write one finding in `findings/ex02.md`: "A debt can be settled for any amount". Add the changed request as evidence.
