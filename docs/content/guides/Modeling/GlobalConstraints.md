---
title: "Global constraint or decomposition?"
weight: 5
description: >
  Why a global constraint often filters better than its decomposition into small constraints, and when it does not.
---

{{% alert title="In short" color="info" %}}
A global constraint applies to **a set of variables** and comes with a **dedicated filtering algorithm**,
which reasons on all the variables at once. Its decomposition into small constraints, each filtered separately,
sees less: it detects dead ends later.
{{% /alert %}}

## An example: `allDifferent`

`allDifferent(x₁, …, xₙ)` can be written with `n(n-1)/2` inequalities `xᵢ ≠ xⱼ`.
Both accept exactly the same solutions, but they do not filter the same way.

With `x, y, z ∈ {1, 2}`:

- **decomposition**: each inequality is arc-consistent, no value is removed;
- **`allDifferent`**: three variables for two values, the failure is detected **before any decision**.

## The effect on the search

The pigeonhole problem puts `n+1` variables, all different, in `n` values: it has no solution.
Nodes explored to prove it (variables in declaration order, smallest value first):

| `n` | decomposition into `≠` | `allDifferent` |
|-----|------------------------|----------------|
| 6   | 719                    | 0              |
| 8   | 40,319                 | 0              |
| 10  | 3,628,799              | 0              |

The decomposition has to enumerate the assignments before failing; the global constraint concludes during the
initial propagation.

## Usual correspondences

| Global constraint    | Decomposition                                               |
|----------------------|-------------------------------------------------------------|
| `allDifferent`       | pairwise inequalities `xᵢ ≠ xⱼ`                             |
| `globalCardinality`  | one `count` per value                                       |
| `among`              | reified Booleans `xᵢ ∈ V` and a sum                         |
| `element`            | implications `i = k ⇒ r = T[k]`                             |
| `cumulative`         | for each time point, a sum of the heights of running tasks  |

## When the decomposition is enough

- **Few variables, small domains**: the overhead of a dedicated algorithm does not pay off.
- **The gain depends on the implementation**: a global constraint does not always filter more,
  it depends on its algorithm and options. For example, with 4 Boolean variables, "at least three 0s" and
  "at least two 1s" is impossible: two `count` constraints do not detect it before the search,
  whereas `globalCardinality` does.
- **The global constraint does not exist**: decompose, possibly with reifications
  (see [What to do with a constraint?]({{< ref "UseConstraint.md" >}})).

{{% alert title="Pitfalls" color="warning" %}}
- **Writing a decomposition by hand** when the global constraint exists in the solver.
- **Believing that the decomposition is "simpler" for the solver**: it is simpler to read for a human,
  rarely more efficient.
{{% /alert %}}

## Going further

- Documentation: [Constraints over integer variables]({{< ref "/docs/Modeling/IntConstraints.md" >}}), which lists the
  global constraints and their filtering options.
