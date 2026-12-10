---
name: qe-coverage
description: Final step of a QE drill - trace every requirement to its test cases, automated tests and latest result, compute requirement and automation coverage, list gaps, summarise defects per area, check every task deliverable, write drill/coverage.md and the README.md that hands the work in (approach, how it was built, how to run, results, defects, issues faced, improvements). Use at the end of the drill, or when asked what is covered, what is missing, how complete the testing is, or to write the final README.
---

# QE coverage and deliverables

## Inputs
`drill/recon.md` (R ids, deliverables, risks, environment), `drill/test-plan.md` (areas, deliverables map, out of scope), all `drill/it*/test-cases.md` and `drill/it*/run-log.md`, `drill/defects.md`, `drill/review.md`, `drill/STATUS.md` (gate decisions), `input/qe-notes.md` if present, the test sources (`description` holds the TC id), and the final run below.

## 0. Final run – the only source of results
Surefire reports are overwritten by every run, so earlier reports may miss tests. Run the full suite once on the final code, output to a file:
`mkdir -p target && JAVA_HOME=$(/usr/libexec/java_home -v 21) ./mvnw test > target/final-run.log 2>&1`
Read the counts (`grep -E 'Tests run:|FAIL|ERROR|BUILD' target/final-run.log | tail -n 40`) and `target/surefire-reports/` for per-test results. Every number in both documents comes from this run. If the system doesn't answer, stop and ask the QE to start it.

## Order and time
Write `README.md` first – it is the hand-in – then `drill/coverage.md`. If `Write-up at` plus the write-up slot leaves little time, `coverage.md` keeps only sections 1, 2 and 4 and says so.

## 1. Write `README.md` (the hand-in)
Written for the person who set the task; short sections, facts from `drill/`, no new claims. Structure the sections after the task's own deliverables (use its letters/titles); cover at least:
- **Overview** – what was tested and the approach in 5 lines (risk-based phases, human-gated, independent review).
- **How this was built** – Claude Code with this template: the flow and its gates, what the QE decided, changed or rejected at each gate (from the log in `drill/STATUS.md`), the independent review per iteration and what was applied. 5–8 lines; it shows the testing decisions were the QE's.
- **QE assessment** (only with `input/qe-notes.md`) – the QE's first-read hypotheses and what the testing showed for each: confirmed (DEF/Q ids or passing tests), disproved, or not tested (why). 3–6 lines, in the QE's terms.
- **How to run** – prerequisites (JDK, Docker Desktop, network/VPN), starting the system as the `CLAUDE.md` Project section describes (Docker Desktop and terminal), test commands: full run, one phase (`-Dgroups=itN`), green build (`-DexcludedGroups=known-bug,open-question`), configuration properties (`-Dbase.uri`, poll settings).
- **Framework** – layers and key design decisions with the reason (from the plan).
- **Results** – the summary numbers and a link to `drill/coverage.md`.
- **Defects found** – table: id, title, severity, link to `drill/defects.md`.
- **Issues faced** – environment and test problems from the run logs and recon preflight, each with how it was solved.
- **Open questions and assumptions** – for the PO / developer: each `Q-NN` with its tests, and the assumptions from recon and the test cases.
- **Improvements / next steps** – the gaps, cut phases, framework improvements (reporting, CI, parallelism), each with the reason.

## 2. Write `drill/coverage.md`
1. **Summary** – requirements covered / total, test cases automated / total, tests passed / failed (known-bug) / failed (open-question) / other, defects by severity.
2. **Traceability matrix** – one row per requirement: R id, requirement (short), TC ids, test methods, latest result, defect or question ids, status (`covered`, `covered – failing (DEF)`, `covered – open question (Q)`, `designed not automated`, `not covered`, `out of scope`).
3. **Risk coverage** – each recon risk: covered by which cases, residual risk.
4. **Gaps** – uncovered requirements, cases not automated, failures left `unclassified – out of time`, untested invalid/edge cases from recon, phases cut for time, areas with only happy paths; each with a recommendation and priority.
5. **Defects per area** – counts and the open ones that block release.
6. **Deliverables check** – every deliverable from recon: status (`done` / `partial` / `missing`) and where it is (file, section, MR).
7. **Quality statement** – 3–5 sentences a QE lead could say to the team: what can be trusted, what cannot, and what to do next.

## Self-check
- Counts in the summary match the matrix and the final run; every TC id in the matrix exists in a test-cases file.
- Every failing test carries a `DEF`, a `Q` or the `unclassified – out of time` mark.
- Every deliverable is `done`, or `partial`/`missing` with the reason stated in the README.
- Every command in "How to run" was executed in this drill (copy it from a run log).

## Report in chat
The summary numbers, the deliverables status, the top 3 gaps and the quality statement. Then the final gate (review `README.md` and `drill/coverage.md`).
