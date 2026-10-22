const fixtureHost = "http://127.0.0.1:" + (typeof FIXTURE_PORT === "undefined" ? "38765" : FIXTURE_PORT);
const response = http.post(fixtureHost + "/__fixture/arm-reading-timezone", {
  body: JSON.stringify({timeZone: "UTC"}),
});

if (!response.ok) {
  throw new Error("Could not arm the synthetic UTC reading timezone fixture");
}
