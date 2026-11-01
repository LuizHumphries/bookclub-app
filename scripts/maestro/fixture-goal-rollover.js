const fixtureHost = "http://127.0.0.1:" + (typeof FIXTURE_PORT === "undefined" ? "38765" : FIXTURE_PORT);
const response = http.post(fixtureHost + "/__fixture/goal-rollover/" + GOAL_ROLLOVER_ACTION, {body: "{}"});
if (response.status !== 200) throw new Error("Goal rollover fixture did not observe " + GOAL_ROLLOVER_ACTION);
if (GOAL_ROLLOVER_ACTION === "prepare") output.goalNextYear = json(response.body).nextYear;
