---
title: "A black-box configuration"
weight: 13
description: >
  `BlackBoxConfigurator`: a robust search configuration, with restarts and nogoods, without writing a strategy.
---

{{% alert title="In short" color="info" %}}
When you do not know which strategy to choose, `BlackBoxConfigurator` sets up in one line a configuration that works
well on many problems: an adaptive heuristic, restarts, nogoods, last conflict. The parsers (FlatZinc, XCSP3, DIMACS, MPS)
use it as the base of their own configuration.
{{% /alert %}}

## In practice

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/BlackBox" "prepare" >}}
{{< /tabpane >}}

| Configuration | Variables                           | Value                                  | Restarts and more                                     |
|---------------|-------------------------------------|----------------------------------------|-------------------------------------------------------|
| `forCSP()`    | DOM/WDEG (a variant)                | smallest value, phase saving           | geometric restarts, nogoods, last conflict            |
| `forCOP()`    | DOM/WDEG                            | smallest value, guided by the objective, phase saving | geometric restarts, also on each solution, nogoods, last conflict |

`prepare(model)` picks `forCSP()` or `forCOP()` depending on whether an objective is declared.

## Adjusting a part

The configurator is a builder: change one part, keep the others.

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/BlackBox" "custom" >}}
{{< /tabpane >}}

The setters include `setIntVarStrategy`, `setRestartPolicy`, `setNogoodOnRestart`, `setRestartOnSolution` and
`setMetaStrategy`.

## Common pitfalls

{{% alert title="Pitfalls" color="warning" %}}
- **Calling `make(model)` before the objective is declared** with `prepare`: it then chooses the CSP configuration.
- **Judging it on a tiny problem**: an adaptive heuristic and restarts need failures to learn from.
  On a small tree, the default strategy often does as well.
{{% /alert %}}

## Going further

- Documentation: [Search Strategies]({{< ref "/docs/Solving/Strategies.md" >}}).
- Guide [Choosing a search heuristic]({{< ref "Heuristics.md" >}}).
