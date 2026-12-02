---
title: "Constraints in extension: table"
weight: 7
description: >
  Listing the allowed or forbidden tuples, the universal value, the choice of the algorithm.
---

{{% alert title="In short" color="info" %}}
A `table` constraint lists the **combinations of values** that the variables may take (allowed tuples), or may not
take (forbidden tuples). It is the natural tool for a relation given as data: a catalog, a compatibility table,
a price list. Its filtering is complete (arc consistency) with the default algorithms.
{{% /alert %}}

## Allowed tuples

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/Table" "allowed" >}}
{{< /tabpane >}}

## Forbidden tuples

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/Table" "forbidden" >}}
{{< /tabpane >}}

## The universal value

A tuple may contain a **universal value**, which stands for "any value of the domain".
It shortens tables in which some variables do not matter. It is only allowed with allowed tuples, and it requires
an algorithm that supports it: `CT` (the default), `CT+` or `STR2+`:

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/Table" "universal" >}}
{{< /tabpane >}}

## Choosing the algorithm

Without an algorithm, Choco-solver uses **Compact-Table** (`CT`), unless the table would take too much memory,
in which case it uses `STR2+`. An algorithm can be forced with a third argument:

| Algorithm              | Tuples                  | Note                                   |
|------------------------|-------------------------|----------------------------------------|
| `CT`                   | allowed and forbidden   | Compact-Table: the default choice, universal value accepted |
| `CT+`                  | allowed only            | Compact-Table, universal value accepted |
| `STR2+`                | allowed only            | simple tabular reduction, universal value accepted |
| `GACSTR+`              | allowed only            | simple tabular reduction               |
| `GAC3rm`, `GAC2001`    | allowed and forbidden   | older algorithms                       |
| `GAC3rm+`, `GAC2001+`  | allowed only            | older algorithms                       |
| `MDD+`                 | allowed only            | through a multivalued decision diagram |
| `FC`                   | allowed and forbidden   | forward checking only: weak filtering  |

## Common pitfalls

{{% alert title="Pitfalls" color="warning" %}}
- **Generating a huge table by hand** for a relation that a formula states well, such as `x + y ≤ z`:
  the table grows with the product of the domain sizes. Prefer the arithmetic constraint.
- **A tuple with a value outside a domain**: it is simply never used. Check your data if the problem has fewer
  solutions than expected.
- **Mixing up allowed and forbidden tuples**: `new Tuples(true)` lists allowed tuples, `new Tuples(false)` forbidden ones.
- **Calling `setUniversalValue`**: it is deprecated and does nothing anymore. Give the universal value to the
  constructor, `new Tuples(-1)`.
- **Modifying a `Tuples` object** after the constraint is created: it is shared with the constraint.
{{% /alert %}}

## Going further

- Documentation: [Constraints over integer variables]({{< ref "/docs/Modeling/IntConstraints.md" >}}), `table`
  and `mddc`.
- Guide [Sequences and automata: regular]({{< ref "Automaton.md" >}}), when the allowed combinations follow a pattern.
