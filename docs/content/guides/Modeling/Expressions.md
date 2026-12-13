---
title: "Writing expressions"
weight: 6
description: >
  `x.add(y).eq(z).post()` or `arithm`, `sum`, `scalar`: when an expression creates hidden variables, and what to prefer.
---

{{% alert title="In short" color="info" %}}
Expressions let you write a constraint almost like a formula: `x.add(y).eq(z).post()`.
They are convenient, but a complex expression is **decomposed** into auxiliary variables and small constraints.
For a sum or a linear combination, the dedicated constraints `arithm`, `sum` and `scalar` are more direct.
{{% /alert %}}

## Writing an expression

An expression is built from a variable by chaining operators, then turned into a constraint by a comparison
(`eq`, `ne`, `lt`, `le`, `gt`, `ge`), possibly combined with logical operators (`and`, `or`, `not`, `imp`…),
and posted:

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/Expressions" "expression" >}}
{{< /tabpane >}}

| Operators                                  | Meaning                                   |
|--------------------------------------------|-------------------------------------------|
| `add`, `sub`, `mul`, `div`, `mod`, `pow`   | arithmetic (`div` rounds towards 0)       |
| `neg`, `abs`, `sqr`, `min`, `max`, `dist`  | `-x`, `\|x\|`, `x²`, min, max, `\|x - y\|`  |
| `eq`, `ne`, `lt`, `le`, `gt`, `ge`         | comparisons                               |
| `and`, `or`, `xor`, `imp`, `iff`, `not`    | logical operators on comparisons          |
| `ift(a, b)`                                | `a` if the condition holds, `b` otherwise |

## What happens behind

When it is posted, the expression is analyzed: a simple one becomes a single constraint, a complex one is decomposed.
In the example above, `x + y = z` gives one constraint and no new variable, whereas the second expression
creates 7 auxiliary variables and 3 constraints.

For the usual cases, the dedicated constraints are more direct, and filter at least as well:

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/Expressions" "dedicated" >}}
{{< /tabpane >}}

## Turning an expression into a variable

`intVar()` turns an arithmetic expression into a variable, and `boolVar()` turns a comparison into a Boolean
variable that is true if and only if the comparison holds:

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/Expressions" "toVariables" >}}
{{< /tabpane >}}

{{% alert title="pychoco" color="info" %}}
pychoco does not build expression trees: Python operators (`+`, `-`, `*`, `==`, `<`…) directly return a variable,
a view or a reified constraint. Use `arithm`, `sum` and `scalar` for the constraints above.
{{% /alert %}}

## Common pitfalls

{{% alert title="Pitfalls" color="warning" %}}
- **Forgetting `.post()`** at the end of a relational expression: the constraint is not added to the model.
- **Writing a long sum term by term**, `x[0].add(x[1]).add(x[2])…`: use `model.sum(x, "=", s)`
  or `model.scalar(x, coeffs, "=", s)`, a single constraint whatever the number of terms.
- **Expecting an expression to filter like a global constraint**: a decomposition reasons locally
  (see [Global constraint or decomposition?]({{< ref "GlobalConstraints.md" >}})).
{{% /alert %}}

## Going further

- Documentation: [Building expressions on integer variables]({{< ref "/docs/Modeling/IntExpressions.md" >}}),
  which also shows how to turn an expression into a table constraint (`extension()`).
- Guide [Combining constraints with logic]({{< ref "Logic.md" >}}).
