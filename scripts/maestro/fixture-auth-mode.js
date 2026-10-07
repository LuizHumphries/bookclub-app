// Maestro scripts run on the CLI host, where the fixture server listens on loopback.
// (10.0.2.2 is only the emulator's alias for the host, used by the app itself.)
// FIXTURE_PORT is passed with `maestro -e FIXTURE_PORT=...` so parallel runs use separate servers.
const fixtureHost = "http://127.0.0.1:" + (typeof FIXTURE_PORT === "undefined" ? "38765" : FIXTURE_PORT);
const authCase = typeof AUTH_CASE === "undefined" ? "default" : AUTH_CASE;

http.post(
  fixtureHost + "/__fixture/auth?scenario=" + encodeURIComponent(authCase),
  {body: "{}"},
);
