---
name: qe-implement
description: Implement the approved test cases of one QE drill iteration - create the iteration branch, scaffold the framework in iteration 1, write the tests, run them, classify every failure (fix test bugs, log application bugs as defects with evidence and keep their tests), rerun until only tagged defects fail, then commit, push and open the merge request automatically. Use after HG3 approval in a QE drill iteration, or when asked to automate approved test cases.
---

# QE implement

Argument: phase / iteration number N. Precondition: `drill/itN/test-cases.md` approved at HG3 (check `drill/STATUS.md`). That approval is the OK to commit, push and open the MR – don't ask again.

## Step 1 – Branch
- If a branch `qe/itN-*` already exists (the iteration was interrupted), `git switch` to it and continue from what its commits, the tests and `drill/itN/run-log.md` show.
- Otherwise `git switch main && git pull --ff-only` (skip the pull if there is no remote), then `git switch -c qe/itN-<phase-slug>`.
- If uncommitted changes exist that are not from this flow, stop and ask.

## Step 2 – Framework (iteration 1, or when missing)
- Stack and design decisions from `drill/test-plan.md`; conventions from `CLAUDE.md`.
- For a Java REST API (the default stack), start from the bundled starter: `rsync -a --exclude README.md --exclude .gitignore .claude/skills/qe-implement/starter/ ./` (its README stays in the skill as reference; `README.md` at the root is written by `qe-coverage`) – Maven wrapper, pom (Java 21 enforcer), config, app launcher, `ApiActions.send`, generic poller, base test, smoke test; see its `README.md`. Rename the package `com.qa.api` if the plan says so, set `groupId`/`artifactId`, and set the config defaults from the plan's decisions: `base.uri` (from the CLAUDE.md Project section), `poll.interval.ms` / `poll.timeout.s` (from the latency recon measured), and `app.start=false` unless the plan chose start-up by the tests (only then the JAR launcher is used). With auth: a client method for the login (or sign-up) endpoint, `Tokens.get(user, login)` to fetch each user's token once, `new ApiActions(Auth.bearer(token))` (or `basic` / `header`) per user, and the spec's test credentials as `auth.*` defaults in the pom – never in test code, never real secrets. With `app.start=false` the base test stops the suite with one clear message if the system doesn't answer. Never overwrite `CLAUDE.md`, `.claude/`, `input/` or `drill/`. For another stack, scaffold the same pieces yourself: Maven wrapper, `pom.xml`, config from system properties, an app launcher if the system ships as a runnable artifact, API client with one method per endpoint, request/response records, test data factory, poller, base test, fixtures for the plan's data decision, JSON schemas, smoke test (group `smoke`).
- Compile: `JAVA_HOME=$(/usr/libexec/java_home -v 21) ./mvnw -q test-compile`.

## Step 3 – Tests
- One test class per area; one test (or data-provider row) per test case; `description = "<TC id> – <behaviour>"`; `groups = {"itN", "p1|p2|p3"}` (priority from the test case).
- Expected results exactly as in the approved test cases. If a case cannot be automated as written, stop and ask – don't reinterpret it.
- Patterns: precondition as a hard assertion; soft assertions for several fields; evidence (body, status history) in messages; poller for "eventually", exact calls when the Nth response matters; ranges where the spec is silent; data providers with a readable label first; schemas for contracts; two independent clients (two users) for ownership, and a third without credentials (`new ApiActions()`); the auth table as one data provider of `(label, client, request)` rows; after a refused write, read the resource as its owner to prove it is unchanged.
- Reuse existing client methods, fixtures and factories; extend them rather than duplicate.

## Step 4 – Run, triage, fix, rerun
Loop until every failure is explained:
1. Run the iteration and the smoke test with the output going to a file only, then read just what triage needs – never the whole log:
   `mkdir -p target && JAVA_HOME=$(/usr/libexec/java_home -v 21) ./mvnw test -Dgroups=itN,smoke > target/itN-run-<k>.log 2>&1`
   `grep -E 'Tests run:|FAIL|ERROR|BUILD' target/itN-run-<k>.log | tail -n 40` – the counts and the failing tests;
   then, per failing test, its report in `target/surefire-reports/` (the assertion message carries the request/response evidence). The log file stays for later reads. The final runs (step 5) work the same way.
2. Classify each failure – read the actual request and response first:
   - **Environment** (port in use, Java version, dependency resolution, system not starting): fix, note under "Environment issues".
   - **Test bug** (wrong data, wrong path, timing, order dependency, precondition broken by the test): fix the test, note the cause in one line under "Test fixes".
   - **Application bug** (precondition passed, request matches the case, response contradicts the expected result): keep the test unchanged, add `"known-bug"` to its groups and `[DEF-NNN]` to its description (data-provider rows: in the label); log the defect (Step 5).
   - **Spec gap** (expected result is an assumption and the app's behaviour is a defensible alternative): not a defect – keep the test and its expected result, add `"open-question"` to its groups and `[Q-NN]` to its description, and add the question under "Open questions" for the developer / PO.
3. Group failures by root cause: one defect per cause, however many tests show it.
4. Rerun. A test that passes and fails without changes is flaky: find the cause, never add retries or sleeps. Stop after 3 attempts on the same failure and report it as unresolved.
5. Final runs, both recorded in the run log:
   - Full suite (regression of earlier iterations): `./mvnw test`. Earlier tests that newly fail are triaged the same way.
   - Green build: `./mvnw test -DexcludedGroups=known-bug,open-question` must pass; if it doesn't, something is unexplained – go back to step 2.

**Time box:** before each rerun, compare `date` with `Write-up at` in `drill/STATUS.md`. Once it has passed, stop triaging: list the failures not yet explained in the run log as `unclassified – out of time` (tests and assertions unchanged), go to Step 5, and open the MR with `[partial]` in the title.

## Step 5 – Evidence
- `drill/defects.md` – append, numbering on (`DEF-001` …); if the root cause already exists, add the new tests and evidence to that entry:
  ~~~markdown
  ## DEF-00X – <wrong behaviour from the user's view>
  **Severity:** <Critical|High|Medium|Low> (<impact>) · **Priority:** <P1|P2|P3> · **Status:** Open
  **Found by:** <TC ids> (`<Class.method>`), iteration N · **Requirement:** <R ids>
  **Steps to reproduce**
  ```bash
  <curl commands, no framework needed>
  ```
  **Expected:** <result> (<source>)
  **Actual:** <status + body, quoted from the run>
  **Notes:** <likely cause, related defects, what to tell the developer>
  ~~~
  5xx responses and leaked stack traces are always defects.
- `drill/itN/run-log.md`: each run (command, date, passed/failed/skipped), the failure table (test -> class -> root cause -> DEF/Q id or fix), test fixes, environment issues, open questions, final result, and the command for a green build (`-DexcludedGroups=known-bug,open-question`).

## Step 6 – Merge request (automatic)
- `git status`; stage the tracked changes and the files this iteration created (framework, tests, schemas, `drill/`); never stage scratch files, logs in `target/`, IDE files or secrets.
- Iteration 1 also stages the inputs and the planning trail: the spec documents in `input/` (`.md`, `.txt`, `.pdf`, `.docx`, API specs in `.json`/`.yaml`) – never executables or archives (`.jar`, `.war`, `.tar`, `.zip`, `.gz`, image exports): add those to `.gitignore` and name them with their origin in the MR body – then `drill/STATUS.md`, `drill/recon.md`, `drill/test-plan.md`, and the `CLAUDE.md` Project section – so the first MR shows what the tests are based on.
- Commit: `IT<N>: <phase name> – <n> tests, <m> defects`. No `Co-Authored-By` trailer.
- `git push -u origin <branch>`.
- `gh pr create --base main --head <branch> --title "IT<N>: <phase name>" --body-file <scratch file>`; body: scope (TC ids, requirement ids), results (counts), defects found (ids + titles), test fixes, open questions, how to run.
- If a git or gh command is refused (permission prompt denied, missing credentials, `gh` not installed or no PR permission): don't retry it another way. Print the exact remaining commands (commit, push, `gh pr create …`) in one block for the QE, wait until they say it's done, then continue.
- Update `drill/STATUS.md` (branch, MR link, results).

## Report in chat
Results (pass / fail / known-bug), defects found with severity, test fixes, the MR link. The flow continues with the qe-reviewer agent.
