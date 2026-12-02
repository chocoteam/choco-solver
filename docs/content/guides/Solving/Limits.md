---
title: "Limiting the search"
weight: 2
description: >
  Limiting the time, the nodes or the solutions, and interpreting a result obtained under a limit.
---

{{% alert title="In short" color="info" %}}
A limit **interrupts** the search. The result then changes meaning: "no solution found" no longer means
"no solution", and the best solution found is **not necessarily optimal**.
{{% /alert %}}

## Setting a limit

Limits are set **before** the resolution:

| Limit                 | choco-solver                  | pychoco                                              |
|-----------------------|-------------------------------|------------------------------------------------------|
| time                  | `solver.limitTime("10s")`     | `solver.limit_time("10s")` or `time_limit="10s"`     |
| number of nodes       | `solver.limitNode(10_000)`    | `node_limit=10000`                                   |
| number of fails       | `solver.limitFail(1_000)`     | `fail_limit=1000`                                    |
| number of solutions   | `solver.limitSolution(5)`     | `solution_limit=5` (`find_…` methods only)           |

In pychoco, the limits other than time are passed as parameters of `solve()` or of the `find_…` methods.

## Interpreting the result

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/Limits" "interpret" >}}
{{< /tabpane >}}

| Result             | No limit reached                | Limit reached               |
|--------------------|---------------------------------|-----------------------------|
| no solution        | the problem has no solution     | unknown                     |
| a solution (CSP)   | it exists                       | it exists                   |
| a solution (COP)   | it is optimal                   | it may not be               |

## Common pitfalls

{{% alert title="Pitfalls" color="warning" %}}
- **Concluding that there is no solution**, or **that a solution is optimal**, while `isStopCriterionMet()` is `true`.
- **Comparing two models with a time limit that is too short**: the one that did not finish is not necessarily the worse.
{{% /alert %}}

## Going further

- Documentation: [Limits]({{< ref "/docs/Solving/Limits.md" >}}).
- Guides [Solving: satisfaction or optimization]({{< ref "Solve.md" >}}) and
  [Reading the solver statistics]({{< ref "Statistics.md" >}}).
