---
title: "Understanding a problem without solution"
weight: 9
description: >
  Finding the constraints in conflict, tracing the search, spotting forgotten variables and constraints.
---

{{% alert title="In short" color="info" %}}
When the solver answers "no solution" and you expected one, the model usually contains a mistake: a domain that is
too small, a constraint that is wrong, or one that is missing. Choco-solver can find a **smallest subset of
constraints that has no solution on its own**, trace the search, and list the variables that no constraint involves.
{{% /alert %}}

## Finding the constraints in conflict

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/NoSolution" "conflictingSet" >}}
{{< /tabpane >}}

`findMinimumConflictingSet()` (QuickXPlain algorithm) returns a subset of constraints that has no solution, and such
that removing any of them makes it solvable. Here, `different` is not part of the conflict.
Naming the constraints makes the answer readable. `findMinimumConflictingSet(list)` only looks for the conflict among the
constraints of `list`, for instance the user requirements: the other constraints are kept, and are never part of the
answer.

## Tracing the search

On a small instance, printing the decisions and the failures shows where the search goes wrong:

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/NoSolution" "trace" >}}
{{< /tabpane >}}

`solver.showSolutions()` prints each solution found, and `solver.showShortStatistics()` the statistics at the end.

## Spotting a forgotten variable

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/NoSolution" "unconstrained" >}}
{{< /tabpane >}}

A constraint that is created but neither posted nor reified is also a classic mistake: Choco-solver prints a warning
"At least one constraint is free" when the resolution starts.

## A method

1. Check the **data** and the **domains**: a too small domain is a hidden constraint.
2. Look for a **minimum conflicting set**, and read the constraints it contains.
3. Test the model on a **tiny instance** whose solution you know, and add it as constraints: the conflict then points
   to the constraint that rejects it.
4. **Remove constraints** one family at a time until a solution appears.

## Common pitfalls

{{% alert title="Pitfalls" color="warning" %}}
- **Calling `findMinimumConflictingSet()` right after `solve()`**: it throws a `SolverException`, because the solver is
  still in a search state. Call `solver.reset()` first.
- **Concluding "no solution" after a limit**: check `solver.isStopCriterionMet()`
  (see [Limiting the search]({{< ref "Limits.md" >}})).
- **Tracing a large instance**: the output is huge. Reduce the instance first.
{{% /alert %}}

## Going further

- Documentation: the `ModelAnalyser` in [Miscellaneous]({{< ref "/docs/Advanced usages/Miscellaneous.md" >}}).
- Guide [What to do with a constraint?]({{< ref "/guides/Modeling/UseConstraint.md" >}}).
