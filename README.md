# QE drill template

A clean, problem-independent setup for testing any requirement with Claude Code, following a human-gated flow:

recon -> test plan (**HG2**) -> per phase: test case design (**HG3**) -> implement + MR -> independent review (**HG4**) -> coverage + hand-in README (**final gate**)

The flow, rules and conventions are in [CLAUDE.md](CLAUDE.md); the skills are in `.claude/skills/`, the reviewer agent in `.claude/agents/`. A bundled Java REST API starter is in `.claude/skills/qe-implement/starter/`.

> This README is replaced by the hand-in README at the end of a drill (`qe-coverage`).

## Start a new problem (≈ 2 min)
```bash
cd ~/IdeaProjects && gh repo create <task-name> --template floreaflorinamaria/qe-drill-template --private --clone
```
```bash
cd <task-name> && mkdir input && cp <requirement file> <app jar, if any> input/
```
Optional, 3–5 min: write your first read in `input/qe-notes.md` – recon checks each point, the plan builds on your priorities, and the hand-in README reports what testing showed for each. Any section can be left out:
```markdown
# QE notes – first read
## Risky areas
## What I think they're probing
## My priorities / must-haves
## Suspicions / things that look wrong in the spec
## Constraints / preferences
```
Open a **new** Claude Code session in the folder, type `/` to check the `qe-*` skills are listed, then:
```text
/qe-drill input/<requirement file> 90m
```
`/qe-drill` without arguments resumes from `drill/STATUS.md`.

## Prerequisites
- JDK 21 (Maven runs with `JAVA_HOME=$(/usr/libexec/java_home -v 21)`), network or VPN for the Maven mirror.
- Docker Desktop running, if the system under test ships as an image or compose file.
- `gh` logged in with a token that has Contents + Pull requests (read/write) for the new repo.
- Permissions come with the template in `.claude/settings.json` (git, gh, Maven, curl, java, docker), so the flow is not blocked by prompts. `gh pr merge` is left out on purpose: merging stays your action. Personal additions go in `.claude/settings.local.json` (git-ignored).

## Improving the template
This repo is the master copy. After improving a skill in a drill repo, copy it back and push:
```bash
rsync -a --delete <drill-repo>/.claude/skills/ ~/IdeaProjects/qe-drill-template/.claude/skills/ && rsync -a <drill-repo>/.claude/agents/ ~/IdeaProjects/qe-drill-template/.claude/agents/
```
Copy `CLAUDE.md` back by hand: its Project section must stay empty here.
