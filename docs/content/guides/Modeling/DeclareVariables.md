---
title: "Declaring variables"
weight: 1
description: >
  Integer and Boolean variables, arrays, bounded or enumerated domains, views: choosing the right declaration and domain.
---

{{% alert title="In short" color="info" %}}
A variable is defined by its **domain**: the set of values it can take. Give it the **smallest correct domain**:
too large, it enlarges the search space; too small, it removes solutions without warning.
{{% /alert %}}

## Common declarations

| Variable                    | choco-solver                             | pychoco                              |
|-----------------------------|------------------------------------------|--------------------------------------|
| integer, interval           | `model.intVar("x", 0, 10)`               | `model.intvar(0, 10, "x")`           |
| integer, list of values     | `model.intVar("x", new int[]{1, 3, 7})`  | `model.intvar([1, 3, 7], name="x")`  |
| Boolean                     | `model.boolVar("b")`                     | `model.boolvar(name="b")`            |
| constant                    | `model.intVar(5)`                        | `model.intvar(5)`                    |
| array of `n` variables      | `model.intVarArray("x", n, 0, 10)`       | `model.intvars(n, 0, 10, "x")`       |
| `n × p` matrix              | `model.intVarMatrix("m", n, p, 0, 10)`   | `model.intvars((n, p), 0, 10, "m")`  |

Naming variables is optional, but makes solutions and error messages much easier to read.

## Enumerated or bounded domain

An *enumerated* domain stores **every** value; a *bounded* domain only stores its **bounds**.
When you do not say which one you want, Choco-solver chooses an enumerated domain for small domains, and a bounded one
from a size threshold on (65,536 values by default).
For a variable with a large domain, such as a cost or a date, you can ask for a bounded domain:

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/DeclareVariables" "bounded" >}}
{{< /tabpane >}}

A bounded domain takes little memory, but no inner value can be removed from it:
with `x ≠ 5`, the enumerated domain `{0..10}` becomes `{0..4, 6..10}`, the bounded domain stays `[0, 10]`.

## Views

A view is a simple expression of another variable, **with no new variable and no constraint**.
It avoids creating an auxiliary variable and an equality.

| View    | choco-solver         | pychoco                       |
|---------|----------------------|-------------------------------|
| `x + c` | `model.offset(x, c)` | `model.int_offset_view(x, c)` |
| `c · x` | `model.mul(x, c)`    | `model.int_scale_view(x, c)`  |
| `-x`    | `model.neg(x)`       | `model.int_minus_view(x)`     |
| `\|x\|` | `model.abs(x)`       | `model.int_abs_view(x)`       |

For example, the diagonals of the N-Queens problem are written `model.offset(q[i], i)` and `model.offset(q[i], -i)`.

## Common pitfalls

{{% alert title="Pitfalls" color="warning" %}}
- **A "just in case" domain**, such as `[0, 1000000]` for a time slot that can only be 1 to 5:
  the search space grows with every useless value. Filtering only removes what the constraints allow to deduce,
  and a loose bound may let the solver try, then refute, many impossible values.
  Compute the bounds from the data of the problem.
- **A domain that is too small** is a hidden constraint. If the real value is not in it, the problem loses solutions,
  or even has none left.
- **Forgetting a variable in the search strategy**: it may stay uninstantiated
  (see [Declaring a search strategy]({{< ref "/guides/Solving/SearchStrategy.md" >}})).
{{% /alert %}}

## Going further

- Documentation: [Declaring variables]({{< ref "/docs/Modeling/Variables.md" >}}), and the views in
  [Building expressions on integer variables]({{< ref "/docs/Modeling/IntExpressions.md" >}}).
- Guide [What to do with a constraint?]({{< ref "UseConstraint.md" >}}).
