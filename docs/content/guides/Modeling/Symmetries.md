---
title: "Breaking symmetries"
weight: 11
description: >
  Interchangeable values or rows: ordering them with simple constraints or `lexChainLessEq`.
---

{{% alert title="In short" color="info" %}}
A problem has **symmetries** when some solutions can be obtained from others by swapping identical objects:
identical trucks, interchangeable rows of a matrix… The solver then explores many equivalent subtrees, and proves
that there is no solution, or no better solution, much more slowly. Adding constraints that keep only one solution
per class of equivalent solutions **breaks** these symmetries.
{{% /alert %}}

## Interchangeable values

Three identical trucks carry five items; `truck[i]` is the truck of item `i`. Renaming the trucks gives another
solution: each solution exists in 6 versions. Imposing an order on the first use of each truck keeps one of them:

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/Symmetries" "values" >}}
{{< /tabpane >}}

On this example, the number of solutions is divided by 6.

## Interchangeable rows

When the rows of a matrix of variables can be swapped, ordering them lexicographically keeps one representative.
Here, 3 rows of 3 Booleans with exactly one 1 per row: 27 solutions without the constraint, 10 with it.

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/Symmetries" "lex" >}}
{{< /tabpane >}}

`lexLess(a, b)` and `lexLessEq(a, b)` order two arrays; `lexChainLess` and `lexChainLessEq` a sequence of arrays.
Use the strict versions only when two rows can never be equal.

## Common pitfalls

{{% alert title="Pitfalls" color="warning" %}}
- **Breaking a symmetry that does not exist**: if the trucks have different capacities, they are not
  interchangeable, and the constraint removes real solutions.
- **Using a strict order when equal rows are possible**: `lexChainLess` then removes solutions.
- **Enumerating all the solutions** after breaking symmetries: you get one solution per class, not all of them.
- **Breaking symmetries against the search strategy**: the constraint keeps, say, the smallest solution of each
  class, while the strategy looks for large values first; the first solutions may then come later.
{{% /alert %}}

## Going further

- Documentation: [Constraints over integer variables]({{< ref "/docs/Modeling/IntConstraints.md" >}}), `lexLess` and
  `lexChainLess`.
- Tutorial [Golomb Ruler]({{< ref "/tutos/Golomb Ruler/_index.md" >}}), which breaks a symmetry of the ruler.
