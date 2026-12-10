---
title: "Starting from a solution: hints and LNS"
linkTitle: "Hints and LNS"
weight: 7
description: >
  Suggesting a starting solution with hints, then improving it with Large Neighborhood Search (LNS): neighborhoods, fast restarts, and why LNS never proves optimality.
---

{{% alert title="In short" color="info" %}}
Two tools for **optimization** when the search tree is too large to be explored entirely:

- **hints** (*warm start*) suggest a solution, complete or partial, for the solver to try **first**;
- **Large Neighborhood Search** (LNS) starts from the last solution found, **freezes part of it**, and tries to
  improve the rest.

Hints help find a first solution quickly, LNS improves it afterwards. LNS often finds good solutions quickly,
but it **never proves optimality**: always give it a limit.
{{% /alert %}}

## Hints: suggesting a solution

A *hint* associates a value with a variable. When the search strategy picks this variable, the solver **first tries
the suggested value**, if it is still in the domain, instead of the one the value heuristic would propose.

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/HintsAndLns" "hints" >}}
{{< /tabpane >}}

If the suggested values form a solution, the first dive finds it directly, without backtracking: the solver
immediately has a bound on the objective, which prunes the rest of the search.

What you need to know:

- **A hint constrains nothing.** If the suggested value leads to a failure, it is refuted like any decision and the
  search goes on. The search remains **complete**.
- **The hint only chooses the value**, not the variable: the order of the variables remains the one of the declared
  strategy.
- **A partial solution is enough.** Only give hints to the variables you have an idea for; the others follow the value
  heuristic.
- **Several values per variable** are possible: the first one still in the domain, in declaration order, is tried.
- **Hints only help until the first solution.** Then, the declared strategy takes over alone.
- `solver.removeHints()` (pychoco: `rem_hints()`) removes the declared hints.

## LNS: improving a solution

The principle, from the best known solution `s`:

1. **Choose a fragment**: a subset of the variables, fixed to their value in `s`. The others are **released**.
2. **Explore the neighborhood**: look, on the released variables, for a solution that improves the objective.
3. If a better solution is found, it becomes `s`. Whether the search succeeds or fails, the solver **restarts** with a
   new fragment.

Each neighborhood is small, hence quickly explored, but the fragments change at each restart: the search thus moves
from one solution to a better one.

LNS needs a first solution to start: until it has one, the solver runs a classical search with the declared strategy.
This is where hints help.

### Choosing a neighborhood

The `INeighborFactory` factory offers several ways to build the fragment:

| Neighborhood                                      | Fixed variables                                                                                                                        | Note                                |
|---------------------------------------------------|----------------------------------------------------------------------------------------------------------------------------------------|-------------------------------------|
| `INeighborFactory.random(x)`                      | a randomly drawn subset, of variable size                                                                                              | simple, independent of the model    |
| `INeighborFactory.propagationGuided(x)`           | a random variable, then, step by step, the ones the **propagation** reduced the most, until the remaining space is small enough        | freezes related variables           |
| `INeighborFactory.reversedPropagationGuided(x)`   | a variant that builds the fragment the other way round, by choosing the variables to **release**                                       | complements the previous one        |
| `INeighborFactory.blackBox(x)`                    | alternates the three previous neighborhoods                                                                                            | **good default choice**             |

`random`, `propagationGuided` and `reversedPropagationGuided` accept a seed as first argument (`random(42, x)`)
to make the search reproducible.
`INeighborFactory.sequencer(n1, n2, …)` alternates neighborhoods of your choice.

The array `x` contains the **decision variables**: there is no need to put the objective variable in it, nor variables
entirely determined by the others, propagation takes care of them.

### Declaring LNS

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/HintsAndLns" "lns" >}}
{{< /tabpane >}}

pychoco does not give access to LNS. To get close to it, you can combine restarts at each solution
(`solver.set_restart_on_solutions()`) with a random or adaptive heuristic, but the solver then freezes no variable:
this is not an LNS.

The counter given as second argument triggers a **fast restart**: if the current neighborhood has been neither solved
nor refuted after 100 fails, the solver moves on to another fragment. Unlike restart policies
(see [Restarts]({{< ref "Restarts.md" >}})), the limit of the counter is **used** here: it sets the frequency.
Without a counter (`solver.setLNS(neighbor)`), each neighborhood is explored to the end, which may take a very long
time if the fragment freezes too few variables.

If a solution is already known as a `Solution` object, it can be given to LNS as a starting point:
`solver.setLNS(neighbor, counter, solution)`.

### What LNS does not do

LNS never explores the whole search space: it may find the optimal solution, but **without being able to prove it**.
After the last improvement, it keeps on drawing fragments, in vain, until the limit.
A classical search that terminates proves optimality; an LNS always stops on a limit.

## Combining both

Hints act **before** the first solution, LNS **after**: they complement each other.

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/HintsAndLns" "combine" >}}
{{< /tabpane >}}

## Common pitfalls

{{% alert title="Pitfalls" color="warning" %}}
- **Running an LNS without a limit**: the search never stops, even once the optimum is reached.
  Always set a time, a number of solutions or a number of nodes (see [Limiting the search]({{< ref "Limits.md" >}})).
- **Concluding optimality after an LNS**: the best solution found is not proven optimal. To prove it, run a complete
  search again, giving the solution found as hints.
- **Using LNS for a satisfaction problem**: it only starts after a first solution and is meant to improve an
  objective. Without an objective, it brings nothing.
- **Giving hints on variables the strategy never picks**: the hint is only read when the strategy branches on the
  variable. A variable missing from `setSearch(…)`, or fixed by propagation before being picked, ignores its hint.
- **Expecting hints to guide the whole search**: they only help until the first solution.
{{% /alert %}}

## Going further

- Documentation: [Large Neighborhood Search]({{< ref "/docs/Solving/LNS.md" >}}).
- Guides [Restarts]({{< ref "Restarts.md" >}}) and [Modeling an objective]({{< ref "/guides/Modeling/Objective.md" >}}).
- L. Perron, P. Shaw, V. Furnon, *Propagation Guided Large Neighborhood Search*, CP 2004: the paper that introduced
  propagation-guided neighborhoods.
