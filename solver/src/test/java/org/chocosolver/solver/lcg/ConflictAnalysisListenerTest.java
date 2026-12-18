/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.lcg;

import gnu.trove.list.TIntList;
import gnu.trove.list.array.TIntArrayList;
import gnu.trove.set.hash.TIntHashSet;
import org.chocosolver.sat.MiniSat;
import org.chocosolver.sat.MiniSatSolver;
import org.chocosolver.solver.Model;
import org.chocosolver.solver.SettingsBuilder;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.search.loop.learn.LazyClauseGeneration;
import org.chocosolver.solver.search.strategy.Search;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.util.ESat;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.List;

import static org.chocosolver.solver.variables.IntVar.LR_LE;

/**
 * {@link MiniSat.ConflictAnalysisListener} and {@link MiniSat#variableOf(int)}.
 *
 * @author Jean-Guillaume Fages
 * @since 17/12/2026
 */
public class ConflictAnalysisListenerTest {

    /**
     * Checks each analysis: a variable is bumped once, every variable of the learnt clause is bumped,
     * and the learnt clause cannot be modified.
     */
    static final class Checker implements MiniSat.ConflictAnalysisListener {
        final TIntHashSet bumped = new TIntHashSet();
        int bumps;
        int analyses;
        int learntLiterals;
        final List<String> errors = new ArrayList<>();

        @Override
        public void onVarBump(int satVar) {
            bumps++;
            if (!bumped.add(satVar)) {
                errors.add("variable " + satVar + " bumped twice in analysis " + analyses);
            }
        }

        @Override
        public void afterAnalysis(TIntList learntClause) {
            for (int k = 0; k < learntClause.size(); k++) {
                int v = MiniSat.var(learntClause.get(k));
                if (!bumped.contains(v)) {
                    errors.add("variable " + v + " of the learnt clause not bumped in analysis " + analyses);
                }
            }
            learntLiterals += learntClause.size();
            try {
                learntClause.add(0);
                errors.add("the learnt clause can be modified");
            } catch (UnsupportedOperationException ignored) {
                // expected
            }
            bumped.clear();
            analyses++;
        }
    }

    /**
     * Pigeonhole: n + 1 pigeons, n holes, every holes different, with LCG.
     */
    private static Model pigeons(int n) {
        Model model = new Model(SettingsBuilder.init().setLCG(true).setWarnUser(false));
        IntVar[] p = model.intVarArray("p", n + 1, 0, n - 1);
        for (int i = 0; i < p.length; i++) {
            for (int j = i + 1; j < p.length; j++) {
                model.arithm(p[i], "!=", p[j]).post();
            }
        }
        model.getSolver().setSearch(Search.inputOrderLBSearch(p));
        return model;
    }

    @Test(groups = {"1s", "lcg"})
    public void testEachAnalysisIsNotified() {
        Model model = pigeons(5);
        Checker checker = new Checker();
        model.getSolver().getSat().addConflictAnalysisListener(checker);
        Assert.assertFalse(model.getSolver().solve());
        Assert.assertTrue(checker.errors.isEmpty(), checker.errors.toString());
        Assert.assertTrue(checker.analyses > 0);
        Assert.assertTrue(checker.analyses <= model.getSolver().getFailCount());
        // every literal of a learnt clause is bumped, and more variables are (resolution)
        Assert.assertTrue(checker.bumps >= checker.learntLiterals);
    }

    @Test(groups = {"1s", "lcg"})
    public void testNoChangeWithListener() {
        Model without = pigeons(6);
        without.getSolver().solve();
        Model with = pigeons(6);
        with.getSolver().getSat().addConflictAnalysisListener(v -> {
        });
        with.getSolver().solve();
        Assert.assertEquals(with.getSolver().getNodeCount(), without.getSolver().getNodeCount());
        Assert.assertEquals(with.getSolver().getFailCount(), without.getSolver().getFailCount());
    }

    @Test(groups = {"1s", "lcg"})
    public void testRemoveListener() {
        Model model = pigeons(5);
        Checker checker = new Checker();
        MiniSat sat = model.getSolver().getSat();
        sat.addConflictAnalysisListener(checker);
        Assert.assertTrue(sat.removeConflictAnalysisListener(checker));
        Assert.assertFalse(sat.removeConflictAnalysisListener(checker));
        model.getSolver().solve();
        Assert.assertEquals(checker.analyses, 0);
        Assert.assertEquals(checker.bumps, 0);
    }

    /**
     * The listener is attached to the SAT solver: it survives a reset and a new learner.
     */
    @Test(groups = {"1s", "lcg"})
    public void testListenerSurvivesResetAndLearner() {
        Model model = pigeons(5);
        Solver solver = model.getSolver();
        Checker checker = new Checker();
        solver.getSat().addConflictAnalysisListener(checker);
        solver.solve();
        int first = checker.analyses;
        Assert.assertTrue(first > 0);
        solver.reset();
        solver.setSearch(Search.inputOrderLBSearch(model.retrieveIntVars(true)));
        solver.setLearner(new LazyClauseGeneration(solver, solver.getSat()));
        solver.solve();
        Assert.assertTrue(checker.analyses > first);
        Assert.assertTrue(checker.errors.isEmpty(), checker.errors.toString());
    }

    @Test(groups = {"1s", "lcg"})
    public void testVariableOf() {
        Model model = new Model(SettingsBuilder.init().setLCG(true).setWarnUser(false));
        BoolVar b = model.boolVar("b");
        IntVar x = model.intVar("x", 0, 2000); // bounded, with lazy literals
        MiniSat sat = model.getSolver().getSat();
        Assert.assertSame(sat.variableOf(MiniSat.var(b.getLit(0, LR_LE))), b);
        Assert.assertSame(sat.variableOf(MiniSat.var(x.getLit(1000, LR_LE))), x);
        Assert.assertSame(sat.variableOf(MiniSat.var(x.getLit(7, LR_LE))), x);
        Assert.assertNull(sat.variableOf(sat.newVariable()), "a literal internal to the SAT solver");
        Assert.assertNull(sat.variableOf(-1));
        Assert.assertNull(sat.variableOf(sat.nVars() + 10));
    }

    /**
     * The pure SAT solver notifies the listeners too.
     */
    @Test(groups = {"1s", "lcg"})
    public void testMiniSatSolverNotifies() {
        MiniSatSolver sat = new MiniSatSolver();
        // pigeonhole 4 pigeons, 3 holes: p(i, h) = pigeon i in hole h
        int n = 3;
        int[][] p = new int[n + 1][n];
        for (int i = 0; i <= n; i++) {
            for (int h = 0; h < n; h++) {
                p[i][h] = MiniSat.makeLiteral(sat.newVariable());
            }
            sat.addClause(new TIntArrayList(p[i]));
        }
        for (int h = 0; h < n; h++) {
            for (int i = 0; i <= n; i++) {
                for (int j = i + 1; j <= n; j++) {
                    sat.addClause(MiniSat.neg(p[i][h]), MiniSat.neg(p[j][h]));
                }
            }
        }
        Checker checker = new Checker();
        sat.addConflictAnalysisListener(checker);
        Assert.assertEquals(sat.solve(), ESat.FALSE);
        Assert.assertTrue(checker.analyses > 0);
        Assert.assertTrue(checker.errors.isEmpty(), checker.errors.toString());
    }
}
