---
title: "Reading the solver statistics"
weight: 6
description: >
  Nodes, fails, backtracks, time: what the statistics measure and how to use them to compare models.
---

{{% alert title="In short" color="info" %}}
The statistics describe **the search effort**. To compare two models or two strategies, the **number of nodes**
and the **number of fails** are more reliable than time, especially on small instances.
{{% /alert %}}

## Printing the statistics

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/Statistics" "statistics" >}}
{{< /tabpane >}}

Example of short output, for the enumeration of the 24 solutions of an `allDifferent` over 4 variables:

```
24 Solutions, Resolution time 0.002s, 47 Nodes (23,500.0 n/s), 47 Backtracks, 0 Backjumps, 0 Fails, 0 Restarts, 138 Propagations
```

## What each counter measures

| Counter           | Meaning                                                                 |
|-------------------|-------------------------------------------------------------------------|
| Solutions         | solutions found (in optimization: improving solutions)                  |
| Nodes             | nodes of the search tree visited, that is, decisions taken              |
| Fails             | failures: a domain became empty during propagation                      |
| Backtracks        | backtracks, after a failure or a solution                               |
| Resolution time   | search time, without the construction of the model                      |
| Propagations      | calls to the filtering algorithms                                       |

The counters are **cumulated** over the whole search: after a `while (solver.solve())` loop, they cover all the
solutions.

## Common pitfalls

{{% alert title="Pitfalls" color="warning" %}}
- **Comparing times of a few milliseconds**: they vary from one run to another (JVM start-up, other programs).
  Compare nodes and fails, or larger instances.
- **Comparing on a single instance**: a strategy that is better on one size may be worse on another.
- **Comparing a first solution with a complete enumeration**: the two measures do not cover the same work.
{{% /alert %}}

## Going further

- Documentation: [Statistics]({{< ref "/docs/Solving/Statistics.md" >}}).
- Guide [Limiting the search]({{< ref "Limits.md" >}}).
