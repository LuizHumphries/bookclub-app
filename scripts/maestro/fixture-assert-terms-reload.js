const fixtureHost = "http://127.0.0.1:" + (typeof FIXTURE_PORT === "undefined" ? "38765" : FIXTURE_PORT);
const response = http.get(fixtureHost + "/__fixture/terms-evidence");

if (!response.ok) {
  throw new Error("Could not read synthetic Terms evidence");
}

// Exactly two sign-ups: the stale acceptance the API rejected, then the revised version the reader
// accepted after the reload. A third entry would mean the old acceptance survived the reload.
const evidence = json(response.body);
const versions = evidence.signUpVersions || [];

if (versions.length !== 2) {
  throw new Error("Expected two sign-up attempts, got " + JSON.stringify(versions));
}

if (versions[0] === evidence.currentVersion) {
  throw new Error("First sign-up should carry the outdated Terms version");
}

if (versions[1] !== evidence.currentVersion) {
  throw new Error("Retry did not accept the reloaded Terms version: " + JSON.stringify(versions));
}
