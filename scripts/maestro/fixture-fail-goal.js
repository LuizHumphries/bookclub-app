// Fail requests for the saved goal until cleared so the native flow can verify retry.
const fixtureHost = "http://127.0.0.1:" + (typeof FIXTURE_PORT === "undefined" ? "38765" : FIXTURE_PORT);
const status = http.get(fixtureHost + "/__fixture/status");
const years = json(status.body).goalYears;
if (status.status !== 200 || !Array.isArray(years) || years.length !== 1) throw new Error("Expected one saved fixture goal");
const goalPath = "/v1/reading-goals/" + years[0];
const failure = http.post(fixtureHost + "/__fixture/fail-next?path=" + encodeURIComponent(goalPath) + "&sticky=1", {body: "{}"});
if (failure.status !== 204) throw new Error("Could not arm the goal failure");
