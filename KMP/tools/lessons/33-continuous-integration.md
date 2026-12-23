title: Let CI check every change
win: set up a pipeline that tests both platforms without wasting money.
minutes: 35
read: Building and testing Java with Gradle | https://docs.github.com/en/actions/tutorials/build-and-test-code/java-with-gradle
also: [setup-gradle](https://github.com/gradle/actions/blob/main/docs/setup-gradle.md)
also: [About billing for GitHub Actions](https://docs.github.com/en/billing/concepts/product-billing/github-actions)
also: [Release sheet](R:release)
---
Continuous integration (CI) runs your checks on a clean machine for every pull request. For KMP, one fact shapes the design: **iPhone code can only be linked and tested on macOS, and macOS minutes cost several times as much as Linux minutes.**

So run cheap checks first, and start the Mac only when they pass.

:::file 2-mid-fieldnotes/ci/build.yml | jobs: | iphonesimulator

## Why each part is there

- `needs: shared-and-android` stops the expensive job if the cheap one fails.
- `concurrency` cancels the old run when you push again.
- `~/.konan` holds the Kotlin/Native compiler, a download of hundreds of megabytes. The cache key changes with your versions, so an upgrade fetches the new one.
- `generic/platform=iOS Simulator` builds without starting a simulator, so no device name can go out of date.
- `if: failure()` uploads the reports exactly when you need them.
- `permissions: contents: read` means a compromised action cannot push to your repository.

## Make it a rule

A check that people may ignore will be ignored. In the repository settings, require both jobs before merging. Keep the whole run under about ten minutes. If it is slower, people stop waiting for it.

A test that fails now and then teaches everyone to press "re-run". Fix it or delete it in the same week.

:::gaps stop paying for work that cannot matter
```yaml
concurrency:
  group: ${{ github.workflow }}-${{ github.ref }}
  [[cancel-in-progress]]: true

jobs:
  checks:
    runs-on: [[ubuntu-latest]]
  ios:
    [[needs]]: checks
    runs-on: [[macos-latest]]
```
hint: One key ends an older run. Another makes one job wait for a different one.
hint: Which system is cheap, and which one can link an iPhone framework?
why: A typing error in common code now costs one Linux minute. Without `needs`, it would also cost a full macOS build.
:::

:::quiz Why not run everything on macOS and keep one simple job?
- Gradle builds for Android do not work on macOS | They work well there. You do it every day.
* It costs more, and mistakes are reported later | Right. The quick Linux job gives an answer while the Mac is still starting.
- GitHub allows only one macOS job for each project | There are limits on parallel jobs, but not that one.
:::

:::quiz One iOS test fails about once in twenty runs. What do you do?
- Add an automatic retry, so the build is green | A retry also hides real bugs that only happen sometimes.
- Leave it alone, as 95% is a very good result | With ten such tests, almost half of all runs would fail.
* Find the race or remove the test this week | Right. A test that nobody trusts protects nothing.
:::

:::steps Do it now
- Copy the file to `.github/workflows/build.yml` in your own FieldNotes repository and open a pull request.
- Break a shared test on purpose. Check that the macOS job never starts.
:::
