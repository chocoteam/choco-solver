---
title: "Declaring a search strategy"
weight: 3
description: >
  Choosing the order in which variables and values are explored: selectors, shortcuts and pitfalls.
---

{{% alert title="In short" color="info" %}}
A strategy answers two questions at each node of the search tree: **which variable** to instantiate, and
**with which value**. It is declared with `solver.setSearch(...)`, **before** the resolution starts,
and must cover **all** the decision variables.
{{% /alert %}}

## Without declaring anything

When no strategy is given, Choco-solver picks the variable with **DOM/WDEG** and assigns it its **smallest value**
in satisfaction. In optimization, it first tries the value the variable took in the last solution found, and
otherwise the value that improves the bound of the objective the most (`IntDomainBest`).
This choice is strengthened by *last conflict*, which first branches again on the variable responsible for the last
failure.

This is a good default choice: declaring your own strategy makes sense when you know the structure of the problem,
or to compare heuristics.

## A strategy = two selectors + variables

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/SearchStrategy" "selectors" >}}
{{< /tabpane >}}

| Variable choice               |                            | Value choice                  |                    |
|-------------------------------|----------------------------|-------------------------------|--------------------|
| `new InputOrder<>(model)`     | declaration order          | `new IntDomainMin()`          | smallest value     |
| `new FirstFail(model)`        | smallest domain            | `new IntDomainMax()`          | largest value      |
| `new DomOverWDeg<>(x, 0)`     | domain / weight of fails   | `new IntDomainMiddle(true)`   | middle value       |
|                               |                            | `new IntDomainRandom(0)`      | random value       |

## Shortcuts

| Strategy                                  | choco-solver                     | pychoco                                  |
|-------------------------------------------|----------------------------------|------------------------------------------|
| declaration order, smallest value         | `Search.inputOrderLBSearch(x)`   | `solver.set_input_order_lb_search(*x)`   |
| smallest domain, smallest value           | `Search.minDomLBSearch(x)`       | `solver.set_min_dom_lb_search(*x)`       |
| DOM/WDEG, smallest value                  | `Search.domOverWDegSearch(x)`    | `solver.set_dom_over_w_deg_search(*x)`   |
| random                                    | `Search.randomSearch(x, seed)`   | `solver.set_random_search(*x)`           |

## Chaining several strategies

`setSearch` accepts several strategies: the second one only starts once all the variables of the first one are
instantiated.

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/SearchStrategy" "chain" >}}
{{< /tabpane >}}

## Common pitfalls

{{% alert title="Pitfalls" color="warning" %}}
- **Forgetting variables**: if the strategy does not cover all the decision variables, `solve()` may return `true`
  while some variables **are not instantiated**. Add them, if needed in a second strategy.
- **Declaring the strategy after `solve()`**: it must be set before the search starts.
- **Judging a heuristic on a single instance**: compare heuristics on several instances,
  the gap may reverse from one size to another.
{{% /alert %}}

## Going further

- Documentation: [Search Strategies]({{< ref "/docs/Solving/Strategies.md" >}}) and
  [Designing a search strategy]({{< ref "/docs/Advanced usages/Strategies.md" >}}).
- Guide [Choosing a search heuristic]({{< ref "Heuristics.md" >}}).
