---
name: qe-drill
description: Run the full QE flow on a testing problem - recon, test plan with a human gate, then one iteration per plan phase (test case design with a gate, implementation with an automatic merge request, independent review by the qe-reviewer agent with a gate) and a final coverage check. Use when given a requirement, assignment or spec file to test end to end, or with no argument to resume the flow from drill/STATUS.md.
---

# QE drill – orchestrator

Arguments: path to the input file (requirement, assignment, spec) and an optional time box (e.g. `90m`, `3h`; default: none). No arguments: resume.

## Start or resume
- **New drill** (no `drill/STATUS.md`): the input must exist (look in `input/` if only a name is given). Create `drill/STATUS.md` from the template below and record the start with `date '+%F %H:%M'`.
- **Resume** (`drill/STATUS.md` exists): read it, then
  - a gate is open (`Current` ends in `pending`): ask that gate again. Never assume it was answered.
  - a step was in progress: check the real state first – `git branch --show-current`, `git status --short`, `gh pr list --head <branch>`, and which `drill/` files of that step exist – and continue from the first part not done. Where git or the files disagree with `Current`, trust git and the files.
- Keep `Current` exact: the step, and inside long steps where it stands (`IT2 – implement: tests written, run 2`); `<step> – <gate> pending` while a gate waits. After every step or gate, append a row to the log with the time.
- With a time box (given once, at the start; kept in `drill/STATUS.md`):
  - On HG2 approval set `Write-up at` = start + time box − the plan's write-up slot (e.g. 10:00 + 90m − 12m = 11:18). If the QE changes the time box later, recompute it and re-check the plan.
  - At every gate show `Time used / left` (from `date`) and revisit the cut list against the actual time left, not the plan's estimates: if time is short, propose what to cut next; if time is back (phases ran faster than estimated), propose restoring what was cut – a dropped deliverable first.
  - Pass `Write-up at` to every step skill; each checks `date` against it at its own milestones. Once it has passed: finish the part in hand, record what is left in `drill/STATUS.md`, and go to coverage.

```markdown
# Drill status
Input: <path>
Time box: <e.g. 90m, or none> · Started: <YYYY-MM-DD HH:MM> · Write-up at: <HH:MM, set at HG2, or –>
Current: <step and where it stands, e.g. IT2 – HG3 pending>
Plan approved: <time or no>

| When | Step | Result / decision |
|---|---|---|
```

## Gates
HG2, HG3, HG4 and the final gate all work the same way:
1. Set `Current` to `<step> – <gate> pending` and ask with AskUserQuestion: the gate's question and options (below), plus `Time used / left` with a time box.
2. After any answer, re-read the `drill/` files the gate covers – the QE may have edited them.
3. *Revise*: apply the requested changes through the step's skill, then ask the gate again. Only the go-on options move the flow.
4. Log the decision with the time in `drill/STATUS.md`, with any instruction the QE gave along with it.

Never skip a gate, never answer one yourself, never treat silence as approval.

## Flow
1. **Recon** – invoke the `qe-recon` skill with the input path. No gate: pass on its chat report, then go on. Exception: if the preflight finds a blocker (system doesn't start, dependencies can't be downloaded), stop and ask how to proceed.
2. **Plan** – invoke `qe-test-plan` with the time box.
   **HG2:** "Test plan ready in drill/test-plan.md – approve?" *Approve* / *Revise*. With the question, list the plan's decisions and recon's open questions, each with the recommended answer; *Approve* accepts them all unless the QE names a different choice. An answer that changes the plan is a *Revise*. Any decision that drops a deliverable (a task part or a required document) is asked as a separate question in the same AskUserQuestion call, with *Keep a minimal slice* as the recommended option – *Approve* never covers it.
3. **Iterations** – one per phase in the approved plan, in order. For phase N:
   - Tell the QE the model and effort the plan recommends for this phase (the default, or the second recommendation if this phase holds the hardest part); if they differ from the current session, ask the QE to switch before design starts.
   - **Design** – invoke `qe-test-case-design` for phase N.
     **HG3:** "Test cases for phase N ready in drill/itN/test-cases.md – approve?" *Approve* / *Revise*. Approval is also the OK to commit, push and open the MR for this iteration.
   - **Implement** – invoke `qe-implement` for phase N. It ends with an MR (or the exact push/MR commands if it cannot create one).
   - **Review** – launch the `qe-reviewer` agent. Its prompt contains only: the iteration number, the branch name, the MR link if any, and the base branch. Never pass your own findings, defect classifications or opinions – the review must be independent.
     **HG4:** show the review summary (verdict, counts, top findings with ids) and ask: *Apply findings* (all, or the ids the QE names), *Next iteration*, *Stop here*.
     - *Apply findings*: fix only the chosen ids, rerun the affected tests, commit and push to the same MR, record the result in `drill/review.md` under "Resolution", then ask HG4 again (offer a re-review).
     - *Next iteration* or *Stop here*: commit `drill/review.md` and `drill/STATUS.md` to the itN branch and push – the answer is the OK. Set `Current` to `ITN – waiting for merge`, tell the QE the MR is ready to merge (link) and wait until they say it is merged (or merge it with `gh pr merge` if they say so). With the merge request, offer once: while they merge they may `/clear` the chat and switch model/effort for the next phase – everything needed is in the files, and `/qe-drill` resumes (it sees the merged MR with `gh pr view`). The flow works the same without it. Then `git switch main && git pull`, log the merge in `drill/STATUS.md` (only after the pull), and start phase N+1 – or coverage after *Stop here*.
4. **Coverage and deliverables** – after the last phase, when the QE stops, or when the time box reserved for the write-up is reached, invoke `qe-coverage`. It checks coverage and every task deliverable and writes `README.md`.
   **Final gate:** "README.md and drill/coverage.md ready – approve?" *Approve* / *Revise*. On approval commit them on a `qe/final` branch and open an MR as in `qe-implement` Step 6.

## Rules
- One phase per iteration; scope changes go back to the plan (re-run HG2).
- Keep chat output short: what was produced, where, and the gate question.
