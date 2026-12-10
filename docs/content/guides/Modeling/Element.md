---
title: "Indexing an array with element"
weight: 3
description: >
  Reading the cell of an array whose index is a variable: offset, arrays of variables, matrices.
---

{{% alert title="In short" color="info" %}}
`element` links a variable `r` to the cell of an array `T` whose **index `i` is a variable**: `r = T[i]`.
It is the standard tool for a cost, a duration or a price that depends on a choice.
{{% /alert %}}

## In practice

The price of a task depends on the time slot `t` chosen for it:

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/Element" "element" >}}
{{< /tabpane >}}

The last argument is the **offset**: the index of the first cell. With an offset of 1, `t = 1` refers to `price[0]`.

## Variants

| Situation                                          | Code                                                                       |
|----------------------------------------------------|----------------------------------------------------------------------------|
| array of integers                                  | `model.element(r, int[] T, i, offset)`                                     |
| array of variables                                 | `model.element(r, IntVar[] T, i, offset)`                                  |
| matrix, fixed row `l`, variable column `j`         | `model.element(r, M[l], j, 0)`                                             |
| matrix, fixed column `c`, variable row `i`         | `model.element(r, ArrayUtils.getColumn(M, c), i, 0)`                       |
| matrix, variable row `i` and variable column `j`   | flatten: `model.element(r, ArrayUtils.flatten(M), k, 0)` with `k = i·p + j` |

In the last case, `p` is the number of columns, and `k` is posted with
`model.scalar(new IntVar[]{i, j}, new int[]{p, 1}, "=", k)`.

## Common pitfalls

{{% alert title="Pitfalls" color="warning" %}}
- **A wrong offset**: numbering from 1 to `n` in the problem statement, Java arrays indexed from 0.
  Choose one or the other, and pass the right offset.
- **Mixing up rows and columns**: with `costs[machine][job]`, the cost of job `j` depending on the chosen machine is
  read in **column** `j`.
- **A domain of `r` that is too small**: the cells whose value is outside the domain become forbidden.
  `element` also reduces the index to the valid cells, which is intended.
{{% /alert %}}

## Going further

- Documentation: [Constraints over integer variables]({{< ref "/docs/Modeling/IntConstraints.md" >}}), `element`.
- Guide [Modeling an objective]({{< ref "Objective.md" >}}).
