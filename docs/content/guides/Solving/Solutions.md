---
title: "Getting and keeping solutions"
weight: 8
description: >
  `Solution` objects: recording the best one, keeping all of them, restoring a solution in the variables.
---

{{% alert title="In short" color="info" %}}
The variables only hold the values of a solution **while the solver is on it**: once the search goes on, or is over,
they no longer do. To keep a solution, copy it into a **`Solution`** object, which can be read at any time.
{{% /alert %}}

## Keeping the best solution

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/Solutions" "record" >}}
{{< /tabpane >}}

`record()` overwrites the content of the object: at the end of the loop, `best` holds the last solution found, which
is the best one in optimization. `solver.findOptimalSolution(...)` does the same in one call.

## Keeping all the solutions

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/Solutions" "keepAll" >}}
{{< /tabpane >}}

## Putting a solution back into the variables

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/Solutions" "restore" >}}
{{< /tabpane >}}

| Method                              | Effect                                                         |
|-------------------------------------|----------------------------------------------------------------|
| `new Solution(model)`               | an empty solution, for all the variables of the model          |
| `new Solution(model, vars…)`        | an empty solution, restricted to some variables (less memory)  |
| `sol.record()`                      | copies the current values of the variables; returns `sol`       |
| `sol.getIntVal(x)`                  | the value of `x` in the solution                               |
| `sol.exists()`                      | `true` if something was recorded                               |
| `sol.restore()`                     | puts the values back into the variables                        |
| `sol.copySolution()`                | an independent copy                                            |

## Common pitfalls

{{% alert title="Pitfalls" color="warning" %}}
- **Reading `x.getValue()` after the loop**: the variables are no longer instantiated; you get a bound, not a solution.
- **Adding the same `Solution` object to a list at each solution**: they all hold the last one.
  Create a new object, or use `copySolution()`.
- **A solution restricted to some variables**, then read on another one: its value was not recorded.
- **Recording all the solutions of a large problem**: memory grows with each one. Process them on the fly instead.
{{% /alert %}}

## Going further

- Documentation: [Dealing with solutions]({{< ref "/docs/Solving/Solutions.md" >}}).
- Guide [Solving: satisfaction or optimization]({{< ref "Solve.md" >}}).
