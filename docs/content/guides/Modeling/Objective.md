---
title: "Modeling an objective"
weight: 4
description: >
  Creating the objective variable, linking it to the model and giving it a correct domain before optimizing.
---

{{% alert title="In short" color="info" %}}
An objective is **a variable**, **defined by an equality**, and **minimized or maximized**.
Mistakes almost always come from a link by an inequality or from a badly chosen domain.
{{% /alert %}}

## The three steps

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/Objective" "objective" >}}
{{< /tabpane >}}

## Choosing the domain

- **Lower bound**: the smallest possible value of the expression (often 0, or the sum of the smallest terms).
- **Upper bound**: the largest possible value (the sum of the largest terms).
- A domain **larger** than needed is harmless; a **smaller** one is a hidden constraint.

A maximal budget is naturally stated by bounding the domain: `model.intVar("total", 0, 30)` imposes a cost of at most 30.

## Common pitfalls

{{% alert title="Pitfalls" color="warning" %}}
- **Linking with an inequality**: with `scalar(x, c, "<=", obj)` and a maximization, nothing prevents `obj` from
  climbing to its upper bound: the solver reports an optimum of 100 while the expression is 0.
  Always link with `"="`.
- **A cost variable that is only bounded**: if it only appears in a `"<="`, its printed value is not the real cost.
- **A domain that is too small**: the solver may answer "no solution" or miss the real optimum.
- **`if (solver.solve())`**: only gives the first solution, not the optimal one
  (see [Solving: satisfaction or optimization]({{< ref "/guides/Solving/Solve.md" >}})).
{{% /alert %}}

## Going further

- Documentation: [Launching the resolution process]({{< ref "/docs/Solving/Solving.md" >}}).
- Guide [Limiting the search]({{< ref "/guides/Solving/Limits.md" >}}): a limited optimization is not proven optimal.
