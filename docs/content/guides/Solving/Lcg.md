---
title: "Lazy Clause Generation"
weight: 12
description: >
  When to turn on Lazy Clause Generation, what it changes in the search, and its limits.
---

{{% alert title="In short" color="info" %}}
With **Lazy Clause Generation** (LCG), each failure is analyzed and turned into a **clause** that prevents the same
failure elsewhere in the tree. The search explores far fewer nodes, but each node costs more.
It often pays off on hard problems, such as scheduling. It is off by default.
{{% /alert %}}

## Turning it on

LCG is a setting of the model, chosen when the model is created:

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/Lcg" "enable" >}}
{{< /tabpane >}}

The rest of the model does not change. With LCG, an optimization restarts at each solution, and
`setNoGoodRecordingFromRestarts()` and `setNoGoodRecordingFromSolutions(…)` are ignored: the learnt clauses play
that role.

## What changes

On the pigeonhole problem with 8 pigeons and 7 holes, decomposed into inequalities, proving that there is no solution
takes 7,235 nodes without LCG and 3,369 with it. On the project scheduling problem of the
[LCG tutorial]({{< ref "/tutos/CDCL_overview.md" >}}), the number of nodes drops from 285,653 to 356.

In the statistics, the `Backjumps` counter shows the jumps of more than one level that the clauses allow.

## Domains of integer variables

With LCG, an enumerated domain creates about two literals per value as soon as the variable is created, whereas a
bounded domain creates its literals only when they are needed. So, with LCG, `intVar(name, lb, ub)` creates a
**bounded** domain from 1,000 values (65,536 without LCG). A bounded domain only reasons on its bounds: removing a value
inside the domain has no effect. To keep an enumerated domain, create it explicitly with `intVar(name, lb, ub, false)`,
or change the threshold with `SettingsBuilder.setEnumeratedDomainSizeThresholdWithLcg(int)`.

## Common pitfalls

{{% alert title="Pitfalls" color="warning" %}}
- **Comparing the number of nodes only**: with LCG, a node costs more. Compare the time too.
- **Constraints not supported by LCG**: some of them (`distance`, `costRegular`, `keySort`, some `allDifferent`
  variants…) throw a `SolverException` when created in an LCG model. Others are decomposed, and some decomposed
  constraints cannot be reified.
- **Changing the setting after the model is created**: the settings are read when the model is built.
- **Expecting a gain on every problem**: on easy or loosely constrained problems, the overhead may dominate.
{{% /alert %}}

## Going further

- Tutorial [A Lazy Clause Generation overview]({{< ref "/tutos/CDCL_overview.md" >}}).
- Documentation: [Explanations]({{< ref "/docs/Advanced usages/Explanations.md" >}}), with the LCG settings.
