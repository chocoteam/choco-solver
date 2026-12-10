---
title: "Modeling scheduling problems"
weight: 10
description: >
  Tasks, `cumulative`, precedences and makespan: the building blocks of a scheduling model.
---

{{% alert title="In short" color="info" %}}
A task is described by a **start**, a **duration** and an **end**, linked by `start + duration = end`.
Resource limits are stated with **`cumulative`**, precedences with arithmetic constraints, and the end of the
schedule (*makespan*) with `max`.
{{% /alert %}}

## In practice

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/Scheduling" "cumulative" >}}
{{< /tabpane >}}

- `model.taskVar(start, duration)` creates the task and its end variable; the duration may also be a variable.
- `cumulative(tasks, heights, capacity)` states that, at any time, the sum of the heights of the running tasks
  does not exceed the capacity.
- A **unary resource** (a machine that does one task at a time) is a `cumulative` with heights 1 and capacity 1.

## Choosing the horizon

The domains of the starts go from 0 to an **horizon**, the latest possible end. The sum of the durations is always
a valid horizon; a better one, computed from a known solution, reduces the search space.

## Common pitfalls

{{% alert title="Pitfalls" color="warning" %}}
- **A horizon that is too large** ("just in case"): the domains are huge and the filtering reasons on wide bounds.
  Compute it from the data.
- **A horizon that is too small**: the problem has no solution, without any warning.
- **Forgetting that the end is exclusive**: a task starting at 2 with duration 3 runs over `[2, 5)`; another task can
  start at 5 on the same machine.
- **Stating the resource with one constraint per time point**: `cumulative` does it with a dedicated filtering.
- **Mixing up the arguments of the precedence**: "task 0 before task 2" is `end(0) ≤ start(2)`.
{{% /alert %}}

## Going further

- Tutorial [A Lazy Clause Generation overview]({{< ref "/tutos/CDCL_overview.md" >}}), on a project scheduling problem.
- Guide [Lazy Clause Generation]({{< ref "/guides/Solving/Lcg.md" >}}), often efficient on scheduling problems.
