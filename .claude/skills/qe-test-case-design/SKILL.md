---
name: qe-test-case-design
description: Design the test cases for one phase of the approved test plan - ids, requirement trace, preconditions, steps, test data, exact expected results with their source, priority and automation notes - using equivalence classes, boundaries, state transitions, error guessing and negative cases. Writes drill/itN/test-cases.md and ends at human gate HG3. Use in a QE drill iteration, or when asked to write scenarios or test cases for a phase or area.
---

# QE test case design

Argument: the phase number N (the iteration number is the same).

## Inputs
- `drill/test-plan.md` – phase N: areas, requirement ids, est. test cases, decisions.
- `drill/recon.md` – requirements, invalid/edge cases, assumptions.
- Earlier `drill/it*/test-cases.md` and `drill/defects.md` – don't duplicate cases; reuse known defects as context.
- If `drill/itN/test-cases.md` exists, this is a revision: apply the QE's changes, keep the ids stable, log them under "Revisions".
- `Write-up at` from `drill/STATUS.md`: if it has passed, design only the P1 cases and say so.

## Techniques (pick per requirement, say which)
Equivalence classes, boundary values, state transitions (every valid transition + forbidden ones), decision tables for combined rules, error guessing (unknown ids, wrong types, missing fields, wrong owner), contract (field types/required), and exact-count cases where the Nth call matters.

## Auth table (when the phase has protected endpoints)
Standard negative block, ids `AUTH-NN`, one row per endpoint and case, automated as one data provider (label `<METHOD path> – <case>`):

| Case | Expected result (when the spec is silent) |
|---|---|
| No credentials | 401 `[assumption: REST convention]`; accept 401 or 403 if recon saw the app use 403 |
| Invalid or malformed credentials (wrong token, wrong password, `Bearer` with no value) | 401 |
| Valid user, another user's resource (read, update, delete) | 403 or 404, never 2xx; and the resource is unchanged afterwards |
| Valid user, role without the permission | 403 |
| Expired or logged-out token – only if the spec states a lifetime or logout | 401 |

Every refusal: no data of the resource in the body, no stack trace. Ownership rows are P1 when the API holds per-user data (the most common planted bug); the others are P2. Rows for endpoints outside this phase go to "Not covered / deferred".

## Size
Stay within the plan's estimate for the phase. Extra cases found go to "Not covered / deferred" with their priority – the plan decides scope, not the design.

## Write `drill/itN/test-cases.md`
1. **Header** – phase name, areas, requirement ids in scope, techniques used.
2. **Assumptions to confirm** – every `[assumption]` expected result: case id, the expected result chosen, why. *Approve* at HG3 accepts them all unless the QE says otherwise.
3. **Cases** – one compact row per case:

   | ID | Title (behaviour) | Req | Type | Priority | Expected result | Source |

   - **ID**: `<AREA>-NN` (e.g. `FLOW-01`, `VAL-03`), unique across the drill.
   - **Priority**: `P1` – smoke and the highest-risk path, never cut; `P2` – main rules and negative cases; `P3` – edge cases, cut first. In code they are the TestNG groups `p1` / `p2` / `p3`.
   - **Expected result**: exact and checkable (status code, fields, values, state sequence). Where the spec is silent, give the accepted range (e.g. 403 or 404; any 4xx, never 2xx/5xx) and tag `[assumption: …]`.
   - **Source**: `[spec §x "short quote"]`, `[observed]` or `[assumption: reason]` – never "what the app does now" unless observed AND consistent with the spec.
   - Negative variations of one rule can be one row with a data table below the cases.
4. **Details** – only for cases whose steps, preconditions or data are not obvious from the row: preconditions, steps, data, automation note (fixture, poller vs exact calls, data provider, shared state, `singleThreaded`).
   - **Data** describes the kind of data ("unique valid user", "name of 256 characters", "id of another user's order"), so the factories generate it. Literal values only where the value itself is the point: boundaries, special ids or values from the spec.
5. **Coverage of this phase** – requirement id -> case ids; any requirement in scope without a case, with the reason.
6. **Not covered / deferred** – cases considered and dropped or deferred, with priority and why.

## Self-check
Every in-scope requirement traced; no duplicated cases; every expected result has a source; every assumption is listed under "Assumptions to confirm"; no case depends on another case's order; the count fits the plan.

## Report in chat, then HG3
Count by type and priority, the assumptions to confirm with the chosen expected results, then hand back to the gate. Say that *Approve* accepts the assumptions as listed and is also the OK to commit, push and open the MR after implementation.
