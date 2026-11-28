---
paths:
  - ".maestro/**"
  - "scripts/maestro-*.sh"
---

# Maestro flows

Flows live in `.maestro/`, runner scripts in `scripts/maestro-*.sh`.

Prefer `testTag` ids over visible text in selectors — flows run in 4+ locales. Two exceptions bite: a `ModalBottomSheet` or dialog is its own window, where `testTagsAsResourceId` does not reach, so select its content by text; and `launchApp` grants every runtime permission by default (`POST_NOTIFICATIONS` included), so a flow that needs a permission undecided must pass `permissions: { all: unset }` or launch with `adb shell monkey`. Photos are never
picked through the OS picker.

Store screenshots do not come from Maestro: the `sellsnap-screenshots` skill renders them headless.

## iOS simulators

- **Boot one simulator for a Maestro run.** With two booted, their drivers contend for one port
  and Maestro answers with the other device's screen (Maestro 2.6.0, 2026-07-28): `hierarchy`, `inspect_screen` and
  screenshots look plausible and are wrong, so good `testTag`s seem to be missing. To switch
  device in one session, first run `pkill -9 -f "simulator-server ios"; pkill -9 -f
  maestro-driver-iosUITests-Runner; pkill -9 -f "xcodebuild test-without-building"`. When a
  hierarchy looks wrong, compare its size with `xcrun simctl io <udid> screenshot`.
- Use the Maestro MCP server or the `maestro` CLI on a simulator, never both: the second one
  fails with "iOS driver not ready". Reboot the simulator to recover.

## OLX login flow (`olx_login_ro.yaml`)

- A clean OLX login on iOS needs `xcrun simctl erase` plus reinstall: `clearState` and even an
  uninstall keep OLX's web session, and the login then finishes without a password.
- `inputText` on a loaded device can add a stray first character ("6sirelon@…", "vsirelon@…").
  The flow retypes until the e-mail reads back exactly and stops before the password otherwise:
  a wrong login counts against the OLX account.
- The launch announcement dialog hides the home screen from Maestro; wait for `(OK|New listing)`.
