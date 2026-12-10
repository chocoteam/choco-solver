---
title: "Counting"
weight: 9
description: >
  `count`, `among`, `nValues`, `globalCardinality`: counting values instead of summing reified Booleans.
---

{{% alert title="In short" color="info" %}}
"How many variables take this value?", "how many different values are used?": global constraints answer these
questions directly. They are shorter to write and filter better than a sum of reified Booleans.
{{% /alert %}}

## In practice

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/Counting" "counting" >}}
{{< /tabpane >}}

| Constraint                                          | States that…                                                         |
|-----------------------------------------------------|----------------------------------------------------------------------|
| `model.count(v, x, n)`                              | exactly `n` variables of `x` take the value `v` (`v` may be a variable) |
| `model.among(n, x, values)`                         | exactly `n` variables of `x` take a value in `values`                |
| `model.nValues(x, n)`                               | the variables of `x` take exactly `n` different values               |
| `model.atLeastNValues(x, n, ac)`, `atMostNValues`   | at least, at most `n` different values                               |
| `model.globalCardinality(x, values, occ, closed)`   | `values[i]` is taken by exactly `occ[i]` variables; with `closed`, no other value is allowed |

"At most" and "at least" are stated through the domain of the counting variable `n`: `[0, 2]` means at most 2.

## Common pitfalls

{{% alert title="Pitfalls" color="warning" %}}
- **Summing reified Booleans** (`x[i] = v ⇔ b[i]`, then `sum(b) = n`): correct, but longer and weaker.
- **A counting variable with a fixed value** when a bound is meant: `model.intVar(2)` means *exactly* 2.
- **One `count` per value** when all the values are counted: `globalCardinality` reasons on all of them at once
  (see [Global constraint or decomposition?]({{< ref "GlobalConstraints.md" >}})).
{{% /alert %}}

## Going further

- Documentation: [Constraints over integer variables]({{< ref "/docs/Modeling/IntConstraints.md" >}}).
