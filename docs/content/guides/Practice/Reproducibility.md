---
title: "Getting reproducible results"
weight: 2
description: >
  Seeds, limits that do not depend on the machine, and reliable measures for comparing models.
---

{{% alert title="In short" color="info" %}}
A sequential run of Choco-solver is **deterministic** for a given model, strategy and seed: same decisions, same
solutions, same number of nodes. What breaks reproducibility is a **time limit**, **parallel** solving, and
randomness whose **seed** is not set.
{{% /alert %}}

## Setting the seeds

The seed of the model is declared in the settings, when the model is created. It is used by the randomized parts of
the solver, among others by the black-box configuration:

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/Reproducibility" "seed" >}}
{{< /tabpane >}}

The selectors created explicitly take their own seed:

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/Reproducibility" "strategy" >}}
{{< /tabpane >}}

## Limits that do not depend on the machine

A time limit stops the search at a point that changes from one run to another, and from one machine to another.
To get the same result every time, limit the **nodes** (`limitNode`) or the **fails** (`limitFail`).

## Measuring reliably

- Compare the **number of nodes and fails**: they do not depend on the machine
  (see [Reading the solver statistics]({{< ref "/guides/Solving/Statistics.md" >}})).
- For time, **run several times** and keep the median: the first runs of a JVM are slower (class loading,
  just-in-time compilation).
- Run on **several instances**, and with **several seeds** when the strategy is randomized.

## Common pitfalls

{{% alert title="Pitfalls" color="warning" %}}
- **Calling `model.setSeed(…)` after the model is created**: it is deprecated, and the parts created before the call
  do not see it. Use `SettingsBuilder.init().setSeed(…)`.
- **Expecting a portfolio to be reproducible**: its threads race each other
  (see [Solving in parallel]({{< ref "/guides/Solving/Parallel.md" >}})).
- **Concluding from a single run** of a randomized strategy.
- **Comparing times measured on different machines**, or while other programs run.
{{% /alert %}}

## Going further

- Guide [Limiting the search]({{< ref "/guides/Solving/Limits.md" >}}).
- Documentation: the settings in [Miscellaneous]({{< ref "/docs/Advanced usages/Miscellaneous.md" >}}).
