---
title: "Solving in parallel"
weight: 11
description: >
  `ParallelPortfolio`: several copies of a model, one per thread, searching differently and sharing their bounds.
---

{{% alert title="In short" color="info" %}}
Choco-solver uses several cores with a **portfolio**: several copies of the same model are solved at the same time,
each one in its own thread and with its own search strategy. They share the best objective value found, and the first
one that ends stops the others. It is not a split of the search tree.
{{% /alert %}}

## Building one model per thread

A model belongs to one thread: write a method that **builds a new model** at each call.

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/Parallel" "build" >}}
{{< /tabpane >}}

## Solving

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/Parallel" "portfolio" >}}
{{< /tabpane >}}

By default, the portfolio **replaces the search strategy** of each model, so that they explore the search space in
different ways. To keep your own strategy for a model, add it with `addModel(model, true, true)`
(the model is *unalterable* and *reliable*).

## Common pitfalls

{{% alert title="Pitfalls" color="warning" %}}
- **Adding the same `Model` object several times**: a model cannot be solved by two threads. Build a new one each time.
- **More models than cores**: all the threads start at once, whatever the number of cores, and slow each other down.
- **Expecting reproducible runs**: the threads race each other, so the solution found and the statistics change
  from one run to another (see [Getting reproducible results]({{< ref "/guides/Practice/Reproducibility.md" >}})).
- **Expecting a speed-up proportional to the number of threads**: the copies explore overlapping spaces.
  The gain comes from the diversity of the strategies.
{{% /alert %}}

## Going further

- Documentation: [Multi-thread resolution]({{< ref "/docs/Solving/Portfolio.md" >}}), which also explains how to share
  nogoods between threads and how to declare an unreliable model.
