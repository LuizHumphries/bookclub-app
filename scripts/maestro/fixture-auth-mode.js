const fixtureHost = maestro.platform === "android"
  ? "http://10.0.2.2:38765"
  : "http://127.0.0.1:38765";
const authCase = typeof AUTH_CASE === "undefined" ? "default" : AUTH_CASE;

http.post(
  fixtureHost + "/__fixture/auth?scenario=" + encodeURIComponent(authCase),
  {body: "{}"},
);
