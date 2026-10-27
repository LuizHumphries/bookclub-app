const response = http.post(`http://127.0.0.1:${FIXTURE_PORT}/__fixture/goal-badge`, {body: "{}"});
if (response.status !== 204) throw new Error("Could not enable the goal badge fixture");
