# API test starter

Generic Java REST API test framework: Maven wrapper, RestAssured, TestNG, AssertJ, Awaitility, JSON schema validation.
Copied into the drill repo by the `qe-implement` skill in iteration 1; adapt package, config defaults, ApiActions, models and fixtures per task.

Run (JDK 21):
```bash
JAVA_HOME=$(/usr/libexec/java_home -v 21) ./mvnw test -Dgroups=smoke
```

Config (system properties, defaults in pom.xml): `base.uri`, `app.start`, `app.jar`, `app.java`, `app.health.path`,
`app.startup.timeout.s`, `poll.interval.ms`, `poll.timeout.s`, `auth.user`, `auth.password`, `auth.other.user`, `auth.other.password`
(test credentials from the spec only).

Auth: `new ApiActions()` sends no credentials; `new ApiActions(Auth.bearer(token))`, `Auth.basic(user, password)` or
`Auth.header(name, value)` (API key, malformed values) authenticate a client. Add the login endpoint to the client and fetch
each user's token once with `Tokens.get(user, () -> <login call>)`; one client per user for ownership tests.
Groups: `smoke`, `it<N>`, `p1`, `p2`, `p3`, `known-bug`, `open-question` (green build: `-DexcludedGroups=known-bug,open-question`).
