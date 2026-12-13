---
title: "Optimizing several objectives"
weight: 10
description: >
  Pareto front, lexicographic order or weighted sum: three ways to deal with several objectives, and their limits.
---

{{% alert title="In short" color="info" %}}
With several objectives, "the best solution" has to be defined. Three answers:
**all the non-dominated solutions** (the Pareto front), a **priority order** between the objectives
(lexicographic optimization), or a **single objective** that weights them.
{{% /alert %}}

The example selects projects under a budget, maximizing the profit (`gain`) and the number of happy customers (`happy`).

## The Pareto front

A solution is *dominated* when another one is at least as good on all the objectives, and strictly better on one.
The Pareto front gathers the non-dominated solutions:

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/MultiObjective" "pareto" >}}
{{< /tabpane >}}

Here, the front has two solutions: `gain = 16, happy = 3` and `gain = 15, happy = 8`. Choosing between them is left
to the user.

## A priority order

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/MultiObjective" "lexico" >}}
{{< /tabpane >}}

## A weighted sum

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/MultiObjective" "weighted" >}}
{{< /tabpane >}}

## Which one?

| Approach         | Result                       | When to use it                                      |
|------------------|------------------------------|-----------------------------------------------------|
| Pareto front     | a set of solutions           | the decision maker chooses afterwards; few objectives |
| lexicographic    | one solution                 | the objectives have a clear priority order          |
| weighted sum     | one solution                 | the objectives can be traded against each other     |

## Common pitfalls

{{% alert title="Pitfalls" color="warning" %}}
- **Objectives in different directions** with `findParetoFront` or `findLexOptimalSolution`: all are minimized, or all
  are maximized. To mix them, optimize the opposite of an objective (`model.neg(x)`, see
  [Declaring variables]({{< ref "/guides/Modeling/DeclareVariables.md" >}})).
- **Expecting a weighted sum to reach every Pareto solution**: whatever the weights, some solutions of the front are
  never optimal for a weighted sum.
- **Weights on very different scales** (euros and minutes): one objective drowns the other. Normalize them first.
- **A Pareto front on a large problem**: it may contain many solutions, and computing it takes longer than a single
  optimization. Set a limit (see [Limiting the search]({{< ref "Limits.md" >}})).
{{% /alert %}}

## Going further

- Documentation: multi-objective optimization in
  [Launching the resolution process]({{< ref "/docs/Solving/Solving.md" >}}).
- Guide [Modeling an objective]({{< ref "/guides/Modeling/Objective.md" >}}).
