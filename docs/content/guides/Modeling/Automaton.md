---
title: "Sequences and automata: regular"
weight: 13
description: >
  Describing the admissible sequences of values with a regular expression or an automaton, for instance in rostering.
---

{{% alert title="In short" color="info" %}}
When the rules apply to **sequences** of values ("never more than two nights in a row", "a rest after a night"),
describe the admissible sequences with an **automaton**, then post `regular`.
The automaton can be written as a regular expression or built state by state.
{{% /alert %}}

## With a regular expression

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/Automaton" "regexp" >}}
{{< /tabpane >}}

In the expression, each **character is a value**: `0`, `1`, `2`. A value greater than 9 is written between angle
brackets, `<12>`. The usual operators are available: `|` (or), `*` (any number), `+` (at least one), `?` (optional),
`{m,n}` (from m to n times), and parentheses.

## State by state

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/Automaton" "manual" >}}
{{< /tabpane >}}

A missing transition is forbidden: from the state `last1`, nothing allows reading a 1.

## Common pitfalls

{{% alert title="Pitfalls" color="warning" %}}
- **Writing `12` for the value twelve**: it is read as `1` followed by `2`. Write `<12>`.
- **Forgetting a final state**: sequences that end in this state are rejected, which may leave no solution.
- **An expression that accepts too much**: test it on a few sequences, or enumerate the solutions of a small instance.
- **Several overlapping rules in a single automaton**: it may become very large. Post one `regular` per rule.
{{% /alert %}}

## Going further

- Documentation: [Constraints over integer variables]({{< ref "/docs/Modeling/IntConstraints.md" >}}), `regular`,
  `costRegular` and `multiCostRegular`, which also count a cost along the sequence.
- Guide [Constraints in extension: table]({{< ref "Table.md" >}}).
