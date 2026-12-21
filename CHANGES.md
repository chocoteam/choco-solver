Choco Solver ChangeLog
======================

This file is dedicated to sum up the new features added and bugs fixed in Choco-solver since the version, 4.0.0.
**Note**: double-space is replaced by "\t" character on release process. Make sure the format is ok.

NEXT MILESTONE
---------------------

### Major features:

#### Search
- `PropagationGuidedNeighborhood` now follows "Propagation Guided Large Neighborhood Search" (Perron, Shaw and Furnon, CP 2004) (#647): the size of the search space is the sum of the base-2 logarithms of the domain sizes, as in `ReversePropagationGuidedNeighborhood` (it was initialized with base-2 logarithms but updated with natural ones), the effect of a freeze on a variable is the difference of the logarithms of its domain size before and after propagation, summed when the variable is affected again (it was the last absolute reduction), and each fragment starts with an empty candidate list. The default size of `INeighborFactory.propagationGuided` becomes 43 bits (2^43 is about e^30, its former size in natural logarithms). The protected field `all` is now a `double[]`. Neighborhoods, and thus LNS runs for a given seed, differ from previous versions
- Fix `INeighborFactory.reversedPropagationGuided`: the neighborhood was built with a desired size of 0 (arguments in the order of a former constructor), so it froze every variable and LNS could never improve the solution. It now uses a desired size of 30 and a list size of 10, as `propagationGuided`
- Fix `ReversePropagationGuidedNeighborhood`: the candidate list was not reset at the start of a fragment, so its first variable was not chosen randomly and the same few neighborhoods were built again and again

### Deprecated API (to be removed in next release):

### Other closed issues and pull requests:
See [milestone 6.0.6](https://github.com/chocoteam/choco-solver/milestone/47)

#### Contributors to this release:


**Full Changelog**: https://github.com/chocoteam/choco-solver/compare/v6.0.5...v6.0.6

6.0.5 - 18 Dec 2026
---------------------

### Major features:
#### Constraints and modeling
- `ifThen(BoolVar, Constraint)` (and so `ifThen(Constraint, Constraint)` and `ifThenElse`) half-reifies the constraint with `Constraint.impliedBy` instead of fully reifying it:
  no boolean variable is created and the opposite of the constraint is no longer propagated (same filtering, fewer variables and propagators).
  A constraint already reified is still linked to its boolean, and `ifThen` no longer fails when such a constraint is given with an instantiated `ifVar`
- `scalar` (and `sum`) divide the coefficients by their gcd when posted, and round the constant accordingly
  (e.g., `2.x + 2.y <= 31` is `x + y <= 15`; `3.x + 6.y = 10` is the false constraint, `3.x + 6.y != 10` the true one).
  A large sum is decomposed after this normalization, constants and duplicate variables being folded first;
  its partial sums group the variables by coefficient and are divided by the gcd of their coefficients.
  With LCG, a linear equality is no longer turned into a table (that is, into clauses): `PropScalar` is explained.
  Posting `2.b1 + ... + 2.b156 <= 30` over booleans with LCG and table substitution created 1,376,736 clauses (256 MB), it now creates none;
  a reified linear equality no longer fails with LCG and table substitution ("Cannot reify a constraint without propagator")
- Add `IResultVariableFactory.times(String, IntVar, IntVar)` and `square(String, IntVar)`, used by `x.mul(y)` and `x.sqr()`: when the multiplication is turned into a table,
  the result is created over the values that `x * y` (or `x * x`) reaches (with LCG, enumerated over these values only);
  with a constant factor, `times` returns an affine view
- Add `OnPostDecompositionConstraint`: a constraint replaced by an equivalent decomposition (clauses, other constraints)
  when it is posted permanently before the resolution starts, and filtered by its propagators otherwise (reified,
  posted temporarily or during the resolution). Unlike constraints decomposed when created, it is reifiable and has no effect
  until it is posted. Adds `Constraint.isDecomposed()`
- `max(IntVar, IntVar[])` and `min(IntVar, IntVar[])` ignore the variables that cannot be the maximum (resp. minimum),
  e.g., a variable whose upper bound is at most the lower bound of another one (`MinMaxPresolve`).
  `max(String, IntVar[])` and `min(String, IntVar...)` do the same and give the result variable exact bounds;
  when a single variable remains, it is returned instead of a new variable.
  `max(IntVar, IntVar, IntVar)`, `min(IntVar, IntVar, IntVar)` and the `BoolVar` variants apply the same simplifications,
  and min/max arithmetic expressions and the XCSP parser use `max(String, IntVar[])` / `min(String, IntVar...)`
- Add `scalar(Variable[], double[], String, double, double epsilon)`, with an explicit tolerance, and `scalar(IntVar[], double[], String, RealVar)`, whose result is a real variable
- `table(vars, tuples)`: `maxSizeInMBToUseCompactTable` is now a memory budget shared by all the compact-table propagators of a model (default 1,024 MB), computed exactly; beyond it, STR2+ is used. Models with many tables (e.g., AircraftAssemblyLine) no longer run out of memory
- Expressions: a logical expression over literals is posted as clauses, a comparison of linear expressions as a single `scalar`, and an expression over a single variable becomes a view or a reified membership, instead of intermediary variables or tables

#### LCG
- LCG: explanations are no longer computed where they are useless: during the initial propagation, and during the look-ahead of `IntDomainBest` (each value is tried, then the deductions are undone).
  Add `Solver.isLcgActive()`, `Solver.deactivateLcg()` and `Solver.reactivateLcg()`; `Propagator.lcg()` now returns `Solver.isLcgActive()`.
  LCG integer variables accept bulk operations (`updateBounds`, `removeValues`, `removeAllValuesBut`, `removeInterval`) while LCG is paused
- LCG: `intVar(name, lb, ub)` (and the arrays and matrices built the same way) creates a bounded domain from 1,000 values, instead of 65,536:
  an enumerated domain creates about two SAT literals per value as soon as it is created, a bounded one creates its literals lazily.
  Add `SettingsBuilder.setEnumeratedDomainSizeThresholdWithLcg(int)` / `Settings.getEnumeratedDomainSizeThresholdWithLcg()`
  (`--enumeratedDomainSizeThresholdWithLcg`, `-edstlcg`); set it to 65,536 to get the former behavior.
  Variables whose domain type is explicit (`intVar(name, lb, ub, bounded)`, `intVar(name, values)`) are not affected
- With LCG, `max` and `min` (`IntVar` and `BoolVar` variants) over Boolean arguments and target (Boolean variables, negations,
  constants 0/1, integer variables of domain {0, 1}) are `OnPostDecompositionConstraint`s turned into clauses
  (`target = or(vars)`, `target = and(vars)`) when posted. The `BoolVar` variants with more than two arguments were formerly
  turned into clauses when created; they are now reifiable and have no effect until they are posted
- LCG: add `MiniSat.ConflictAnalysisListener`, attached with `MiniSat.addConflictAnalysisListener` (and removed with
  `removeConflictAnalysisListener`): it is notified of each SAT variable bumped by the conflict analysis (`onVarBump`)
  and of each learnt clause (`afterAnalysis`), for instance to follow the VSIDS activity of the variables from a variable
  selector. Listeners survive `Solver.reset()` and a new learner, and cost nothing when there is none.
  Add `MiniSat.variableOf(int)`, the variable a SAT variable is a literal of (`null` for a literal internal to the SAT solver).
  The literals that replace unreliable ones in a learnt clause are now bumped as well

### Deprecated API (to be removed in next release):

### Other closed issues and pull requests:
See [milestone 6.0.5](https://github.com/chocoteam/choco-solver/milestone/46)

#### Constraints
- An affine view `a.x + b` (`|a| > 1`, e.g. `model.mul(x, 2)`) over a bounded variable no longer claims an enumerated domain, with or without LCG:
  a value between the bounds of the view could not be removed (`removeValue` ignored it), and propagators that relied on the removal
  could accept a wrong solution (e.g. `notMember(model.intView(2, x, 1), new int[]{1, 5})` accepted 5).
  `notMember` over a bounded variable with holes (such a view) no longer becomes passive while a forbidden value remains
- `scalar(Variable[], double[], String, double)`: linear constraint with double coefficients, without Ibex, rewritten. It is now satisfied up to a tolerance (0 when a `RealVar` is involved, the precision of the model otherwise) and filters with outward rounding, applied to inexact operations only (on exact data, e.g., integer coefficients, the bounds are exact); it previously lost solutions as soon as a coefficient was not exactly representable (e.g., `0.1 * x + 0.2 * y = 0.3` had no solution). Only `"="`, `"<="` and `">="` are accepted, other operators were silently handled as `"="` and now throw a `SolverException`, as a NaN bound does. An empty sum is 0: the constraint is then either true or false
- `times(X, Y, Z)`: fix the propagator used when the bounds of `X * Y` overflow an int (`PropTimesNaiveWithLong`); when `Z` excluded 0 and `Y` was strictly positive or strictly negative, `X` and `Y` were not filtered by division
- `times(X, Y, Z)`: when the bounds of `X * Y` overflow an int, the entailment check computed the product with int arithmetic (e.g., `65536 * 65536 = 0` was satisfied), which lost solutions when the constraint was reified and misled the solution checker
- Fix `increasing` and `decreasing` (and `lexChainLess`/`lexChainLessEq` over vectors of size 1) accepting a wrong solution (`InvalidSolutionException`) when a variable occurs several times (e.g. `increasing(new IntVar[]{x, x}, 1)`)
- `intValuePrecedeChain`: no longer accepts invalid solutions when a variable has a bounded domain that strictly contains T (#1303)

#### Search
- Fix the restarts of a resolution after `Solver.reset()` (e.g., lexicographic optimization step by step): the cutoff
  sequence went on from where the previous resolution stopped (after 38 geometrical restarts of factor 1.2, the first
  cutoff was about 1,000 times larger), and with `resetCutoffOnSolution`, the sequence was not reset on a solution until
  more solutions than in the previous resolution were found

#### LCG
- LCG: constraints whose clauses or explanations use equality literals accept bounded integer variables, which provide none
  (`UnsupportedOperationException: IntVarLazyLit does not support this type of literal`): `table` and `element` (turned into clauses),
  `element` over variables, `inverseChanneling` and `intValuePrecedeChain` channel an enumerated copy of the bounded variables
  (for `table` and `element`, restricted to the values of the tuples);
  `isEq`/`isNeq` use a reified constraint instead of a view; `div` and `cumulative` (bounded duration) explain with bound literals (#1286)
- LCG: with table substitution, `pow`, `times` and `mod` accept a result with a bounded domain (e.g., `x * x` with `x` in [0, 42]
  no longer fails with "Power constraint is not supported in LCG mode"); `pow` used the tuples of the square whatever the exponent
- LCG: a satisfaction problem (no objective) solved with `Solver.setRestartOnSolutions()` enumerated the same solutions forever,
  and a solution found at the root node (no decision) left the SAT solver below its root level
  (`AssertionError` in `MiniSat.simplify` at the next restart). The clause excluding a solution, analyzed on the solution, is now
  added at the root node by the restart that follows (`Learn.onRestart()`, called by `Solver.restart()`), the unit clauses
  learnt from solutions are assigned again at each restart, and a solution at the root node ends the search without analyzing an empty clause.
  Add `MiniSat.addUnforgettableLearnt(TIntList)` and `MiniSat.getRootLevel()`
- LCG: `MiniSat.removeSatisfied` lost the count of the unforgettable learnt clauses when several of them were satisfied at the root
  (`IndexOutOfBoundsException` in `MiniSat.makeUnforgettable`, or a removable clause kept as unforgettable)
- LCG: a solver can solve again after `Solver.reset()`. The new search failed whatever the first one was (first solution, all solutions,
  `findOptimalSolution`, `findLexOptimalSolution`): `IndexOutOfBoundsException` in `MiniSat.addLearnt`, "Unexpected contradiction ... sat failure",
  or a search that never ended. `reset()` now also cancels the SAT trail back to the root world (literals fixed by the previous search,
  including the unit clauses learnt at the root level), restores the consistency flag of the SAT solver, and resets the index of the
  unforgettable learnt clauses; the counters of `LazyClauseGeneration` are synchronized at each initial propagation

#### Parsers
- FlatZinc: fix `set_diff(a, b, c)` (#1304): it was posted as a partition of `a` into `c` and `b`, which also required `b` to be a subset of `a`, so every solution where `b` holds a value not in `a` was lost (and the model could be wrongly unsatisfiable)
- FlatZinc: fix `set_symdiff(a, b, c)`: it was posted as two partitions which forced `a` and `b` to be equal, so `c` was always empty and every other solution was lost

#### Contributors to this release:
- Charles Prud'homme <charles.prudhomme@imt-atlantique.fr>
- Jean-Guillaume Fages <jg.fages@cosling.com>
- anson lam <83041511+ansonlam23@users.noreply.github.com>


**Full Changelog**: https://github.com/chocoteam/choco-solver/compare/v6.0.4...v6.0.5

6.0.4 - 10 Dec 2026
---------------------

### Major features:
- Add `Solution.exists(Variable)`: whether a solution is recorded and holds a value for the variable
- `IntDomainLast` falls back to its default selector for variables without a value in the last solution (e.g., a partial solution set by hand), instead of throwing a `SolverException`

#### Documentation
- Add "Quick guides", shown first in the website menu: 28 short practical pages on modeling, solving and running Choco-solver (one point per page, with tested Java and Python examples and the common pitfalls)

### Deprecated API (to be removed in next release):

### Other closed issues and pull requests:
See [milestone 6.0.4](https://github.com/chocoteam/choco-solver/milestone/45)

- Fix affine views `a.x + b` with `|a| >= 2`: the literal of a value the view cannot take is now the constant false (`=`) or true (`!=`) literal, instead of throwing `SolverException: Check falseLit` (e.g., `arithm(x, "=", intView(2, z, 0))`) (#1290)
- Fix `BoolEqView` and `BoolGeqView` over a negative literal (e.g., `isEq(intView(2, z, 0), 0)` is `[z = 0]`, or any view with a negative coefficient): `satVar()` lost the sign, and `getLit()` returned literals of another variable for `[b = 0]`, `[b != 1]` and `[b <= 0]`, leading to wrong clauses and explanations, hence errors ("reason ... is not asserting") or wrong solutions (#1290)
- `cumulative`: without LCG, the profile no longer records the data only needed by LCG explanations (LST/ECT of the tasks and the tasks of each profile point), which slowed down the propagation since 6.0.3
- `cumulative`: when no task can consume the resource, the relations start + duration = end of the tasks are kept, instead of leaving the end variables free (e.g., solutions found many times with `diffN` and boxes of width 0) (#1295)
- XCSP3: `noOverlap` in one dimension with `zeroIgnored="false"` no longer ignores the tasks of length 0, which gave wrong solutions (#1294)
- XCSP3: `noOverlap` in two dimensions with variable lengths accepts `zeroIgnored="false"` (#1295)

#### Contributors to this release:
- Charles Prud'homme <charles.prudhomme@imt-atlantique.fr>
- Jean-Guillaume Fages <jg.fages@cosling.com>


**Full Changelog**: https://github.com/chocoteam/choco-solver/compare/v6.0.3...v6.0.4

6.0.3 - 01 Dec 2026
---------------------

### Major features:

#### Backtrackable memory
- Fix the bounds of one-word bit sets (#934): 32-bit range operations accept the exclusive end `32`, and 64-bit writes reject indices and ranges beyond the word instead of modifying unrelated bits

#### Parsers
- XCSP3: fix several constraints found wrong by the unit tests of PyCSP3 (#1248): `pow` in primitive constraints, `allDifferent` on a matrix with `except`, `ordered` with `lengths`, `lex` on a matrix with `ge` or `gt`, `sum` with a `notin` condition and `count` with a condition on an interval
- XCSP3: handle reified constraints, i.e. `reifiedBy`, `hreifiedFrom` and `hreifiedTo`, which were ignored (#1248). The reification is refused with an explicit message when it cannot be handled, as for `slide` and logic meta-constraints
- XCSP3: fix `cardinality` with variables as values and `closed="true"` (#1260): the closure was posted on free set variables, linked neither to the list nor to the values, which raised a `ClassCastException` in the default search. `globalCardinalityDec` now states that each variable of the list is equal to one of the values
- XCSP3: fix `maximumArg` and `minimumArg` (#1260): `rank="any"` was handled as `rank="first"`, so solutions were missing, and `rank="last"` linked the index with a shifted view, which gave wrong solutions. With `rank="any"` and a condition that does not fix the index (`ne`, `in`, `gt`, ...), no auxiliary index variable is created any more, so each solution is found once
- XCSP3: fix `element` without index (#1270): with a condition on a variable (`<value> v </value>`), an interval or a set, an auxiliary index variable was enumerated with the others, so a solution was found once per matching position, and its domain had one value too many. The constraint is now stated as "at least one variable of the list satisfies the condition", without any auxiliary index
- XCSP3: fix an `IllegalStateException` when printing a solution of an instance with an array involved in no constraint (#1270): the array was declared as an empty group of variables, so the default round-robin search stopped before instantiating the other variables
- XCSP3: add `XCSPParserTest`, which checks the solutions of small instances against the ones found by brute force
- MiniZinc: the jar file installs itself as a MiniZinc solver with `java -jar choco-solver-X.Y.Z-light.jar --install-minizinc`, so that the scripts and the global constraints definition no longer need to be downloaded separately
- MiniZinc: `choco.msc` refers to its files with relative paths and the scripts find the jar file built in `parsers/target` (or given by `CHOCO_JAR`): nothing has to be edited to use them from the source code
- MiniZinc: fix the random seed set from MiniZinc (`-r`), which was refused by Choco-solver
- XCSP3: `xcsp3-exec` and `run.sh` no longer refer to absolute paths
- `java -jar choco-solver-X.Y.Z-light.jar <file>` no longer prints its arguments before solving, which broke the XCSP3 output format
- Docker: the `chocoteam/choco-solver-mzn` images, standard and with LCG (`-X`), are built and pushed on each tag
- XCSP3 and FlatZinc: fix an endless enumeration of the same solution when enumerating all solutions of a satisfaction problem with free search or LCG. Restarting on each solution is now turned on only when optimizing

#### Constraints & LCG
- `reify()` on a constraint without propagator, such as the void constraint returned by constraints decomposed with LCG (`globalCardinality`, `increasing`, `element`, `table`, ...), raises an explicit `SolverException` instead of an `ArrayIndexOutOfBoundsException` (#1274)
- Fix `allDifferent` with LCG (#1274): when the variables have enumerated domains and as many values as variables, permanent SAT clauses ("each value occurs") were added when the propagator was created, thus a reified (or unused) `allDifferent` lost solutions. They are now added when the constraint is posted, through the new `Propagator.onPost(dynamic, reified)` hook, which tells whether the propagator is reified or added during the resolution
- Document that some constraints decomposed with LCG cannot be reified, and that the decomposed `mod` forbids `Y = 0` (#1274)
- Fix a `SolverException` ("This propagator is already defined in a constraint") when the same `Task` objects are used in several `cumulative` constraints, a regression of 6.0.2 (#1282, #1283)
- Fix an `InvalidSolutionException` with an `OptionalTask` that is not performed, for instance in a `cumulative` (#1284): its entailment checked `start + duration = end` whatever the value of `performed`. The relation is now checked only when the task is performed

#### Settings
- The seed is declared in the settings: `SettingsBuilder.setSeed(long)`, the `seed` property or the `-seed` option (#1207, #1209). The `-seed` option of the parsers was ignored, and `dom/wdeg`, `CHS`, `FRBA`, `FLBA` and `activity` strategies always used a seed of 0; they now use the seed of the model. The default seed is still 0

#### Constraints & Expressions
- Fix n-ary `iff` and `xor` expressions (#1248, #1255): n-ary `iff` is now evaluated as "all the expressions are equal", as in `decompose()`, and their reification no longer relies on a free auxiliary variable
- `regular`, `costRegular` and `multiCostRegular`: values of the variables outside [0,65535], e.g. negative ones, are no longer accepted instead of raising an exception (#280)
- `regular` on an empty array is satisfied if and only if the automaton accepts the empty word, instead of raising an exception (#335)
- `FiniteAutomaton` refuses a regexp containing a letter, which was silently mapped to another value (#318)
- `FiniteAutomaton`: fix the endless loop when building an automaton from a regexp covering the upper bound of the alphabet, e.g. `new FiniteAutomaton(".")` (#336). The alphabet no longer contains a fake `-1` symbol
- Upgrade `dk.brics:automaton` from 1.11-8 to 1.13-1. The groupId changes (`dk.brics.automaton` -> `dk.brics`) and the module is now named `dk.brics.automaton`: `module-info.java` requires it under this name
- `FiniteAutomaton(regexp, min, max)`: `min` and `max` are now compared to the integers and no longer to the character codes, which are shifted by the characters reserved by the regexp syntax. For instance, `new FiniteAutomaton(".", 0, 100)` had no value from 94 to 100, so `regular` removed them wrongly
- `FiniteAutomaton.toDot()`: the labels only list the integers of [min,max]; the first symbol of a transition was not bounded and the characters reserved by the regexp syntax were written as `-1`
- `FiniteAutomaton`: the documentation states that the integers are in [0,65526] and not [0,65535], since the characters reserved by the regexp syntax cannot stand for an integer
- `multiCostRegular`: fix solutions wrongly removed after a look-ahead of the search, e.g. `IntDomainBest` in the default strategy of an optimization problem (#1163). The propagator did not detect that a world was cancelled without a backtrack, and filtered with the shortest and longest paths computed for another branch
- `costRegular` and `knapsack`: fix solutions wrongly removed after a look-ahead of the search, for the same reason (#1163). `costRegular` removed arcs of another branch and `knapsack` used the critical item of another branch
- `sum` and `scalar` compared to a constant, and the expressions compared to a constant (e.g. `x.eq(1)`), no longer add a variable for the constant to the model (#743)
- An implication (`impliedBy`, `ImpliedConstraint`) is named `IMPLIEDCONSTRAINT` instead of `REIFICATIONCONSTRAINT`, and the Javadoc of `ImpliedConstraint` and `PropReif` is fixed (#1087)
- Fix the reification and the negation of `arithm(x, op1, y, op2, c)` with `*` or `/`, e.g. `arithm(x, "*", y, "<", 2).reify()`: the boolean could be false while the relation held, because the intermediate variable of the decomposition was free under negation. Same fix for `arithm(x, op1, y, op2, z)` with `/` and three variables, e.g. `arithm(x, "/", y, "!=", z).reify()`. A division by zero makes the relation false, so its negation holds when the divisor is 0; `arithm(x, op, y, "/", 0)` is now a false constraint

#### Search & Strategies
- Fix `TimeUtils.convertInMilliseconds` (used by `limitTime(String)`), which silently misread durations such as "50ms" (50 minutes), "1.5m" or "0.5h" (#1271): the whole string is now checked, "ms" is accepted, and an `IllegalArgumentException` is thrown when the format is not respected (e.g. decimal minutes, "2min")
- Fix `findAllOptimalSolutions`, `streamOptimalSolutions` and `tableSampling`, which lost the stop criteria declared beforehand (e.g. `limitTime`) because they reset the solver between two phases. These criteria are now kept. `streamOptimalSolutions` also ignored its `stop` argument in the second phase. Add `Solver.getStopCriteria()`. Note that counters are reset with the solver, so a time limit applies to each phase
- Fix a wrong "no solution" with LCG, and an endless search without LCG, when an assignment ("=") or a removal ("!=") decision is made on a value that is not in the domain, e.g. with `IntDomainMiddle` (as for the MiniZinc annotation `indomain_middle`) on a domain with holes (#1210). Such a decision is now made on the closest value of the domain
- Fix a wrong "no solution" with LCG, and an endless search without LCG, when an assignment ("=") or a removal ("!=") decision is made on a value strictly inside a bounded domain, e.g. with `IntDomainMedian` (as for the MiniZinc annotation `indomain_median` on large domains) (#1279). Such a refutable decision is now applied as a split: "x = v" as "x <= v", refuted as "x > v", and "x != v" as "x > v", refuted as "x <= v". A decision on a bound, or a decision that is not refutable, is applied as is
- `ObjectiveStrategy`: fix the split point of the `DICHOTOMIC` policy, which was rounded down for both `MINIMIZE` and `MAXIMIZE` (#1252). It is now rounded towards the bound to improve, so that minimizing an objective and maximizing its opposite try mirrored cuts. This changes the cut tried when maximizing
- `ObjectiveStrategy`: add a `largerHalfFirst` parameter to try the larger half of the objective domain first, also available with `Search.objectiveStrategy(objective, largerHalfFirst)`
- `ObjectiveStrategy`: a decision that does not reduce the domain of the objective is not returned anymore
- **Breaking**: `ObjectiveStrategy` has a single constructor, `ObjectiveStrategy(objective, policy, fraction, largerHalfFirst)`. The `int[] coefs` parameter is replaced by a `double` fraction in [0, 1]: `[a, b]` becomes `b / (a + b)`
- `ParallelPortfolio`: fix an endless enumeration of the same solution on satisfaction problems. Workers now restart on each solution only when optimizing
- `ParallelPortfolio`: each model runs on its own thread, so that all the searches start at once, even with more models than processors (#1262). The threads are reused between calls to `solve()` and the models no longer take a lock to check whether they must stop (twice as many nodes per second with 8 models). An exception thrown by a reliable model is now thrown by `solve()`, and the cuts on the objective shared between models are thread-safe
- Fix `solve()` called again after a failure at the root, during the initial propagation or after a restart (e.g. because of the objective cut), which built an assignment violating the posted constraints: `InvalidSolutionException` with the checker, invalid solutions returned silently with `SettingsBuilder.prod()`, and wrong optima in `ParallelPortfolio` (#1281). The search is now terminated, so `solve()` keeps returning `false` until `reset()` is called

#### Lazy Clause Generation
- Performance: the watch lists of the SAT solver are stored in an array indexed by literal instead of a hash map, which speeds up unit propagation (about 6% more nodes per second on average on FlatZinc instances solved with LCG, same search tree)
- Faster lookup of the bound literals of an integer variable with lazy literals (`StrongBound`): a binary search on a sorted index replaces the walk of the chain from the lower bound, which was long on upper bound updates. The search is unchanged; about 10 % more nodes per second on some FlatZinc instances
- **Breaking**: remove the weak chaining of the bound literals (`WeakBound`), which did not link the bound literals of a variable with each other, and the `ILazyBound` interface. The `intVarLazyLitWithWeakBounds` setting (`SettingsBuilder.setIntVarLazyLitWithWeakBounds(boolean)`, `Settings.enableIntVarLazyLitWithWeakBounds()`, options `--intVarLazyLitWithWeakBounds`, `--sat.intVarLazyLitWithWeakBounds` and `-ivllwwb`) is removed. It was off by default, so the default behaviour is unchanged
- Fix an `UnsupportedOperationException` when a solution is found after a removal ("!=") decision, or a refuted assignment ("=") decision, on a bound of a bounded domain, e.g. with `FullyRandom`: the nogood excluding the solution asked for a "=" literal, which a bounded domain does not have. It now uses the equivalent bound literal
- Fix `NullPointerException`s raised depending on the order in which the classes `Reason` and `MiniSat` were first loaded: their static initializations depended on each other

#### Build, CI & Tooling
- Snapshot versions are no longer published on Maven Central
- Releases are made with a GitHub Action, and the website is deployed when a release tag is pushed

#### Documentation
- The user documentation and tutorials move from the website repository to `docs/` (imported by the website as a Hugo module), with tested Java and Python examples
- Add a developer guide (`docs/dev`), `AGENTS.md`, and refresh `CONTRIBUTING.md` and the pull request template
- Document `CostAutomaton` and `ICostAutomaton`, and the limits of the regexps of `FiniteAutomaton` (#305)

### Deprecated API (to be removed in next release):
- `Model.setSeed(long)`: declare the seed in the settings with `SettingsBuilder.setSeed(long)`
- `IntDomainMiddle(ToDoubleFunction, boolean)`: the function was ignored, use `IntDomainMiddle(boolean)`

### Other closed issues and pull requests:
See [milestone 6.0.3](https://github.com/chocoteam/choco-solver/milestone/44)

#### Contributors to this release:
- Charles Prud'homme <charles.prudhomme@imt-atlantique.fr>
- Arthur Godet <arth.godet@gmail.com>
- Jaehong Park <105151063+PHJ2000@users.noreply.github.com>


**Full Changelog**: https://github.com/chocoteam/choco-solver/compare/v6.0.2...v6.0.3

6.0.2 - 06 Oct 2026
---------------------

### Major features:
- Reduced integer overflows on large sum domain definition
- Fix declaring constraint for absolute constraint when the abs variable is already instantiated to 0
- No more constraints are posted within factories (instead when LCG is activated)

#### Constraints & LCG
- GlobalCardinality: add bounds-consistency (BC) and arc-consistency (AC) propagators, selectable with `model.globalCardinality(..., "BC"/"AC")`. BC is now the default, overridable with the `choco.gcc.consistency` system property
- Simplify some `arithm` constraints and manage bounded variables in bools-int channeling and count (#1246)
- Knapsack: fix `PropKnapsackKatriel01` (#1231), strengthen its forced propagation and document the propagator and its structures
- Fix `PropAbsolute` and `PropAbsoluteLight` (#1233)
- Fix `PropXneYHalfReif` (#1240) and `PropXinSHalfReif` on bounded variables (#1242)
- Fix overflows in `times` constraints (#1214) and when composing nested affine views
- Add a `post()` method to `Task` (#1235, #1237)
- Fix explanations of `int_value_precede_chain`
- CompactTable: improve iteration when domains are dense
- Cumulative: compute the tasks involved in the profile lazily when LCG is enabled
- MiniSat: circular watch scheme, and highest decision literal moved to position 1 in learned clauses
- Nogoods from restarts: add an alternative to the SAT-based recording, allowing minimization (see `NogoodBase`), with dedicated settings

#### Search & Strategies
- Fix `LastConflict` (#1219)
- Fix `ReversePropagationGuidedNeighborhood`
- Fix #1215 in `IResolutionHelper`
- Change the way weights are flushed in criterion-based variable selectors
- Settings: table substitution is disabled by default

#### Parsers
- XCSP3: fix #1202 and #1212, turn `lexChainLess` into `increasing` when possible
- Better management of `boolean` arguments in command-line settings
- MiniZinc: update Dockerfile and add a script to build the images required for the MiniZinc challenge

### Deprecated API (to be removed in next release):

### Other closed issues and pull requests:
See [milestone 6.0.2](https://github.com/chocoteam/choco-solver/milestone/43)

#### Contributors to this release:
- Charles Prud'homme <charles.prudhomme@imt-atlantique.fr>
- Jean-Guillaume Fages <jg.fages@cosling.com>
- Arthur Godet <arth.godet@gmail.com>
- adityaanikam <adityanikam9502@gmail.com>


**Full Changelog**: https://github.com/chocoteam/choco-solver/compare/v6.0.1...v6.0.2

6.0.1 - 21 May 2026
---------------------

### Major features:

#### Constraints
- Fix PropModXY in case of negative mod

#### Contributors to this release:
- Charles Prud'homme <charles.prudhomme@imt-atlantique.fr>
- Jean-Guillaume Fages <jg.fages@cosling.com>


**Full Changelog**: https://github.com/chocoteam/choco-solver/compare/v6.0.0...v6.0.1

6.0.0 - 05 May 2026
---------------------

### Major features:

#### Constraints & LCG
- Faster modulo constraints with bounded variables
- Fix modulo constraint with negative values
- Add `lcgExtractFromVariablesOnSolution` setting to control whether the solution-forbidding clause is built from variable assignments (true) or from the decision path (false, default)
- Add optimized implementations for the `element` constraint
- Improve filtering of signs of variables in PropDivXYZ
- Fix `SparseBitSet.prevClearBit(final int fromIndex)`

#### Build, CI & Tooling
- Migrate to Java 17 (`<release>17</release>`); Java 17 language features and APIs are now available
- Simplify Maven compiler configuration: remove multi-release JAR dual-compilation strategy (Java 8 + module-info at Java 9)
- Enforce minimum Java 17 and Maven 3.6.0 via `maven-enforcer-plugin`
- Upgrade ANTLR from 4.9.3 to 4.13.2; migrate grammars to standard `src/main/antlr4/` layout; generated parser sources are no longer committed to the repository
- Upgrade TestNG from 7.5.1 to 7.12.0
- Upgrade args4j from 2.33 to 2.37

### Deprecated API (to be removed in next release):

### Other closed issues and pull requests:
See [milestone 5.0.2](https://github.com/chocoteam/choco-solver/milestone/42)

#### Contributors to this release:
- [Charles Prud'homme](https://github.com/cprudhom) (@cprudhom)
- [Jean-Guillaume Fages](https://github.com/jgFages) (@jgFages)
- [Arthur Godet](https://github.com/ArthurGodet) (@ArthurGodet)


**Full Changelog**: https://github.com/chocoteam/choco-solver/compare/v5.0.1...v5.0.2

5.0.1 - 10 Apr 2026
---------------------

### Major features:

#### Constraints & LCG
- Add table reformulation for pow constraint when LCG is on
- Reduce runtime for building table reformulations by excluding the result variable from the tuple generation
- Fix integer overflow in PropDivXYZLight
- Fix bounded domains management with LCG in PropDivXYZ
- Faster modulo constraint with large domains
- Add arithm preprocessing
- Fix decreasing constraint

### Deprecated API (to be removed in next release):

### Other closed issues and pull requests:
See [milestone 5.0.1](https://github.com/chocoteam/choco-solver/milestone/41)

#### Contributors to this release:
- [Charles Prud'homme](https://github.com/cprudhom) (@cprudhom)
- [Jean-Guillaume Fages](https://github.com/jgFages) (@jgFages)

**Full Changelog**: https://github.com/chocoteam/choco-solver/compare/v5.0.0...v5.0.1

5.0.0 - 02 Feb 2026
---------------------

### Major features:

This set of commits delivers a major consolidation of Lazy Clause Generation, 
significant performance and memory improvements, 
more robust constraint handling, 
and a broad cleanup and modernization of the internal APIs and tooling.

#### Performance & Algorithms
- Significant performance improvements on:
- Core propagators (X+Y=Z, abs, div, sum, scalar, etc.)
- CompactTable (CT) and STR2+
- Memory management and estimation mechanisms
- Dynamic selection of table algorithms based on memory footprint
- Optimizations in MiniSat and SAT-related components (clause reduction, propagation, assertions)

#### Lazy Clause Generation (LCG)
- Major consolidation effort on LCG:
- Fixes for critical bugs (initialization, reification, lost propagations)
- New assertions and invariants
- Improved separation and handling of learnt clauses (failure vs prohibiting-solution)
- Extended LCG support for constraints such as abs, div, table, element
- Better interaction with:
    - Restart strategies
    - ParallelPortfolio
    - Explanation and Reason APIs

#### Constraints & Modeling
- Refactoring or improvement of many constraints:
- AllDifferent, AllDifferentExcept*
- Cumulative, DiffN, BinPacking, Element, Table
- Arithmetic constraints (abs, div, times, min/max)
- Smarter choice between decomposition and extension
- Improved expression recognition and handling (XCSP / Flatzinc)
#### Testing & Robustness
- Numerous test fixes and stabilizations
- Addition of new tests, especially for LCG and XCSP
- Timeout adjustments
- Cleanup of memory-intensive or unstable tests
#### XCSP / Flatzinc / Parsing
- Update of XCSP3 tools (v2.5)
- Improvements in parsing and expression handling
- Better support for:
  - Negative values
  - Constants
  - Variable groups and restarts
- Competition-oriented adjustments for XCSP and Flatzinc
#### Search & Strategies
- Enhancements to:
  - RoundRobin strategies
  - Dom/Wdeg and ConflictHistorySearch
  - MetaStrategy framework
- New parameters and more robust default behaviors
- Simplification and clarification of search-related APIs
#### Refactoring & API Evolution
- Large-scale code cleanup:
  - Removal of obsolete classes
  - Simplification of core APIs (IntVar, Decision, Reason)
- Improved and updated Javadoc
- Clearer separation of responsibilities between Solver, MiniSat, and learning components
#### Build, CI & Tooling
- Updates to Maven configuration, Docker, and Makefiles
- CI workflow adjustments (tests, snapshots, releases)
- Preparation of intermediate and beta releases



### Deprecated API (to be removed in next release):

### Other closed issues and pull requests:
See [milestone 5.0.0-beta.2](https://github.com/chocoteam/choco-solver/milestone/40)

- Performance improvement in PropXPlusYEqZ and PropAbsolute
- Fix bug in ConflictOrderingSearch (monitor not plugged)
- Performance improvement for LastConflict, ConflictOrderingSearch and StrategySequencer.
- Fix bug : regular constraints parsed from XCSP now support negative values
- Fix bug : Unexpected behavior when using Task with scalar (#1114)
- Replace Cumulative implementation by state-of-the-art implementation of TimeTabling and OverloadChecking
- Fix bug : IntVar no longer extends Iterable to avoid errors in nested loops
- Fix bug : Fix iterator issue when using ISet, especially within graph variables (#1174 and #1175)

#### Contributors to this release:
- [Charles Prud'homme](https://github.com/cprudhom) (@cprudhom)
- [Jean-Guillaume Fages](https://github.com/jgFages) (@jgFages)
- [Arthur Godet](https://github.com/ArthurGodet) (@ArthurGodet)
- [Sulian Le Bozec Chiffoleau](https://github.com/SulianLBC) (@SulianLBC)


**Full Changelog**: https://github.com/chocoteam/choco-solver/compare/v5.0.0-beta.1...v5.0.0-beta.2

5.0.0-beta.1 - 17 Feb 2025
--------------------------

### Major features:

This version introduces CP-SAT in Choco-solver which 
replaces the previous explanation framework.
The Lazy Clause Generation (LCG) is a technique that allows the solver to generate clauses during search.
The current implementation is inspired by Chuffed 
and "Lazy Clause Generation Reengineered" - Feydy, T., Stuckey, P.J. (2009).
This new version has necessitated a rather intrusive revision of the way propagators filter.                                         

By default, LCG is not enabled. The following code shows how to enable it:
```java
Model model = new Model(SettingsBuilder.init().setLCG(true));
```

At this stage, this is a [beta version](https://github.com/orgs/chocoteam/projects/1).
First, only integer and boolean variables are supported. 
Second, some constraints are explained with dedicated functions and 
others are decomposed into explained ones.
More importantly, others are neither explained nor decomposed (for the moment). 
In the latter case, an exception is raised to inform the user of the situation. 


### Other closed issues and pull requests:
See [milestone 5.0.0](https://github.com/chocoteam/choco-solver/milestone/40)

#### Contributors to this release:
- [Charles Prud'homme](https://github.com/cprudhom) (@cprudhom)

**Full Changelog**: https://github.com/chocoteam/choco-solver/compare/v4.10.18...v5.0.0-beta.1

4.10.18 - 27 Jan 2025
---------------------

### Major features:
- Fix unexpected behaviour when using `neg()` intvar in arithm #1115
- Fix bin packing initial propagation (#1113)
- Fixed an error in `increasing` constraint documentation and updated `decreasing` constraint documentation (#1103)
- 
### Deprecated API (to be removed in next release):

**Full Changelog**: https://github.com/chocoteam/choco-solver/compare/v4.10.17...v4.10.18

4.10.17 - 23 Sep 2024
-------------------

### Hotfix
- Fix bug in `PropHybridTable` (#1102)

**Full Changelog**: https://github.com/chocoteam/choco-solver/compare/v4.10.16...v4.10.17

4.10.16 - 12 Sep 2024
-------------------

### Hotfix
- Fix bug in `IntAffineView` (#1101)

**Full Changelog**: https://github.com/chocoteam/choco-solver/compare/v4.10.15...v4.10.16

4.10.15 - 09 Sep 2024
-------------------

### Major features:

- Add `PickOnDom` and variants (see `Search.pickOnDom`)       
- Enhance MiniZinc output
- Revamp scripts to solver flatzinc files
- Fix bugs (see closed issues)

### Deprecated API (to be removed in next release):

### Other closed issues and pull requests:
See [milestone 4.10.15](https://github.com/chocoteam/choco-solver/milestone/39)

#### Contributors to this release:
- [Arthur Godet](https://github.com/ArthurGodet) (@ArthurGodet) 
- [Paul King](https://github.com/paulk-asert) (@paulk-asert)
- [Zhang Yang](https://github.com/zy-nesime) (@zy-nesime)
- [Charles Prud'homme](https://github.com/cprudhom) (@cprudhom)
                                                                         

**Full Changelog**: https://github.com/chocoteam/choco-solver/compare/v4.10.14...v4.10.15

4.10.14 - 02 Nov 2023
---------------------

### Major features:
- NEW: `solver..showRestarts();` to display the number of restarts during the search. 
- NEW: hybrid table constraints (see `model.table(...)`)
- NEW: partial assignement generator for COP (see `Search.generatePartialAssignment()`)
- NEW: Add Blackbox configuration (#1058)
- Revamp views (#564)
- Improve `pow(base, exponent, result)`
- Remove `BitsetArrayIntVarImpl` now managed in `BitSetIntVarImpl`

### Deprecated API (to be removed in next release):

### Other closed issues and pull requests:
See [milestone 4.10.14](https://github.com/chocoteam/choco-solver/milestone/38)

#### Contributors to this release:
- [Jean-Guillaume Fages](https://github.com/jgFages) (@jgFages)
- [Arthur Godet](https://github.com/ArthurGodet) (@ArthurGodet) 
- [Fabien Hermenier](https://github.com/fhermeni) (@fhermeni)
- [Charles Prud'homme](https://github.com/cprudhom) (@cprudhom)

**Full Changelog**: https://github.com/chocoteam/choco-solver/compare/v4.10.13...v4.10.14
    
4.10.13 - 05 Jun 2023
---------------------

### Major features: 
Mainly bug fixes and improvements of Pareto front performances.

### Deprecated API (to be removed in next release):

### Other closed issues and pull requests:
See [milestone 4.10.13](https://github.com/chocoteam/choco-solver/milestone/xx)

#### Contributors to this release:
- [Charles Prud'homme](https://github.com/cprudhom) (@cprudhom)
- [Jani Simomaa](https://github.com/jsimomaa) (@jsimomaa)
    
4.10.12 - 06 Mar 2023
-------------------

### Major features:
- Fix bug #1006, #1011 and #1014

### Deprecated API (to be removed in next release):

### Other closed issues and pull requests:
See [milestone 4.10.12](https://github.com/chocoteam/choco-solver/milestone/xx)

#### Contributors to this release:
- [Dimitri Justeau-Allaire](https://github.com/dimitri-justeau) (@dimitri-justeau)
- [Charles Prud'homme](https://github.com/cprudhom) (@cprudhom)
    
4.10.11 - 07 Feb 2023
---------------------

### Major features:
- Correcting the lack of filtering in `PropIncreasing`
- Change the SetType for the undirected graph stored in DiffN for efficiency reason
- `SparseBitSet` for a backtrackable bitset with mostly 0s (#935)
- Change the way restarting works: not a `Move` anymore, directly included in `Solver` (#950)
- Simplification of objective manager (#949)
- Calling `getValue()` on an uninstantiated variable throws an IllegalStateException (#957)
- Change the MiniZinc complementary search to a FirstFail (instead of DomOverWDeg) (#958)
- Reduce object creation during solving (#985)
- Reduce object creation during propagation (#969)
- Reduce memory footprint of `Model` (#964)
- Add `model.getEstimatedMemory()` method
- Add `Model` analysis (#939)
- Add log file as RegParser option (for parsers)
- creation of PropPower propagators with exponent as int

### Deprecated API (to be removed in next release):
From `Solver`:
- `Propagate getPropagate()`
- `void setPropagate(Propagate p)`
- `Closeable outputSearchTreeToCPProfiler(boolean domain)`

Others:
- `Propagate` class
- `IntEventType`: `int combine(IntEventType... evts)`

### Other closed issues and pull requests:
See [milestone 4.10.11](https://github.com/chocoteam/choco-solver/milestone/xx)

#### Contributors to this release:
- [Jean-Guillaume Fages](https://github.com/jgFages) (@jgFages)
- [Arthur Godet](https://github.com/ArthurGodet) (@ArthurGodet) 
- [Fabien Hermenier](https://github.com/fhermeni) (@fhermeni)
- [Charles Prud'homme](https://github.com/cprudhom) (@cprudhom)
        
4.10.10 - 11 Oct 2022
---------------------

### Major features:
- Fix performance issue of ViewDeltaMonitor
- Fix lack of filtering in STR2+ when domain is bounded
- Fix issue relative to `OR` and `AND` in `LogOp`
- Add missing checks in OneWordS32BitSet and OneWordS64BitSet + update constructors
- Add new API to VariableUtils
- Add CITATION.cff
- Update paper.md

### Deprecated API (to be removed in next release):

### Other closed issues and pull requests:
See [milestone 4.10.10](https://github.com/chocoteam/choco-solver/milestone/xx)

#### Contributors to this release:
- [Jean-Guillaume Fages](https://github.com/jgFages) (@jgFages)
- [Charles Prud'homme](https://github.com/cprudhom) (@cprudhom)
- [Mehmet Hakan Satman](https://github.com/jbytecode) (@jbytecode)
      
4.10.9 - 22 Aug 2022
--------------------

### Major features:
- It is now possible to declare hints to help the search finding a first solution. See `solver.addHint(var, val)`.
- Add `Solver.tableSampling` resolution policy which returns a stream of `Solution` randomly sampled.
- Add `increasing` and `decreasing` constraints
- Add `costFlow` constraint, which is composed of scalar products and a MinCostMaxFlow propagator
- Revamp `pow` constraint
- Add threshold for `element` with array of variables signature
- Add a propagator for 0/1-knapsack (thanks to @PoltyPoltou)
- Remove `CPProfiler` since the project is not active anymore.
- Make possible to deal with large domains for some constraints (#894)
- Add a `LinearProgram` class to deal with linear program (!) and a two-phase Simplex (not connected yet)
- Fix bug related to delta in boolean views
- Improvements relative to reified propagators
- Change signature of AtLeastNValues
- Record time to best in `Measures(IMeasures measures)` constructor
 
####  Change the way propagators are stored in variables to ease swapping (#889)
Each variable is in charge of scheduling its propagators. 
This impacts the way propagators are stored in a variable. 
Consequently, the `getPropagators()` and `getPropagator(int)` methods are deprecated, `streamPropagators()` replaces them. 
Unless otherwise stated, a propagator that can be entailed is automatically swapped in its variables' internal structure.

#### SetVar
- Extend some black-box strategies to `SetVar`
- Add `union(SetVar unionSet, SetVar indices, SetVar[] sets)` constraint
- Add free strategy for SetVar (RegParser and ParallelPortfolio)
- Fix `SetVar#getDomainSize`
- Add `SetDomainMax`
- Add 'setLe' and 'setLt' constraint (as a decomposition) in `ISetConstraintFactory`

#### Flatzinc, XCSP3 and MPS
- Change default search of Flatzinc
- Increase interval for Flatzinc unbounded intvar
- Remove default ANSI in parsers
- Update FZN grammar to deal with 'set of int'
- Flatzinc: deal with warm_start
- Add ignored search annotation warning in FGoal
- Update XCSPParser + add `model.amongDec`

### JAR Files
Since 4.10.9, a new jar file is available for download. 
This is a lighter version of the one with dependencies, 
namely `choco-parsers-light-VERSION.jar`.
The following dependencies have been excluded from this archive:
- `org.apache.pdfbox:pdfbox`
- `org.apache.fontbox:fontbox`
- `com.ibm.icu:icu4j`

This results in 82% smaller archive.
Note that the non-alleged versions are still available for download.

### Deprecated API (to be removed in next release):
- `IOutputFactory.outputSearchTreeToCPProfiler(boolean domain)`

### Other closed issues and pull requests:
See [milestone 4.10.9](https://github.com/chocoteam/choco-solver/milestone/xx)

#### Contributors to this release:
- [Mathieu Vavrille](https://github.com/MathieuVavrille) (@MathieuVavrille)
- [Nicolas Pierre](https://github.com/PoltyPoltou) (@PoltyPoltou)
- [Charles Prud'homme](https://github.com/cprudhom) (@cprudhom)
- [Jean-Guillaume Fages](https://github.com/jgFages) (@jgFages)
- [Arthur Godet](https://github.com/ArthurGodet) (@ArthurGodet)
    
4.10.8 - 07 Jan 2022
--------------------

### Major features:
- Propagation is now observable, `solver.observePropagation(PropagationObserver)`. 
Consequently, it is now possible to profil the propagation by calling `solver.profilePropagation()`. 
See Javadoc for details and usages (#832).
- Release 4.10.7 introduces a bug related to delta monitors, which is now fixed (#837).
- Add new black-box strategy: failure based variable ordering heuristics (@lihb905)
- Add `model.streamVars()` and `model.streamCstrs()`
- Bounded domains checking for table constraints
- Change complementary search in FlatZincParser
- Bump XCSP3
### Deprecated API (to be removed in next release):

### Other closed issues and pull requests:
See [milestone 4.10.8](https://github.com/chocoteam/choco-solver/milestone/xx)

#### Contributors to this release:
- [Jean-Guillaume Fages](https://github.com/jgFages) (@jgFages)
- [Fabien Hermenier](https://github.com/fhermeni) (@fhermeni)
- [Hongbo Li](https://github.com/lihb905) (@lihb905)
- [Charles Prud'homme](https://github.com/cprudhom) (@cprudhom)

4.10.7 - 11 Oct 2021
--------------------

### Major features:
- Simplify the way deltamonitors work. There is no need to `freeze` and `unfreeze` 
them before calling `forEach...` methods. But, a call to `forEach...` consumes all values stored.
- Fix a bug related to incremental propagators, views and missing events.
- STR2+ now deals with STAR tuples. Can be used when CT+ is not efficient (mainly due to very large domain size)
- Resetting cutoff strategies now possible
- Change restart behavior to reset cutoff on solutions (can be disabled though, calling `solver.setRestarts(..)` API).
- Display occurrences of variable types and occurrences of propagator types
- Now `IntDomainBest` offers API to break ties (see `Search.ValH.BLAST` for an example).
- Add `solver.defaultSolution()` which creates lazily a solution recording everything, plugs it and returns it. 
This is helpful when a Solution object is required in many places. 
- Modification of the management of expressions in order to reduce the number of created variables (WIP).
- Add `IntVar.stream()` that streams a variable's values (in increasing order)
- Add `Search.ValH.BMIN` and `Search.ValH.BLAST`
- Add DIMACS CNF parser (`org.chocosolver.parser.mps.ChocoDIMACS`)
- Add Logger (`solver.log()`) to trace from Model/Solver.
- Change some default settings
- Revamp `Settings`, now is defined as a factory pattern + add `Settings.dev()` and `Settings.prod()` profiles.
- Make *half reification* possible. Seed `c.implies(b)` or `c.impliedBy(b)` 
  where `c` is a Constraint and `b` a BoolVar.
- Update MiniZinc constraints definition + flatzinc files (for testing).
- Update `choco.msc` (for MiniZinc IDE) + `./minizinc/README.md`   
- Add `Argmax` and `Argmin` constraints
- Add `IfThenElse` as a decomposed constraint
- Improvement of `solver.findParetoFront()`

### Deprecated API (to be removed in next release):


### Other closed issues and pull requests:
See [milestone 4.10.7](https://github.com/chocoteam/choco-solver/milestone/xx)

#### Contributors to this release:
- [Dimitri Justeau-Allaire](https://github.com/dimitri-justeau) (@dimitri-justeau)
- [Jean-Guillaume Fages](https://github.com/jgFages) (@jgFages)
- [Charles Prud'homme](https://github.com/cprudhom) (@cprudhom) 
- [Charles Vernerey](https://github.com/ChaVer) (@chaver)

4.10.6 - 11 Dec 2020
--------------------             

### Major features:
- Add new resolution helper in `Solver`, namely `findOptimalSolutionWithBounds`. See Javadoc for details and usages.
- `ParallelPortfolio` now allows to add *unreliable* models, that is models whose resolution is deliberately made incomplete. 
These models should not stop the parallel resolution process when they no longer find a solution. 
Only complete models can inform the portfolio that they have proven the full exploration of the search space. 
- Add `org.chocosolver.util.tools.PreProcessing` class, and a first preprocessing rule: equalities detection
- Upgrade ibex integration to support ibex-java [v1.2.0](https://github.com/ibex-team/ibex-java/releases/tag/1.2.0). 
Fixes for issues #653 and #740. 
- Add QuickXPlain algorithm to find the Minimum Conflicting Set (see issue #509)
- Update XCSP3 parser.
- Fix `InDomainMedian` when domain size is even
- Add new way to watch solving: `solver.verboseSolving()`
- Deal with annotations for some Flatzinc constraints (allDifferent and inverse)
- Add `MultiArmedBandit` strategy sequencer


### Deprecated API (to be removed in next release):

### Other closed issues and pull requests:
See [milestone 4.10.6](https://github.com/chocoteam/choco-solver/milestone/30)

#### Contributors to this release:
- [Charles Prud'homme](https://github.com/cprudhom) (@cprudhom)
- [João Pedro Schmitt](https://github.com/schmittjoaopedro) (@schmittjoaopedro) 

4.10.5 - 02 Oct 2020
-------------------

### Major features:
- add `IN` arithmetic int expression.
 
### Deprecated API (to be removed in next release):
- `Settings.enableACOnTernarySum()` removed
- `Settings.setEnableACOnTernarySum(boolean)` removed

### Other closed issues and pull requests:
See [milestone 4.10.5](https://github.com/chocoteam/choco-solver/milestone/29) 

#### Contributors to this release:
- [Guillaume Le Louët](https://github.com/glelouet) (@glelouet)
- [Charles Prud'homme](https://github.com/cprudhom) (@cprudhom)
- [João Pedro Schmitt](https://github.com/schmittjoaopedro) (@schmittjoaopedro) 

4.10.4 - 08 Sep 2020
--------------------

### Major features:
- Change search strategies in ParallelPortfolio
- Make "CT+" available to binary table constraint
- Update [Dockerfile](https://github.com/chocoteam/choco-solver/blob/master/parsers/src/main/minizinc/docker/Dockerfile_Choco.dms), now automatically released in [hub.docker.com](https://hub.docker.com/repository/docker/chocoteam/choco-solver-mzn)
- Migrate to ANTLR 4.8-1
- Support nested `seq_search` in FlatZinc file
- Add missing operations in `model.unpost(c)`
- Add new constraint, named `conditional`, that posts constraints on condition
- Merge `cutoffseq` in `solver`
- Merge `pf4cs` in `parsers`
- Remove `geost` from `parsers`

### Deprecated API (to be removed in next release):

### Other closed issues and pull requests:
\#692, #698, #700, #702, #703, #704, #705

#### Contributors to this release:
- [Dimitri Justeau-Allaire](https://github.com/dimitri-justeau) (@dimitri-justeau)
- [João Pedro Schmitt](https://github.com/schmittjoaopedro) (@schmittjoaopedro)
- [Charles Prud'homme](https://github.com/cprudhom) (@cprudhom) 

4.10.3 - 03 Jul 2020
--------------------
Multi-modules and JPMS-ready.

### Major features:
- Move `cutoffseq`, `choco-sat`, `choco-solver`, `pf4cs`, `choco-parsers` and `samples` projects into a (maven) multi-modules project, JPMS-ready 
#### Additions
- Add Conflict History Search (["Conflict history based search for constraint satisfaction problem." Habetand Terrioux,SAC 19](https://dblp.org/rec/conf/sac/HabetT19) (#676)
- Add dom/wdeg with refinement (["Refining Constraint Weighting." Wattez et al. ICTAI 2019.](https://dblp.org/rec/conf/ictai/WattezLPT19))
- Default AC algorithm for `AllDifferent` is now from IJCAI-18 "A Fast Algorithm for Generalized Arc Consistency of the Alldifferent Constraint", Zhang et al. (#644)
- Add a pure java alternative to Ibex (#666)
- LNS can now be defined with a solution as bootstrap.
- Add simplify API for current Solver operations (#659)
- Simplify code for the nValues constraint (using a watching/witnessing reasoning) (#674)
- Replace former Bin Packing propagators by Paul Shaw propagator (#671)
- Improving PropDiffN performance (#663)
- Add nogood stealing for `ParallelPortfolio` (#669)
- Adding of new constructors for Task objects (#662)
#### Removals
- Remove JSON writer/parser (which was actually partially supported and not maintained) (#664)

### Deprecated API (to be removed in next release):
- `Task(IntVar s, IntVar d, IntVar e, boolean declareMonitor)`
- `AbstractProblem.readArgs(String... args)`


### Other closed issues and pull requests:
\#617, #633, #637, #639, #645, #646, #647, #648, #658, #665, #667, #678, #682, #686, #689, #691

4.10.2 - 14 Oct 2019
-------------------

### Major features:
- fix issues relative to propagation 
- change constraints' status checking
- change stop conditions in `ExplanationForSignedClause`
- add stable module name

### Closed issues and pull requests:
\#618
    
    
4.10.1 - 26 Jun 2019
-------------------

### Major features:
- LNS on other variables (e.g. SetVarLNS)
- Continuous integration fixed
- `IntDomainMiddle` now allows an external definition of what middle is, thanks to `ToDoubleFunction<IntVar>`

### Deprecated API (to be removed in next release):

### Closed issues and pull requests:
\#538, #600, #611, #612, #613, #614, #615, #617, #619, #627, #630

4.10.0 - 12 Dec 2018
-------------------

This release comes with several major modifications.
The most important one is related to explanations.
The previous framework is replaced by a new one based on "A Proof-Producing CSP Solver", M.Vesler and O.Strichman, AAI'10.

See [notebooks](https://github.com/chocoteam/notebooks) for an example of use.

### Major features:

- Update statistic dashboard (see `solver.showDashboard()`)
- Fix `Settings.load` on missing property
- Fix issue in `Cumulative` simplified API
- Add additional views `model.intEqView(x,c)`, `model.intNeView(x,c)`, `model.intLeView(x,c)` and `model.intGeView(x,c)` 
- Detect when the same views is created twice on the same pair <variable, value?>
- Revamp the way LNS' neighbor is declared (simplication)
- Add `AbstractStrategy.remove()` method to remove a declared strategy and its dependencies
- Add new strategies to `Search`
- Add new decomposition to `IDecompositionFactory`
- Improve initialization of CT+ and CT*
- Improve `IntVar#isInstantiatedTo(int)`

### Deprecated API (to be removed in next release):

- `INeighbor` interface is deprecated and replaced by `Neighbor` abstract class
- `INeighborFactory#explanationBased(IntVar...)` is deprecated, no replacement.
- `ILearnFactory#setCBJLearning(boolean,boolean)` and `ILearnFactory#setDBTLearning(boolean,boolean)` are deprecated, see `ILearnFactory#setLearningSignedClauses()` instead

### Closed issues and pull requests:
\#604, #605, #606

4.0.9 - 30 Oct 2018
-------------------

Minor release

### Major features:

- Offer possibility to store and load `Settings` from a property file.
- Add API for `cumulative` when only starts are variable
- Add decomposition of cumulative: `model.cumulativeTimeDecomp(...)`
- Logical expression XOR manages more than 2 variables
- Add new API to IOutputFactory (to Gephi and to Graphviz)
- Add constraint network output (to gexf format), see `solver.constraintNetworkToGephi(file)`
- add `ParallelPortfolio.streamSolutions` (#579)

### Deprecated API (to be removed in next release):

### Closed issues and pull requests:
\#596, #600, #601, #602


4.0.8 - 23 Jul 2018
-------------------

Update DefaultSettings with right version

4.0.7 - 19 Jul 2018
-------------------

**JAR file names have changed**:  
- the suffix 'with-dependencies' disappears,
- the suffix '-no-dep' (for no dependencies) appears.

This should intends to clarify the selection for new comers.

Add a PayPal button for donations.

Move to Ibex-2.6.5.

### Major features:

- Revamp `Settings`: no default method anymore, add setters. A concrete class `DefaultSettings` provides
the default behavior.
- `IViewFactory.intScaleView` now manages negative constants,
- `IViewFactory.intAffineView` is now available
- add new constraint for mixed linear equation (over real/int variables and double/int coefficients)
- Dow/WDeg now manages variables in a bipartite set (instantiated variables are swaped)
- Assert that a propagator that is passive is not allowed to filter anymore
- An exception is thrown when a sum (or scalar) constraint is candidate for integer over/underflow (an alternative should be provided later)
- `BoolVar` now handles modifications in different way (may impact performances)
- Propagation engine has changed: no alternative to seven-queue one anymore + simplification of code (may impact performances)
- add new relation expression `ift(e1,e2)`

### Deprecated API (to be removed in next release):
-  `Model.set(Settings)` is deprecated. Now settings are declared in the `Model` constructor.
- `Settings.debugPropagation()` is deprecated. There is no alternative.


### Closed issues and pull requests:
\#527, #564, #569, #576, #578, #581, #586

4.0.6 - 23 Nov 2017
-------------------

Move to Ibex-2.6.3.

### Major features:
- Ibex instance is no longer static, that offers better stability and reduce
memory consumption when adding/removing functions. Reification no longer managed by Choco but 
delegated to Ibex. 
- `Search.realVarSearch(...)` offers possibility to define minimal range size, known as `epsilon`
- `Search.ibexSolving(model)` let Ibex iterates over solutions **once all integer variables are instantiated**
- add detection of min/max sub-cases
- add simple dashboard in Swing to show resolution statistics, see `solver.showDashboard()`

### Deprecated API (to be removed in next release):
- `IntEqRealConstraint` will be removed in next release, Ibex managed this concept (int to real)
- `Model.getIbex()` should not be used. A `IbexHandler` manages Ibex instances (one per model).

### Closed issues and pull requests:
\#558, #561, #565, #566, #568, #570

4.0.5 - 28 Sep 2017
-------------------

The current release was submitted to [MiniZinc Challenge 2017](http://www.minizinc.org/challenge2017/results2017.html) 
and at [XCSP3 Competition 2017](http://www.cril.univ-artois.fr/XCSP17/) and won medals.

[choco-parsers](https://github.com/chocoteam/choco-parsers) provides utility to export a `Model` to JSON format
and or import JSON data into a `Model`.

### Major features:
- Compact-Table now deals with short tuples (#531)
- Checking if a created constraint is free (neither posted or reified) is now possible with `Settings.checkDeclaredConstraints()`
- Improvements on BoolVarImpl and BoolNotView.
- Remove code deprecated in last release.
- Fix error in Views.
- Add scalar detection in `BiReExpression`
- fix errors in Impact-based Search
- update Search.intVarSearch() + Search.defaultSearch(Model)
- update ParallelPortfolio default strategies

### Deprecated API (to be removed in next release):

### Closed issues and pull requests:
- fix bug in `PropNogoods` when dealing with negative values (impact `solver..setNoGoodRecordingFromRestarts()` and `solver..setNoGoodRecordingFromSolutions(...)`)
- fix bug in `model.sum(...)` and `model.scalar(...)` when dealing with arity greater than 100 and all operators except `=`
- fix bug in `model.table(...)` with binary scope and universal value  
- fix bug related to Ibex and GC.

\#531 ,#545, #546.

4.0.4 - 28 Apr 2017
-------------------

### Major features:
- add logical operator to expression (#520). Now it is possible, f-ex., to declare expression like:
```x.eq(y.add(1)).or(x.eq(y).and(x.eq(1)))```
- add new API to `Solver` to print features in a single line
- enable ignoring passivate propagators when iterating over propagators of a modified variable (false by default; see Settings)

### Deprecated API (to be removed in next release):
- `IPropagationEngine.fails(c,v,m)` is replaced by `Solver.throwsException(c,v,m)` (#524)
- `IPropagationEngine.getContradictionException()` is replaced by `Solver.getContradictionException()` (#524)
- `MathUtils.bounds(values)` is replaced by a call to `MathUtils.min(values)` and `MathUtils.max(values)`

### Remove dead code:
- SparseSet
- IFeatures, Features, IAttribute and Attribute

### Closed issues and pull requests:

\#516, #517, #518, #519, #520, #521, #524.


4.0.3 - 31 Mar 2017
-------------------

### Major features:
- `arithm(IntVar,String,IntVar,String,int)` and `arithm(IntVar,String,IntVar,String,IntVar)` manage '*' and '/'
- add new APIs to `ArrayUtils`
- fix error in `PropBoolMin` and `PropBoolMax`

### Deprecated API:

### Closed issues and pull requests:

\#500, #502, #507, #510, #512, #514, #515.


4.0.2 - 20 Jan 2017
-------------------

### Major features:
  - restrict calls to `Solver.setEngine(...)` when propagation started. See javadoc for details.
  - remove global constructive disjunction, only local constructive disjunction is allowed.
  - add `Solution.restore()` to restore a solution (#354).
  - deep reset of `Solver` (#490, #491)
    
### Deprecated API:
  - `Solver.getState()` (#485)
  - `Measures.IN_SEC` (related to #486)
  - `Settings.outputWithANSIColors`, `IOutputFactory.ANSI_*`
  - `IMoveFactory.setLubyRestart(int, int, ICounter, int)`

### Closed issues and pull requests: 

\#468, #479, #480, #481, #484, #487, #488, #489, #492, #493, #494, #495, #496, #497, #499.

4.0.1 - 16 Dec 2016
-------------------


4.0.0 - 13 Sep 2016
-------------------
