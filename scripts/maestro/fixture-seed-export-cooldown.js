const fixtureHost = "http://127.0.0.1:" + (typeof FIXTURE_PORT === "undefined" ? "38765" : FIXTURE_PORT);
const response = http.post(fixtureHost + "/__fixture/account-export-cooldown", {
  headers: { "Content-Type": "application/json" },
  body: JSON.stringify({ seconds: 30 }),
});

if (!response.ok) {
  throw new Error("Could not seed the synthetic account export cooldown");
}
