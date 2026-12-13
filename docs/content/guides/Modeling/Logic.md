---
title: "Combining constraints with logic"
weight: 8
description: >
  `or`, `and`, `not` on constraints, clauses on Boolean variables, and when a reification is not needed.
---

{{% alert title="In short" color="info" %}}
To state "this **or** that", combine constraints with `model.or(...)`, `model.and(...)` and `model.not(...)`.
On Boolean variables, **clauses** are the most direct form. Both avoid writing reifications by hand.
{{% /alert %}}

## Combining constraints

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/Logic" "constraints" >}}
{{< /tabpane >}}

The constraints given to `or`, `and` and `not` are **not posted** on their own: only the combination is.

| Method                         | Meaning                                    |
|--------------------------------|--------------------------------------------|
| `model.and(c1, c2, …)`         | all the constraints hold                   |
| `model.or(c1, c2, …)`          | at least one constraint holds              |
| `model.not(c)`                 | `c` does not hold                          |
| `model.ifThen(b, c)`           | `b ⇒ c` (see [What to do with a constraint?]({{< ref "UseConstraint.md" >}})) |
| `model.ifThenElse(b, c1, c2)`  | `b ⇒ c1` and `¬b ⇒ c2` (posts itself, like `ifThen`) |

`and` and `or` also accept Boolean variables: `model.or(b1, b2, b3)` states that at least one of them is true.

## Clauses on Boolean variables

A clause is a disjunction of Boolean variables, some of them negated. `addClauses(positive, negative)` states that
at least one variable of `positive` is true or one variable of `negative` is false.
In Java, `LogOp` builds any formula, which is turned into clauses:

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/Logic" "clauses" >}}
{{< /tabpane >}}

`LogOp` provides `and`, `or`, `implies`, `ifOnlyIf`, `ifThenElse`, `xor`, `nand`, `nor` and `reified`.

## Common pitfalls

{{% alert title="Pitfalls" color="warning" %}}
- **Posting the constraints given to `or`**: `model.or(c1, c2)` with `c1` already posted means `c1` must hold anyway.
- **Expecting a disjunction to filter much**: `or` only deduces something once all its constraints but one are false.
  When the disjunction has a structure (a task before or after another), a dedicated constraint is often better
  (see [Modeling scheduling problems]({{< ref "Scheduling.md" >}})).
- **Writing `if` in Java on a variable** while modeling: its value is not known yet. Use the methods above.
{{% /alert %}}

## Going further

- Documentation: [Handling constraints]({{< ref "/docs/Modeling/Constraints.md" >}}) and the logical expressions of
  [Building expressions on integer variables]({{< ref "/docs/Modeling/IntExpressions.md" >}}).
- Guide [Writing expressions]({{< ref "Expressions.md" >}}).
