---
title: "What to do with a constraint?"
weight: 2
description: >
  Post, reify or imply: the ways to use a constraint once it is created.
---

{{% alert title="In short" color="info" %}}
Creating a constraint does nothing. You then have to decide its role: **impose it** (`post`),
**represent it by a Boolean** (`reify`), or **link it to a Boolean in one direction only** (`implies`, `impliedBy`).
{{% /alert %}}

## The four actions

| Action                                     | Logical meaning      | When to use it                                    |
|--------------------------------------------|----------------------|---------------------------------------------------|
| `c.post()`                                 | `c` must hold        | general case                                      |
| `b = c.reify()` or `c.reifyWith(b)`        | `b ⇔ c`              | count, combine or penalize constraints            |
| `c.impliedBy(b)` or `model.ifThen(b, c)`   | `b ⇒ c`              | a constraint activated by a condition             |
| `c.implies(b)`                             | `c ⇒ b`              | detect that a constraint is satisfied             |

## In practice

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/UseConstraint" "actions" >}}
{{< /tabpane >}}

## Common pitfalls

{{% alert title="Pitfalls" color="warning" %}}
- **Forgetting `.post()`**: no error is raised. Choco-solver only prints the warning "At least one constraint is free"
  when the resolution starts, and the constraint is ignored.
- **Posting then reifying the same constraint**: Choco-solver throws a `SolverException`
  ("This propagator is already defined in a constraint"). Create two distinct constraints.
- **Testing a variable with a Java `if` while modeling**: its value is not known yet.
  Use `ifThen`, `impliedBy` or a reification.
- **`model.ifThen(...)` is not posted**: it posts the implication itself.
{{% /alert %}}

## Going further

- Documentation: [Handling constraints]({{< ref "/docs/Modeling/Constraints.md" >}}), which details reification.
- Guide [Global constraint or decomposition?]({{< ref "GlobalConstraints.md" >}}).
