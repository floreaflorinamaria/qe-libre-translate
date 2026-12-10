---
name: qe-test-plan
description: Build the one-page test plan from drill/recon.md - test strategy, test areas, phases that become iterations, risk and complexity per area, time budget and cut list, the recommended Claude model and effort, the framework and test-data design decisions, entry/exit criteria and out-of-scope. Ends at human gate HG2. Use after recon in the QE drill, or when asked to plan, strategise or phase the testing of a requirement.
---

# QE test plan

Decide what to test, in which order and how, so each iteration is a self-contained slice the QE can approve, implement and review.

## Inputs
`drill/recon.md` (requirements, deliverables, environment, risks, questions, testability notes, QE notes check), `input/qe-notes.md` if present, `CLAUDE.md`, and the time box from `drill/STATUS.md` (if any). If `drill/test-plan.md` exists, this is a revision: apply the QE's requested changes, keep the rest, and note the change under "Revisions".

## Write `drill/test-plan.md` – one page
Every section below is present, as a table or a few lines – one printed page, about 60 lines. It is read at HG2 and handed in, so it must stand on its own.

1. **Scope and objective** – what is tested and what quality question the testing answers; 2 lines.
2. **Deliverables map** – every deliverable from recon -> the phase or final step that produces it -> the file (e.g. tests in phases 1–3, "issues faced" and "improvements" in `README.md` at the end). No deliverable without an owner.
3. **Strategy**
   - Test levels and types (functional, negative/validation, contract, state/async, security/ownership, non-functional only if asked).
   - Stack and framework shape (default from CLAUDE.md; justify any change).
   - Oracles: where expected results come from (spec, REST conventions, recon assumptions).
   - Decisions, each with 2–3 options and the recommended one. Always these three, from recon's findings, plus any other the problem needs (test order, parallelism, special test data):
     - **System start-up** – outside the tests (default): the QE starts it from recon's instructions, the tests read the base URL from config and the smoke test fails fast with a clear message if it doesn't answer; or by the tests (launcher), only for a plain JAR and only if the QE prefers it.
     - **Test isolation** – from recon's restart/persistence finding: unique data per test, or a documented shared fixture.
     - **Poller timing** – interval and timeout from the latency recon measured, with margin.
     - **Auth** (when the API has protected endpoints) – test users: the spec's seeded users (shared, read-only use) or unique users signed up per test (isolated); one token per user, fetched once and reused; the auth table (`qe-test-case-design`) in phase 1 if the API holds per-user data, else phase 2.
4. **Test areas** – table: area, requirement ids, risk (H/M/L, from recon), complexity (H/M/L: setup, async, data, oracle difficulty), test types, priority.
5. **Phases** – each phase is one iteration and one MR. Group by area or theme (e.g. "Phase 1 – foundation and happy path", "Phase 2 – async states", "Phase 3 – validation").
   - Phase 1 always includes the framework skeleton, a smoke test and the highest-risk happy path.
   - Never cut a whole task part by default: every part of the task (e.g. API and UI) gets at least a minimal slice – its smoke or happy path – and the time box is met by cutting depth within parts, not whole parts.
   - QE notes: the QE's must-haves go in phase 1 or 2 and on the never-cut list, their risk ranking orders the phases, their constraints bind the plan. Where the plan departs from a note (recon contradicted it, or it doesn't fit the time), list it as a decision with the reason.
   - Highest risk first. Size to the time: 60 min -> 1–2 phases of 4–6 cases; 90 min -> 2–3 phases; half a day -> 3–5 phases of 5–12 cases.
   - Table: phase, areas, requirement ids, est. test cases, **est. time**, risk, complexity, rationale.
   - **Time budget** (with a time box): time used by recon, time per phase (design + gate + implement + review + gate), and `Write-up slot: <N> min` for the final coverage and README (10–15% of the box, at least 10 min) – the orchestrator computes `Write-up at` from it. The phases must fit the rest.
   - **Cut list**: what is dropped first if time runs out (depth within parts – areas or cases, lowest risk first), and what is never cut (the minimal slice of every task part, smoke + highest-risk path, defects with evidence, the written deliverables).
6. **Model and effort** – one default model and effort for the whole drill, and at most one second recommendation for the hardest part (e.g. implementing a complex async or security area), each with a one-line reason. Higher for high complexity or ambiguous oracles, lighter for repetitive data-driven cases. Use the models available in this session; effort levels low / medium / high / xhigh / max.
7. **Entry / exit criteria** – one line each, for all phases unless one differs. Entry: system answers, previous MR merged. Exit: all approved cases automated, run log clean except tagged defects, review passed.
8. **Defect handling** – one line: `drill/defects.md`, severity vs priority, `known-bug` tag for defects, `open-question` tag for spec gaps, green build with `-DexcludedGroups=known-bug,open-question`.
9. **Risks to the testing itself** – table: risk (environment, time box, flakiness, missing answers), mitigation.
10. **Out of scope and open questions** – out of scope with the reason; recon's open questions that affect the plan and every decision from section 3, each with the recommended answer or assumption.

## Self-check
- Every requirement id from recon is in an area or explicitly out of scope.
- Every high risk is covered in phase 1 or 2.
- Every phase has a time estimate; with a time box, the estimates plus the write-up slot fit the time left.
- Every deliverable has an owner; every decision and open question has a recommended answer.
- Every QE must-have is in a phase; every departure from a QE note is a listed decision.
- Every task part has at least a minimal slice in a phase; any deliverable the plan does not produce is flagged as a deliverable-dropping decision.
- The plan fits one page.

## Report in chat, then HG2
Phases in one short table (phase, areas, time), the time budget, the model recommendation, then every decision and open question with its recommended answer. Say that *Approve* accepts all recommendations unless the QE names a different choice. List any decision that drops a deliverable separately – it is never part of what *Approve* accepts. Then hand back to the gate.
