const fixtureHost = "http://127.0.0.1:" + (typeof FIXTURE_PORT === "undefined" ? "38765" : FIXTURE_PORT);
const response = http.get(fixtureHost + "/__fixture/reading-timezone-evidence");

if (!response.ok) {
  throw new Error("Could not read synthetic reading timezone evidence");
}

// The device runs in an offset-only zone ("GMT+05:30"), which the API cannot store. The app must
// keep the account's IANA zone: read settings, never PATCH the zone, and still save progress.
const evidence = json(response.body);
const expectedTimeZone = "Asia/Kolkata";
const events = evidence.events || [];
const settingsGetIndex = events.findIndex((event) => event.event === "settings.get");
const progressIndex = events.findIndex((event) => event.event === "reading.progress");
const patches = events.filter((event) => event.event.indexOf("settings.patch") === 0);

if (evidence.timeZone !== expectedTimeZone) {
  throw new Error("Account reading timezone changed from Asia/Kolkata to " + evidence.timeZone);
}

if (patches.length > 0) {
  throw new Error("Offset-only device zone was sent to the API: " + JSON.stringify(patches));
}

if (settingsGetIndex < 0 || progressIndex < 0) {
  throw new Error("Expected settings GET and reading progress, got " + JSON.stringify(events));
}
