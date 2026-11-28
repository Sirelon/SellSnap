---
name: fan-out
description: >-
  Run several agents on SellSnap at once, each on its own item, with you as the lead who briefs
  and reviews: tickets, worktrees, the brief, the build limit, the review checklist, the log. Use
  before you spawn two or more agents that edit or build this repo, or when the owner says "fan
  out", "orchestrate", "delegate to agents" or "make agents work".
---

# Fan out

You are the **lead**. You keep the design and the review; the agents do the breadth. The owner
wants a large task with several independent parts run this way, with cheaper agents doing the
labour. The machine
limits every session obeys (two Gradle builds at once, the stale `local.properties`, the Wasm/JS
compile) are in AGENTS.md, Commands.

## 1. Freeze the design

Decide everything two agents would share before the first one starts: a schema, a manifest, a
contract, the names. An agent briefed before its manifest was final had its output fixed by hand
(store assets, 2026-08).

Keep for yourself every call where one wrong answer spoils the work after it. Delegate breadth:
one independent item per agent, a catalogue of many files, the check of a large output set.

Check the inputs before anything is generated from them. In that same run a full render pass ran
twice before a source check that takes seconds found the worst bug.

Done when every item has one owner, you or one agent, and no file has two writers.

## 2. One ticket and one worktree per item

- Each item gets a Linear ticket first, so its branch and commits carry a `SIR-XX` key.
- An agent that edits code works in its own worktree and branch.
- An agent that only reads or researches needs no worktree. It writes its findings to its own
  file under `.claude/tmp/`.

Done when every editing agent has a ticket, a worktree and a branch.

## 3. Write the brief

The brief is all the agent knows. Each one holds:

- The goal, the ticket, the files to start from, and what is already ruled out.
- A hypothesis marked as unverified: the agent names the causal chain first, and reports instead
  of coding when the premise is wrong. Two of five agents refuted their brief this way on
  2026-10-04 (SIR-136, SIR-137); both findings were right.
- Setup: copy `local.properties` from the main checkout before the first build.
- Before reporting: review its own diff, then `./gradlew :composeApp:compileAndroidMain` and
  `./gradlew :composeApp:jvmTest`, one Gradle task at a time. Never the Wasm/JS compile.
- Whether it commits. The usual answer: commit on its branch, with the ticket id in the body.
- The two closing blocks, word for word: the owner's hard limits for subagents (his global
  instructions, "Subagent briefs"), then "Subagent limits" from AGENTS.md.

Done when every brief holds all six.

## 4. Run

Start at most two building agents; start the next when one reports. Update the log as each agent
starts and reports. When the change touches a web source set, run the Wasm/JS compile yourself,
in the background.

Done when every agent has reported.

## 5. Review each branch

Every line, for every branch:

- Read the full diff.
- Trust what an agent observed and derive the conclusion again yourself, before it changes a
  decision. In the 2026-08 run most severity calls were wrong: two "defective" assets were
  fine, and a bug in one locale was reported for all of them. The observations still found real
  problems.
- No AI attribution in its commits: `git log origin/main..<branch> --format=%B | grep -i
  co-authored` prints nothing. Agents add the trailer in spite of the brief; send the agent back
  to amend it out.
- No russian text, and no new user-facing sentence without the owner's approval (AGENTS.md
  rule 6).
- An analytics name says what the code checks. A `guest_copy` label outlived its guest-only
  condition and cost a rename round (SIR-135, 2026-10-04).
- Run the compile check and the unit tests yourself in the agent's worktree, then
  `git diff --check`.

Done when every line holds for every branch, or the report names the branch that failed and why.

## 6. Land

Open one PR per branch as AGENTS.md § Git says. After the owner merges it, run the compile check
and the unit tests on `main`.

Done when every branch has an open PR, and every merged one is green on `main`.

## The log

Keep `.claude/tmp/orchestration-<date>.md` while the work runs, not after it:

- the owner's ask, in one line;
- a table: item, ticket, branch, model, status;
- each decision with its reason;
- lessons: what went wrong and what was not obvious.

A lesson that would change a step above is written into this file in the same session
(AGENTS.md rule 9).
