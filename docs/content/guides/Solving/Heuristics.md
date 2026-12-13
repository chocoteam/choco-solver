---
title: "Choosing a search heuristic"
weight: 4
description: >
  The variable and value selectors of Choco-solver, their pychoco equivalents, and how to write or strengthen your own heuristic.
---

{{% alert title="In short" color="info" %}}
Choco-solver offers a dozen ready-to-use heuristics. They fall into two families: **static** ones, which only look
at the current state of the domains, and **adaptive** ones, which learn from past failures.
When no predefined heuristic suits you, you can write your own, or strengthen one with a meta-strategy.
For the basic syntax of `setSearch`, read first [Declaring a search strategy]({{< ref "SearchStrategy.md" >}}).
{{% /alert %}}

## Choosing the variable

| Selector (choco-solver)                  | Picks the variable…                                                                                         | Family   |
|------------------------------------------|-------------------------------------------------------------------------------------------------------------|----------|
| `new InputOrder<>(model)`                | not instantiated, the first one in declaration order                                                        | static   |
| `new FirstFail(model)`                   | with the smallest domain                                                                                    | static   |
| `new AntiFirstFail(model)`               | with the largest domain                                                                                     | static   |
| `new Random<>(seed)`                     | at random                                                                                                   | random   |
| `new DomOverWDeg<>(x, seed)`             | minimizing `\|D(x)\| / w(x)`, where `w` counts the failures caused by the constraints of `x`                | adaptive |
| `new DomOverWDegRef<>(x, seed)`          | same, but the weight increment after a failure depends on the number of free variables and the domain sizes | adaptive |
| `new ConflictHistorySearch<>(x, seed)`   | whose constraints failed **recently** (CHS)                                                                 | adaptive |
| `new FailureBased<>(x, seed, 2)`         | with the highest failure **rate** after assignment, relative to its domain                                  | adaptive |
| `new FailureBased<>(x, seed, 4)`         | with the highest cumulated failure **length**, relative to its domain                                       | adaptive |
| `new PickOnDom<>(x)`                     | the most often reduced by propagation                                                                       | adaptive |

The seed breaks ties: with the same seed, the search is reproducible.

## Choosing the value

| Selector                       | Value tried first                                                                       |
|--------------------------------|-----------------------------------------------------------------------------------------|
| `new IntDomainMin()`           | the smallest                                                                            |
| `new IntDomainMax()`           | the largest                                                                             |
| `new IntDomainMiddle(true)`    | the closest to the middle of `[lb, ub]` (rounded down; `false`: rounded up)             |
| `new IntDomainMedian()`        | the median of the values of the domain                                                  |
| `new IntDomainRandom(seed)`    | a random value                                                                          |
| `new IntDomainBest()`          | the one that improves the bound of the objective the most (optimization)                |

In optimization, the default strategy first tries the value the variable took **in the last solution**
(`IntDomainLast`), and otherwise `IntDomainBest`: a better solution is searched for close to the previous one.

## Shortcuts

Each shortcut combines a variable selector with `IntDomainMin`.

| Variable heuristic                       | choco-solver                           | pychoco                                         |
|------------------------------------------|----------------------------------------|-------------------------------------------------|
| DOM/WDEG                                 | `Search.domOverWDegSearch(x)`          | `solver.set_dom_over_w_deg_search(*x)`          |
| refined DOM/WDEG                         | `Search.domOverWDegRefSearch(x)`       | `solver.set_dom_over_w_deg_ref_search(*x)`      |
| CHS                                      | `Search.conflictHistorySearch(x)`      | `solver.set_conflict_history_search(*x)`        |
| failure rate                             | `Search.failureRateBasedSearch(x)`     | `solver.set_failure_rate_based_search(*x)`      |
| failure length                           | `Search.failureLengthBasedSearch(x)`   | `solver.set_failure_length_based_search(*x)`    |
| PickOnDom                                | `Search.pickOnDom(x)`                  | `solver.set_pick_on_dom_search(*x)`             |
| *activity-based* (value included)        | `Search.activityBasedSearch(x)`        | `solver.set_activity_based_search(*x)`          |
| round robin over several heuristics      | `Search.roundRobinSearch(x)`           | `solver.set_round_robin_search(*x)`             |

`activityBasedSearch` and `roundRobinSearch` only give good results **with restarts**
(see [Restarts]({{< ref "Restarts.md" >}})).

## Writing your own heuristic

A variable selector receives the array of variables and returns the one to branch on, or `null` when all of them are
instantiated. A value selector receives the chosen variable and returns a value **of its domain**.

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/Heuristics" "custom" >}}
{{< /tabpane >}}

In pychoco, the Python functions are called back at each node: a homemade heuristic is much slower than a predefined one.

## Strengthening a heuristic: meta-strategies

A meta-strategy **wraps** an existing strategy and changes the choice of the variable after a failure.
They are only available in choco-solver.

| Meta-strategy                         | Effect                                                                                    |
|---------------------------------------|-------------------------------------------------------------------------------------------|
| `Search.lastConflict(s)`              | after a failure, first branches again on the variable that caused it (*last conflict*)    |
| `Search.lastConflict(s, k)`           | same, remembering the `k` last variables in conflict                                      |
| `Search.conflictOrderingSearch(s)`    | orders the variables by the date of their last conflict                                   |
| `Search.greedySearch(s)`              | applies the decisions without ever refuting them: a single dive, **incomplete** search    |

{{< tabpane langEqualsHeader=true >}}
{{< example "guides/Heuristics" "meta" >}}
{{< /tabpane >}}

The default strategy of Choco-solver already applies `lastConflict`; a strategy declared with `setSearch` does not,
unless you add it.

## Comparing heuristics

1. Set **the same limits** (time or nodes) for all the heuristics.
2. Run each one on **several instances** of different sizes, with several seeds if it involves randomness.
3. Compare the **number of nodes** and of **fails**, less sensitive to the machine than time
   (see [Reading the solver statistics]({{< ref "Statistics.md" >}})).

## Common pitfalls

{{% alert title="Pitfalls" color="warning" %}}
- **Returning an already instantiated variable** in a homemade selector: the decision reduces nothing and the search
  may no longer progress. Test `isInstantiated()` (or `get_lb() != get_ub()` in pychoco).
- **Returning a value outside the domain** in a value selector: each decision fails immediately, which wastes nodes.
  Start from `getLB()`, `getUB()` or `nextValue(…)`.
- **Using `greedySearch` to prove that there is no solution, or that a solution is optimal**: the search is no
  longer complete.
- **Expecting an adaptive heuristic to shine from the start**: it has not learnt anything yet.
  On a small tree, a static heuristic often does as well.
{{% /alert %}}

## Going further

- Documentation: [Search Strategies]({{< ref "/docs/Solving/Strategies.md" >}}).
- Guide [Restarts]({{< ref "Restarts.md" >}}).
- The [Javadoc](https://javadoc.io/doc/org.choco-solver/choco-solver/latest/index.html) of the `Search` class,
  for the complete list.
