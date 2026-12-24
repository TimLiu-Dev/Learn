# 1. Share logic, write the UI twice

Status: accepted, 2026-12-23

## Context

People on call open the app from a notification, often at night, and need an answer in seconds. Both existing apps have native screens. The iOS team knows SwiftUI and does not know Compose. The two apps disagree about severity and about what happens after "Acknowledge".

## Decision

We share the connection, the rules and the state. Android keeps Jetpack Compose, and iOS keeps SwiftUI. Both use one small API, `PulseSdk`.

## What it costs

- Each screen is built twice. We accept this because there are only a few.
- Shared code reaches iOS as a framework. iOS developers need a JDK, and their first build is slow.
- Every change to `PulseSdk` can break the iOS app, so `./gradlew checkKotlinAbi` must pass before a merge.

## We will think again when

- there are more than about ten screens, or
- the same visual change is late on one platform three times in a row.
