const fixtureHost = "http://127.0.0.1:" + (typeof FIXTURE_PORT === "undefined" ? "38765" : FIXTURE_PORT);
const response = http.get(fixtureHost + "/__fixture/reading-timezone-evidence");

if (!response.ok) {
  throw new Error("Could not read synthetic reading timezone evidence");
}

const evidence = json(response.body);
const expectedTimeZone = "America/Sao_Paulo";
const events = evidence.events || [];
const settingsGetIndex = events.findIndex((event) => event.event === "settings.get");
const timeZonePatchIndex = events.findIndex((event) =>
  event.event === "settings.patch" && event.timeZone === expectedTimeZone
);
const progressIndex = events.findIndex((event) => event.event === "reading.progress");

if (evidence.timeZone !== expectedTimeZone) {
  throw new Error("Reading timezone was not synchronized to the Sao Paulo device zone");
}

if (settingsGetIndex < 0 || timeZonePatchIndex < 0 || progressIndex < 0 ||
    !(settingsGetIndex < timeZonePatchIndex && timeZonePatchIndex < progressIndex)) {
  throw new Error("Expected settings GET, Sao Paulo timezone PATCH, then reading progress");
}
