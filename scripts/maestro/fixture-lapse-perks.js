const response = http.post(`http://127.0.0.1:${FIXTURE_PORT}/__fixture/perks`, {headers: {"Content-Type": "application/json"}, body: JSON.stringify({enabled: false, lapsed: true})});
if (response.status !== 204) throw new Error("Could not lapse fixture perks");
