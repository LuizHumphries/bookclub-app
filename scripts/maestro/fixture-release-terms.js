// Lets the held revised-Terms request of the "terms-version-outdated" scenario finish.
const fixtureHost = "http://127.0.0.1:" + (typeof FIXTURE_PORT === "undefined" ? "38765" : FIXTURE_PORT);
const response = http.post(fixtureHost + "/__fixture/release-terms", {body: "{}"});

if (!response.ok) {
  throw new Error("Could not release the held Terms request");
}
