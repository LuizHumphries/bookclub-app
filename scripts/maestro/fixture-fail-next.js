// Maestro scripts run on the CLI host, where the fixture server listens on loopback.
// (10.0.2.2 is only the emulator's alias for the host, used by the app itself.)
const fixtureHost = "http://127.0.0.1:38765";

http.post(fixtureHost + "/__fixture/fail-next?path=%2Fv1%2Fuser-books", {body: "{}"});
