# FRC 751 Git Policy

## At a glance

- Every commit starts with a type prefix: `feat`, `fix`, `docs`, `style`, `refactor`, `test`, `chore` or `wip`.
- Write commit descriptions in the imperative and make them specific.
- `main` holds competition-ready code only. `dev` holds code we are testing.
- Anything that changes robot behavior goes on its own branch and into `dev` through a pull request signed off by the software head.
- A `!` before the colon marks a breaking change. It never means anything else.
- Known-broken commits use the `wip` type and, outside time pressure, stay off `main` and `dev`.
- Never force push to `main`, `dev` or any shared branch without the software head's permission, even under time pressure.
- If you are not sure whether anyone else is working on a branch, merge. Do not rebase.

## Branches

`main` always holds competition-ready code. `dev` holds code we are testing. Everything else lives on its own branch. Outside of time pressure, nobody commits directly to `main`.

Where a change goes depends on whether it affects how the robot behaves:

| Change | Where it goes |
| --- | --- |
| No effect on robot behavior: typos, whitespace, comments, javadocs | Commit directly to `dev` |
| Affects robot behavior: new features, bug fixes, tuning, constants | Its own branch, merged into `dev` by pull request |
| Urgent fix under time pressure | May go directly to `main`. See Time pressure |

## Commits

Every commit message follows one format: a type, a colon and a space, then a description.

| Type | Use it for |
| --- | --- |
| `feat` | A new feature |
| `fix` | A bug fix or a tuning correction |
| `docs` | Documentation and javadocs |
| `style` | Formatting and whitespace, with no behavior change |
| `refactor` | Restructuring code without changing behavior |
| `test` | Adding or changing tests |
| `chore` | Maintenance such as dependencies and build config |
| `wip` | Work in progress with known or likely errors |

**Descriptions.** Write them in the imperative ("Give", not "Giving") and say what changed and why. Anyone reading the history should understand the commit without opening it.

**Breaking changes.** Put a `!` immediately before the colon, as in `feat!: ...`. Use it when a change breaks code or behavior that others rely on, such as removing or renaming a method or constant. The `!` is reserved for this and never means anything else.

**Known errors.** If you are committing something with known or likely errors, use the `wip` type and describe the problem in the commit description. Keep these commits on feature branches and out of `main` and `dev`.

**Exception.** Under time pressure, a `wip` commit may go to `main` or `dev` if it will not break anything important.

**Size.** Make each commit one logical change. If your summary needs the word "and", split it. You do not need a commit for every tiny edit, but the whole robot code should never land in a single commit. If a change is too big to describe clearly in a sentence or two, split it into several commits or open a pull request.

**Examples.** Past commit names to avoid:

- paigus
- big guy
- I want to go home

Good commit names:

- fix: Give shooter 1.7% more power to compensate for under-shooting
- style: Remove empty whitespace at bottom of Intake.java
- docs: Write javadocs for PhotonvisionSim.java

## Pull requests and approvals

Merge branches into `dev` through a pull request. The only exception is a change with no effect on robot behavior, which can be committed straight to `dev`.

The software head must sign off on every pull request before it is merged, unless you have been told otherwise. The same applies to any other action that needs the software head's approval. If the software head is unavailable both in person and online, the vice head approves in their place.

Write pull request descriptions the same way you write commit messages: clear, specific, and easy for a reviewer to follow.

## Time pressure

Under real time pressure you do not need approval for any action that would normally require it, including committing directly to `main`. The one exception is force pushing, which always needs the software head's permission.

- **Time pressure:** you are writing a new auto and your match queues in 5 minutes.
- **Not time pressure:** you want your changes pushed before practice ends so you can go home, even though it is build week one and there is practice tomorrow.

## Rebasing, merging and force pushing

When you hit conflicts, how you resolve them depends on who else is on the branch:

| Situation | Do this |
| --- | --- |
| Only you work on the branch | Rebase (preferred) |
| Others work on the branch | Merge |
| You are not sure whether others work on it | Merge |

Rebasing a branch you have already pushed rewrites its history, so it needs a force push. The rules for that:

- You may force push your own solo feature branch without asking, for example after a rebase. Use `--force-with-lease` instead of a plain force push.
- Never force push to `main`, `dev` or any branch someone else works on without the software head's permission. This holds even under time pressure.
- If you are not sure whether a branch is solo, treat it as shared.

## Working with others' changes

If you are touching someone else's changes and are not sure about them, such as when you resolve a merge conflict, talk to the person who wrote them first. If that person is not around, or you still need a second opinion, consult the vice head or the software head.

## Using AI for messages

If you use AI to write a commit message or pull request description, proofread it before you submit it. AI-generated messages are often vague or nonsensical, and the same clarity rules apply to them as to anything you write yourself.

## About this policy

The mentors or the software head can change any rule in this document at their discretion.
