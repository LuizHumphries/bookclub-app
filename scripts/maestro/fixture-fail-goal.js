// Fail current-year goal requests until cleared so the native flow can verify retry.
const fixtureHost = "http://127.0.0.1:" + (typeof FIXTURE_PORT === "undefined" ? "38765" : FIXTURE_PORT);
const goalPath = "/v1/reading-goals/" + new Date().getFullYear();
http.post(fixtureHost + "/__fixture/fail-next?path=" + encodeURIComponent(goalPath) + "&sticky=1", {body: "{}"});
