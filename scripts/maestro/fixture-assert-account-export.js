const fixtureHost = "http://127.0.0.1:" + (typeof FIXTURE_PORT === "undefined" ? "38765" : FIXTURE_PORT);
const response = http.get(fixtureHost + "/__fixture/account-export-attempts");

if (!response.ok) {
  throw new Error("Could not read synthetic account export evidence");
}

const attempts = json(response.body).attempts;
if (!Array.isArray(attempts) || attempts.length !== 1) {
  throw new Error("Expected exactly one account export POST");
}

const attempt = attempts[0];
if (attempt.format !== "json") {
  throw new Error("Expected the native JSON choice to create the export");
}

const mutationID = attempt.clientMutationId;
if (typeof mutationID !== "string" ||
    !/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(mutationID)) {
  throw new Error("Export POST did not include one valid mutation UUID");
}
