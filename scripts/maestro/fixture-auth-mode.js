// Maestro scripts run on the CLI host, where the fixture server listens on loopback.
// (10.0.2.2 is only the emulator's alias for the host, used by the app itself.)
const fixtureHost = "http://127.0.0.1:38765";
const authCase = typeof AUTH_CASE === "undefined" ? "default" : AUTH_CASE;

http.post(
  fixtureHost + "/__fixture/auth?scenario=" + encodeURIComponent(authCase),
  {body: "{}"},
);
