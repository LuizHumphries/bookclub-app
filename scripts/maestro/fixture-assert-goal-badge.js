const response = http.get(`http://127.0.0.1:${FIXTURE_PORT}/__fixture/goal-badge-status`);
const status = json(response.body);
if (response.status !== 200 || !status.earned || !status.seen) throw new Error("Goal badge was not earned and acknowledged");
