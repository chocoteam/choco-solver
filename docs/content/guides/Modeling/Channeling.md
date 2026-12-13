---
title: "Linking two viewpoints: channeling"
weight: 12
description: >
  `inverseChanneling`, `boolsIntChanneling`: modeling a problem twice and keeping both viewpoints consistent.
---

{{% alert title="In short" color="info" %}}
Some rules are easy to state with one set of variables, others with another one. A **channeling** constraint links
two viewpoints of the same problem, so that each rule can be written where it is simple, and the filtering of one
viewpoint benefits the other.
{{% /alert %}}

## Two arrays that are inverse of each other

`task[p]` is the task of person `p`, `person[t]` is the person who does task `t`:

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/Channeling" "inverse" >}}
{{< /tabpane >}}

`inverseChanneling` also implies that both arrays are permutations: no need to add `allDifferent`.
With values starting at 1, use `inverseChanneling(x, y, 1, 1)`: the offsets are the smallest values of `x` and of `y`.

## An integer and Booleans

`boolsIntChanneling` links an integer variable to one Boolean per value, which is useful to count or to weight
the values with a `sum` or a `scalar`:

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/Channeling" "bools" >}}
{{< /tabpane >}}

## Common pitfalls

{{% alert title="Pitfalls" color="warning" %}}
- **A wrong offset**: with `inverseChanneling(x, y)`, the values of `x` are indices of `y`, starting at 0.
- **Arrays of different sizes** for `inverseChanneling`: both must have the same length.
- **Branching on both viewpoints**: the search strategy should usually branch on one of them; the other one
  follows by propagation.
- **Bounded domains**: `inverseChanneling` only reaches its full filtering with enumerated domains.
{{% /alert %}}

## Going further

- Documentation: [Constraints over integer variables]({{< ref "/docs/Modeling/IntConstraints.md" >}}).
- Guide [Declaring variables]({{< ref "DeclareVariables.md" >}}).
