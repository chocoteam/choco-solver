/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.search.loop.learn;

import gnu.trove.list.array.TIntArrayList;
import org.chocosolver.sat.ArrayClause;
import org.chocosolver.sat.Clause;
import org.chocosolver.sat.MiniSat;
import org.chocosolver.solver.Cause;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.exception.ContradictionException;
import org.chocosolver.solver.exception.SolverException;
import org.chocosolver.solver.search.strategy.assignments.DecisionOperatorFactory;
import org.chocosolver.solver.search.strategy.decision.DecisionPath;
import org.chocosolver.solver.search.strategy.decision.IntDecision;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.util.tools.VariableUtils;

import java.util.Arrays;
import java.util.Comparator;

/**
 * This class aims at defining a lazy clause generation algorithm as a {@link Learn} object.
 * <br/>
 * It is based on :
 * Feydy, T., Stuckey, P.J. (2009). "Lazy Clause Generation Reengineered".
 * In: Gent, I.P. (eds) Principles and Practice of Constraint Programming - CP 2009.
 * CP 2009. Lecture Notes in Computer Science, vol 5732. Springer, Berlin, Heidelberg.
 * <a href="https://doi.org/10.1007/978-3-642-04244-7_29">DOI</a>.
 *
 * @author Charles Prud'homme
 * @since 08/11/2023
 */
public class LazyClauseGeneration implements Learn {
    public static boolean VERBOSE = false;

    private static final String ON_FAILURE = "On SAT failure,";
    private static final String ON_SOLUTION = "On solution,";
    /**
     * The solver that is watched
     */
    private final Solver mSolver;
    /**
     * The SAT solver that is used to learn clauses
     */
    private final MiniSat mSat;
    /**
     * The maximum number of learnt clauses
     */
    private final int max_learnts;
    /**
     * Maintains the number of solutions found, required for {@link Learn#record()}.
     */
    private long nbSolutions = 0;
    /**
     * Maintains the number of restarts, required for {@link Learn#forget()}.
     */
    private long nbRestarts = 0;
    /**
     * Indicates whether the current clause comes from on a solution (or on a failure).
     */
    private boolean onSolution;
    private final boolean isSortLitsOnSolution;
    private long nextReductionCall;
    private final long reduceBase;
    private final long reduceFactor;
    private int reductions = 0;
    private final boolean extractFromVariablesOnSolution;
    /**
     * A temporary storage for learnt clauses.
     */
    private final SortableIntArrayList learnt_clause;
    /**
     * In satisfaction, the clause excluding the last solution has been analyzed but not added yet:
     * if a restart follows the solution, it is added at the root node by {@link #onRestart()}.
     */
    private boolean pendingSolution;
    /**
     * In satisfaction, a solution was found at the root node, with no decision: there is no other solution.
     */
    private boolean rootSolution;
    /**
     * Unit clauses learnt from solutions. They are assigned at the root level, which a restart undoes:
     * {@link #onRestart()} assigns them again.
     */
    private final TIntArrayList solutionUnits = new TIntArrayList();

    public LazyClauseGeneration(Solver solver, MiniSat sat) {
        this.mSolver = solver;
        this.mSat = sat;
        this.isSortLitsOnSolution = mSolver.getModel().getSettings().sortLitsOnSolution();
        this.learnt_clause = new SortableIntArrayList(isSortLitsOnSolution);
        this.max_learnts = mSolver.getModel().getSettings().getNbMaxLearntClauses();
        this.reduceBase = solver.getModel().getSettings().getReduceLearntClausesBase();
        this.reduceFactor = solver.getModel().getSettings().getReduceLearntClausesFactor();
        this.nextReductionCall = reduceBase;
        this.extractFromVariablesOnSolution = solver.getModel().getSettings().lcgExtractFromVariablesOnSolution();
    }

    @Override
    public void init() {
        // the counters of the solver are set to 0 when it is reset, before a new initial propagation
        nbSolutions = mSolver.getSolutionCount();
        nbRestarts = mSolver.getRestartCount();
        pendingSolution = false;
        rootSolution = false;
        solutionUnits.resetQuick();
        mSat.setRootLevel();
    }

    @Override
    public boolean record() {
        if (nbSolutions == mSolver.getSolutionCount()) {
            onFailure();
        } else {
            nbSolutions++;
            onSolution();
        }
        return true;
    }

    @Override
    public void forget() {
        // required because MoveBinaryDFS add a useless decision level on refutation
        if (mSat.nLearnts() >= max_learnts || mSolver.getFailCount() > nextReductionCall) {
            mSat.doReduceDB();
            nextReductionCall += reduceBase + reduceFactor * (++reductions);
        }
        if (nbRestarts == mSolver.getRestartCount()) {
            mSolver.cancelTrail();
            mSolver.getDecisionPath().synchronize(true, learnt_clause.size() > 1);
            if (!learnt_clause.isEmpty()) {
                if (onSolution && isSortLitsOnSolution) {
                    learnt_clause.quicksort(1, learnt_clause.size() - 1);
                }
                if (onSolution && learnt_clause.size() == 1) {
                    solutionUnits.add(learnt_clause.getQuick(0));
                }
                mSat.addLearnt(learnt_clause, onSolution);
            }
            pendingSolution = false;
        } else {
            nbRestarts = mSolver.getRestartCount();
        }
    }

    private void onFailure() {
        ContradictionException cex = mSolver.getContradictionException();
        int backtrack_level = analyze(cex, ON_FAILURE);
        onSolution = false; // to indicate that we are learning on a failure, for #forget()
        int upto = mSolver.getEnvironment().getWorldIndex() - backtrack_level;
        if (upto > 1) {
            mSolver.getMeasures().incBackjumpCount();
        }
        mSolver.setJumpTo(upto);
    }

    private void onSolution() {
        assert mSat.confl == MiniSat.C_Undef;
        if (!mSolver.getObjectiveManager().isOptimization()) {
            learnt_clause.resetQuick();
            onSolution = true; // to indicate that we are learning on a solution, for #forget()
            if (mSolver.getDecisionPath().size() <= 1) {
                // solution at the root node: no decision to refute, so no other solution.
                // The empty clause is not analyzed, the SAT solver stays at its root level.
                rootSolution = true;
                mSolver.setJumpTo(1);
                return;
            }
            if (extractFromVariablesOnSolution) {
                extractFromVariables();
            } else {
                extractFromDecisions();
            }

            mSat.confl = new ArrayClause(learnt_clause, false /*?*/);
            int backtrack_level = analyze(mSolver.getContradictionException().set(Cause.Sat, null, null), ON_SOLUTION);
            pendingSolution = true;
            int upto = mSolver.getEnvironment().getWorldIndex() - backtrack_level;
            if (upto > 1) {
                mSolver.getMeasures().incBackjumpCount();
            }
            mSolver.setJumpTo(upto);
        } // else always restart on a solution, managed in Solver
    }

    /**
     * In satisfaction, a restart may follow a solution ({@link Solver#setRestartOnSolutions()}):
     * the clause excluding the solution, analyzed by {@link #record()}, is then added here, at the root node.
     * The unit clauses learnt from solutions are assigned again, since the restart undid them.
     *
     * @throws ContradictionException if no other solution exists
     */
    @Override
    public void onRestart() throws ContradictionException {
        assert mSat.trailMarker() == mSat.getRootLevel();
        if (rootSolution) {
            mSolver.throwsException(Cause.Sat, null, "no solution left after a solution at the root node");
        }
        for (int k = 0; k < solutionUnits.size(); k++) {
            enqueueAtRoot(solutionUnits.getQuick(k));
        }
        if (pendingSolution) {
            pendingSolution = false;
            // none of the literals was assigned below the root level when the clause was learnt,
            // but literals may be true or false at the root level since then
            int j = 0;
            for (int k = 0; k < learnt_clause.size(); k++) {
                int lit = learnt_clause.getQuick(k);
                int val = mSat.valueLit(lit);
                if (val == MiniSat.lTrue) {
                    return; // already satisfied for the rest of the search
                } else if (val == MiniSat.lUndef) {
                    learnt_clause.setQuick(j++, lit);
                }
            }
            learnt_clause.remove(j, learnt_clause.size() - j);
            if (learnt_clause.size() == 1) {
                solutionUnits.add(learnt_clause.getQuick(0));
                enqueueAtRoot(learnt_clause.getQuick(0));
            } else if (learnt_clause.isEmpty()) {
                mSolver.throwsException(Cause.Sat, null, "no solution left");
            } else {
                mSat.addUnforgettableLearnt(learnt_clause);
            }
        }
    }

    private void enqueueAtRoot(int lit) throws ContradictionException {
        int val = mSat.valueLit(lit);
        if (val == MiniSat.lFalse) {
            mSolver.throwsException(Cause.Sat, null, "no solution left");
        } else if (val == MiniSat.lUndef) {
            mSat.uncheckedEnqueue(lit);
        }
    }

    private void extractFromVariables() {
        IntVar[] ivars = mSolver.getModel().retrieveIntVars(true);
        for (int i = 0; i < ivars.length; i++) {
            // todo check root failure ==> isRootLevel ?
            if (!VariableUtils.isView(ivars[i])) {
                learnt_clause.add(ivars[i].getValLit());
            }
        }
    }

    private void extractFromDecisions() {
        //todo deal with LazyLit
        DecisionPath path = mSolver.getDecisionPath();
        if (path.size() > 1) { // skip solution at ROOT node
            int i = path.size() - 1;
            IntDecision dec = (IntDecision) path.getDecision(i);
            // skip refuted bottom decisions
            while (i > 1 /*0 is ROOT */ && !dec.hasNext() && dec.getArity() > 1) {
                dec = (IntDecision) path.getDecision(--i);
            }
            // build a 'fake' explanation that is able to refute the right decision
            for (; i > 0 /*0 is ROOT */ ; i--) {
                dec = (IntDecision) path.getDecision(i);
                IntVar var = dec.getDecisionVariable();
                if (dec.getDecOp().equals(DecisionOperatorFactory.makeIntEq())) {
                    if (dec.hasNext() || dec.getArity() == 1) {
                        if (var.hasEnumeratedDomain()) {
                            learnt_clause.add(var.getLit(dec.getDecisionValue(), IntVar.LR_NE));
                        } else {
                            learnt_clause.add(var.getLit(dec.getDecisionValue() - 1, IntVar.LR_LE));
                            learnt_clause.add(var.getLit(dec.getDecisionValue() + 1, IntVar.LR_GE));
                        }
                    } else {
                        learnt_clause.add(eqLit(var, dec.getDecisionValue()));
                    }
                } else if (dec.getDecOp().equals(DecisionOperatorFactory.makeIntNeq())) {
                    if (dec.hasNext() || dec.getArity() == 1) {
                        learnt_clause.add(eqLit(var, dec.getDecisionValue()));
                    } else {
                        if (var.hasEnumeratedDomain()) {
                            learnt_clause.add(var.getLit(dec.getDecisionValue(), IntVar.LR_NE));
                        } else {
                            learnt_clause.add(var.getLit(dec.getDecisionValue() - 1, IntVar.LR_LE));
                            learnt_clause.add(var.getLit(dec.getDecisionValue() + 1, IntVar.LR_GE));
                        }
                    }
                } else if (dec.getDecOp().equals(DecisionOperatorFactory.makeIntSplit())) { // <=
                    if (dec.hasNext() || dec.getArity() == 1) {
                        learnt_clause.add(var.getLit(dec.getDecisionValue() + 1, IntVar.LR_GE));
                    } else {
                        learnt_clause.add(var.getLit(dec.getDecisionValue(), IntVar.LR_LE));
                    }
                } else if (dec.getDecOp().equals(DecisionOperatorFactory.makeIntReverseSplit())) { // >=
                    if (dec.hasNext() || dec.getArity() == 1) {
                        learnt_clause.add(var.getLit(dec.getDecisionValue() - 1, IntVar.LR_LE));
                    } else {
                        learnt_clause.add(var.getLit(dec.getDecisionValue(), IntVar.LR_GE));
                    }
                }
            }
        } else {
            learnt_clause.add(0);
        }

    }

    /**
     * Returns the negation of "{@code var} &ne; {@code value}", which holds on the current path.
     * A bounded domain has bound literals only: "{@code var} &ne; {@code value}" then holds through a bound
     * ({@code value} is a bound, as "=" and "!=" inside a bounded domain are applied as splits),
     * and its negation is "{@code var} &le; {@code value}" or "{@code var} &ge; {@code value}".
     *
     * @param var   a variable
     * @param value a value
     * @return the literal stating the negation of "{@code var} &ne; {@code value}"
     */
    private static int eqLit(IntVar var, int value) {
        if (var.hasEnumeratedDomain()) {
            return var.getLit(value, IntVar.LR_EQ);
        }
        return var.getLB() > value ? var.getLit(value, IntVar.LR_LE) : var.getLit(value, IntVar.LR_GE);
    }

    private int analyze(ContradictionException cex, String message) {
        int level;
        learnt_clause.resetQuick();
        if (mSat.confl != MiniSat.C_Undef) {
            Clause cl = mSat.confl;
            level = mSat.analyze(cl, learnt_clause);
            if (VERBOSE)
                System.out.printf("%s learn %s\n",
                        message,
                        Arrays.stream(learnt_clause.toArray())
                                .mapToObj(v -> mSat.printLit(v) + ", ")
                                .reduce("", (s1, s2) -> s1 + " " + s2));
            mSat.confl = MiniSat.C_Undef;
        } else {
            System.err.print("On CP failure -- no learn\n");
            // find the first decision that has not been refuted
                /*level = getEnvironment().getWorldIndex();
                while (level > 0) {
                    Decision<?> dec = decisions.get(--level);
                    if (dec.hasNext()) {
                        break;
                    }
                }*/
            throw new SolverException("Unexpected contradiction:" + cex);
        }
        return level;
    }

    private class SortableIntArrayList extends TIntArrayList {
        Comparator<Integer> comparator;

        public SortableIntArrayList(final boolean sort) {
            super();
            if (sort) {
                comparator = Comparator.comparingInt(a -> mSat.level(MiniSat.var(a)));
                comparator = comparator.thenComparingInt(i -> i);
            }
        }

        public void quicksort(int low, int high) {
            assert high < this._pos;
            _quicksort(this._data, low, high);
        }

        private void _quicksort(int[] tab, int low, int high) {
            if (low < high) {
                int pivotIndex = _partition(tab, low, high);
                _quicksort(tab, low, pivotIndex - 1);
                _quicksort(tab, pivotIndex + 1, high);
            }
        }

        private int _partition(int[] tab, int low, int high) {
            int pivot = tab[high];
            int i = low - 1;
            for (int j = low; j < high; j++) {
                if (comparator.compare(tab[j], pivot) <= 0) {
                    i++;
                    // swap tab[i] and tab[j]
                    int temp = tab[i];
                    tab[i] = tab[j];
                    tab[j] = temp;
                }
            }
            // swap tab[i + 1] and tab[high] (or pivot)
            int temp = tab[i + 1];
            tab[i + 1] = tab[high];
            tab[high] = temp;
            return i + 1;
        }
    }
}
