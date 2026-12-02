---
title: "Restarts"
weight: 5
description: >
  Restarting from the root: Luby and geometric policies, nogood recording, and cases where restarting is useless.
---

{{% alert title="In short" color="info" %}}
A **restart** gives up the current tree as soon as a threshold of failures is reached, then starts the search again
**from the root**. It only helps if the new dive is **different** from the previous one: with an adaptive heuristic
(DOM/WDEG, CHS…) or a random one. It is combined with **nogood recording** so as not to explore again what has
already been explored.
{{% /alert %}}

## Why restart?

A bad decision taken **close to the root** locks the search in a subtree with no solution, sometimes a huge one:
the solver has to explore it entirely before questioning that choice. Restarting makes it possible to revisit these
first choices, taking advantage of what the heuristic has learnt in the meantime (the weights of DOM/WDEG, for example).

By default, Choco-solver **does not restart**: a policy has to be declared.

## Choosing a policy

The threshold (*cutoff*) counts the **fails** since the last restart. It evolves at each restart according to the policy:

| Policy          | Threshold at the `n`-th restart                                    | Example (`s = 10`)                         |
|-----------------|--------------------------------------------------------------------|--------------------------------------------|
| **Luby**        | `s × ℓₙ`, with `ℓ = 1, 1, 2, 1, 1, 2, 4, 1, 1, 2, 1, 1, 2, 4, 8, …` | 10, 10, 20, 10, 10, 20, 40, 10, …          |
| **Geometric**   | `⌈s × gⁿ⌉`                                                         | `g = 1.5`: 10, 15, 23, 34, 51, …           |

Luby alternates short runs and a few long ones: it is a good choice when nothing is known about the problem.
The geometric policy allows longer and longer runs, and ends up behaving like a search without restarts.

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/Restarts" "restarts" >}}
{{< /tabpane >}}

In choco-solver, the limit given to `new FailCounter(model, 0)` is ignored: the policy sets the threshold.
The last argument bounds the **number of restarts**; once it is reached, the search goes on without restarting,
until the end.

{{% alert title="pychoco" color="info" %}}
The Python example requires a pychoco release newer than 0.4.0: in pychoco 0.4.0, `set_luby_restart`,
`set_geometrical_restart` and `set_nogood_recording_from_restarts` raise a `TypeError`, and the restart limit
argument does not exist.
{{% /alert %}}

## Nogoods

At each restart, `setNoGoodRecordingFromRestarts()` records the branches already refuted as **nogoods**:
forbidden combinations of decisions, propagated like constraints. The next search no longer falls into the same
dead ends.

## In optimization

`setRestartOnSolutions()` (pychoco: `set_restart_on_solutions()`) restarts **at each new solution**.
The search starts again from the root with the new bound on the objective, instead of keeping on searching the
neighborhood of the previous solution. Large Neighborhood Search (LNS) relies on the same mechanism
(see [Starting from a solution: hints and LNS]({{< ref "HintsAndLns.md" >}})).

## Observing restarts

- `solver.getRestartCount()` (pychoco: `get_restart_count()`) gives the number of restarts done.
- The `Restarts` line of `printStatistics()` reports it too (see [Reading the solver statistics]({{< ref "Statistics.md" >}})).
- pychoco: `solver.show_restarts()` prints a message at each restart.

## Common pitfalls

{{% alert title="Pitfalls" color="warning" %}}
- **Restarting with a static heuristic** (`inputOrderLBSearch`, `minDomLBSearch`…) **without nogoods**:
  each restart goes through exactly the same beginning of the tree. Time is lost for nothing.
- **Enumerating all the solutions with restarts**: the solutions already found are found again after each restart.
  On the 8-Queens problem with DOM/WDEG and Luby (factor 2), `findAllSolutions()` returns many more solutions than 92. Add `setNoGoodRecordingFromSolutions(x)` (pychoco: `set_nogood_recording_from_solutions(x)`)
  to forbid each solution once found.
- **A threshold that is too small**: with a factor of 1 or 2, the heuristic has no time to learn between two restarts.
  Start around 10 to 100 fails.
- **Judging restarts on a single run** when the heuristic is random: compare on several seeds.
{{% /alert %}}

## Going further

- Documentation: [Restarts]({{< ref "/docs/Solving/Restarts.md" >}}).
- Guide [Choosing a search heuristic]({{< ref "Heuristics.md" >}}): `activityBasedSearch` and `roundRobinSearch`
  require restarts.
- Guide [Limiting the search]({{< ref "Limits.md" >}}): `solver.limitRestart(n)` (pychoco: `restart_limit=n`)
  **stops** the search after `n` restarts, whereas the last argument of `setLubyRestart` only stops restarting.
