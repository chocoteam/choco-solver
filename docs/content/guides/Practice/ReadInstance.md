---
title: "Solving an instance file: FlatZinc, XCSP3"
linkTitle: "Solving an instance file"
weight: 1
description: >
  Running Choco-solver on a FlatZinc, XCSP3, DIMACS or MPS file from the command line, and the useful options.
---

{{% alert title="In short" color="info" %}}
Choco-solver solves instances written in **FlatZinc** (produced by MiniZinc), **XCSP3**, **DIMACS** (SAT) and
**MPS** directly from the command line, with the jar suffixed `-light`, without writing any Java.
The format is deduced from the file extension.
{{% /alert %}}

## Running the solver

Download `choco-solver-X.Y.Z-light.jar` from the [releases](https://github.com/chocoteam/choco-solver/releases),
then give it the file, **followed by** the options:

```sh
java -jar choco-solver-X.Y.Z-light.jar instance.fzn -a
```

| Extension         | Format    |
|-------------------|-----------|
| `.fzn`            | FlatZinc  |
| `.xml`, `.lzma`   | XCSP3     |
| `.cnf`            | DIMACS    |
| `.mps`            | MPS       |

A MiniZinc model (`.mzn`) is first compiled into FlatZinc by MiniZinc: install Choco-solver as a MiniZinc solver
(see [MiniZinc]({{< ref "/docs/Parsing/Minizinc.md" >}})), then run `minizinc --solver org.choco.choco model.mzn data.dzn`.

## Useful options

| Option                     | Effect                                                                         |
|----------------------------|--------------------------------------------------------------------------------|
| `-a`                       | searches for all the solutions                                                  |
| `-limit 10s,5sols`         | stops after 10 seconds or 5 solutions; each part is optional, no space          |
| `-f`                       | ignores the search strategy given in the file                                   |
| `-p 4`                     | solves with 4 threads (see [Solving in parallel]({{< ref "/guides/Solving/Parallel.md" >}})) |
| `-lcg`                     | turns on Lazy Clause Generation (see [Lazy Clause Generation]({{< ref "/guides/Solving/Lcg.md" >}})) |
| `-seed 42`                 | sets the seed of the randomized parts                                           |
| `-stasol`                  | prints statistics with each solution (FlatZinc)                                 |
| `-csv`                     | prints the statistics on exit                                                   |
| `-lvl INFO`                | a more verbose output; `SILENT` for none                                       |

The complete list is printed by the entry point of each format, run without a file, e.g.
`java -cp choco-solver-X.Y.Z-light.jar org.chocosolver.parser.flatzinc.ChocoFZN`
(also `xcsp.ChocoXCSP`, `dimacs.ChocoDIMACS` and `mps.ChocoMPS`). With these entry points too, give the file first.

## Common pitfalls

{{% alert title="Pitfalls" color="warning" %}}
- **Putting the options before the file**: they are rejected (`"-a" is not a valid option`). Give the file first.
- **A `-limit` with spaces**, `-limit 10s, 5sols`: write it without spaces. The square brackets of the documented
  form `[10s,5sols]` are optional, and must be quoted in some shells.
- **Comparing with another solver without the same limits and the same number of threads**.
- **Concluding after a `-limit`** that there is no solution, or that the last one is optimal
  (see [Limiting the search]({{< ref "/guides/Solving/Limits.md" >}})).
{{% /alert %}}

## Going further

- Documentation: [MiniZinc]({{< ref "/docs/Parsing/Minizinc.md" >}}) and [XCSP3 and DIMACS]({{< ref "/docs/Parsing/others.md" >}}).
- Guide [A black-box configuration]({{< ref "/guides/Solving/BlackBox.md" >}}).
