const fixtureHost = maestro.platform === "android"
  ? "http://10.0.2.2:38765"
  : "http://127.0.0.1:38765";

http.post(fixtureHost + "/__fixture/fail-next?path=%2Fv1%2Fuser-books", {body: "{}"});
