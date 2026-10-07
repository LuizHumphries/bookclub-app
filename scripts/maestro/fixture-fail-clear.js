// Clears the sticky failure armed by fixture-fail-next.js.
const fixtureHost = "http://127.0.0.1:" + (typeof FIXTURE_PORT === "undefined" ? "38765" : FIXTURE_PORT);

http.post(fixtureHost + "/__fixture/fail-next?path=", {body: "{}"});
