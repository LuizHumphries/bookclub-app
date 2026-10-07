// Fails every GET /v1/user-books (sticky) until fixture-fail-clear.js runs: the apps fetch the list more than once
// around sign-in, so a single failure is consumed before the Library tab loads.
// Maestro scripts run on the CLI host, where the fixture server listens on loopback.
// (10.0.2.2 is only the emulator's alias for the host, used by the app itself.)
// FIXTURE_PORT is passed with `maestro -e FIXTURE_PORT=...` so parallel runs use separate servers.
const fixtureHost = "http://127.0.0.1:" + (typeof FIXTURE_PORT === "undefined" ? "38765" : FIXTURE_PORT);

http.post(fixtureHost + "/__fixture/fail-next?path=%2Fv1%2Fuser-books&sticky=1", {body: "{}"});
