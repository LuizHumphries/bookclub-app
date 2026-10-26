// Fails the next planned-year write once so the shared journey can verify its
// local error alert and an explicit retry. Run on the Maestro CLI host.
const fixtureHost = "http://127.0.0.1:" + (typeof FIXTURE_PORT === "undefined" ? "38765" : FIXTURE_PORT);
const plannedYearPath = "/v1/user-books/00000000-0000-4000-8000-000000000005";
http.post(fixtureHost + "/__fixture/fail-next?path=" + encodeURIComponent(plannedYearPath), {body: "{}"});
