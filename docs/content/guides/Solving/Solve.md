---
title: "Solving: satisfaction or optimization"
weight: 1
description: >
  Finding one solution, all the solutions or the best one: which methods to call and which pitfalls to avoid.
---

{{% alert title="In short" color="info" %}}
A **CSP** looks for a solution that satisfies the constraints. A **COP** also looks for the best one according to
an objective. With Choco-solver, a COP is solved by iterating over the solutions: each one improves the previous one,
**the last one found is optimal**.
{{% /alert %}}

## The methods

| Need                  | Explicit loop                                                | Direct method                                        |
|-----------------------|--------------------------------------------------------------|------------------------------------------------------|
| one solution          | `solver.solve()`                                             | `solver.findSolution()`                              |
| all the solutions     | `while (solver.solve()) {…}`                                 | `solver.findAllSolutions()`                          |
| the best solution     | `model.setObjective(…)` then `while (solver.solve()) {…}`    | `solver.findOptimalSolution(obj, Model.MAXIMIZE)`    |

The explicit loop lets you print each solution as it is found; the direct method returns a `Solution` object,
which keeps the values, or a list of `Solution` objects.

## Satisfaction (CSP)

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/Solve" "csp" >}}
{{< /tabpane >}}

## Optimization (COP)

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/Solve" "copLoop" >}}
{{< /tabpane >}}

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/Solve" "copDirect" >}}
{{< /tabpane >}}

## Common pitfalls

{{% alert title="Pitfalls" color="warning" %}}
- **`if (solver.solve())` on a COP**: you only get the *first* solution, not the optimal one.
- **Reading the variables after the loop**: once the search is over, they are no longer instantiated.
  Print them inside the loop, or use a `Solution` object.
- **A time limit**: with `solver.limitTime("10s")`, the best solution found is not necessarily optimal.
  Check it with `solver.isObjectiveOptimal()`.
{{% /alert %}}

## Going further

- Documentation: [Launching the resolution process]({{< ref "/docs/Solving/Solving.md" >}}) and
  [Dealing with solutions]({{< ref "/docs/Solving/Solutions.md" >}}).
- Guide [Limiting the search]({{< ref "Limits.md" >}}).
