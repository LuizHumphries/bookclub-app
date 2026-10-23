const fixtureHost = "http://127.0.0.1:" + (typeof FIXTURE_PORT === "undefined" ? "38765" : FIXTURE_PORT);
// READING_TIME_ZONE is the account's stored reading zone; flows that need another one pass it with env.
const timeZone = typeof READING_TIME_ZONE === "undefined" ? "UTC" : READING_TIME_ZONE;
const response = http.post(fixtureHost + "/__fixture/arm-reading-timezone", {
  body: JSON.stringify({timeZone: timeZone}),
});

if (!response.ok) {
  throw new Error("Could not arm the synthetic " + timeZone + " reading timezone fixture");
}
