/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.lcg;

import org.chocosolver.sat.Reason;
import org.chocosolver.solver.Model;
import org.chocosolver.solver.SettingsBuilder;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.constraints.Constraint;
import org.chocosolver.solver.constraints.Propagator;
import org.chocosolver.solver.exception.ContradictionException;
import org.chocosolver.solver.search.SearchState;
import org.chocosolver.solver.search.loop.monitors.IMonitorSolution;
import org.chocosolver.solver.search.strategy.Search;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.util.ESat;
import org.chocosolver.util.tools.ArrayUtils;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Satisfaction problems (no objective) solved with a restart after each solution
 * ({@link Solver#setRestartOnSolutions()}), with and without LCG: the same solutions, in the same order.
 *
 * @author Jean-Guillaume Fages
 * @since 16/12/2026
 */
public class LcgRestartOnSolutionTest {

    @DataProvider
    public Object[][] variants() {
        return new Object[][]{{false, false}, {false, true}, {true, false}, {true, true}};
    }

    /**
     * Without LCG, nothing records the solutions in satisfaction: after a restart, the search finds the first
     * solution again. A plain enumeration with a restart on each solution is thus only run with LCG.
     */
    @DataProvider
    public Object[][] enumerationVariants() {
        return new Object[][]{{false, false}, {true, false}, {true, true}};
    }

    /**
     * Upper bound on a variable, lowered at each solution: o <= best - 1.
     */
    static final class PropCut extends Propagator<IntVar> {
        int best = Integer.MAX_VALUE;

        PropCut(IntVar o) {
            super(o);
        }

        @Override
        public void propagate(int evtmask) throws ContradictionException {
            if (best < Integer.MAX_VALUE) {
                vars[0].updateUpperBound(best - 1, this);
            }
        }

        @Override
        public ESat isEntailed() {
            return ESat.TRUE;
        }

        void update(int v) {
            best = v;
            forcePropagationOnBacktrack();
        }
    }

    /**
     * Lexicographic cut, updated at each solution: (o1, o2) &lt;lex (best1, best2).
     */
    static final class PropLexCut extends Propagator<IntVar> {
        int best1 = Integer.MAX_VALUE;
        int best2 = Integer.MAX_VALUE;

        PropLexCut(IntVar o1, IntVar o2) {
            super(o1, o2);
        }

        @Override
        public void propagate(int evtmask) throws ContradictionException {
            if (best1 == Integer.MAX_VALUE) {
                return;
            }
            IntVar o1 = vars[0];
            IntVar o2 = vars[1];
            o1.updateUpperBound(best1, this);
            if (o2.getLB() >= best2) {
                o1.updateUpperBound(best1 - 1, this, lcg() ? reason(o1, o2) : Reason.undef());
            }
            if (o1.isInstantiatedTo(best1)) {
                o2.updateUpperBound(best2 - 1, this, lcg() ? reason(o2, o1) : Reason.undef());
            }
        }

        @Override
        public ESat isEntailed() {
            return ESat.TRUE;
        }

        void update(int v1, int v2) {
            best1 = v1;
            best2 = v2;
            forcePropagationOnBacktrack();
        }
    }

    private static Model model(boolean lcg) {
        return new Model(SettingsBuilder.init().setLCG(lcg).setWarnUser(false));
    }

    /**
     * Three booleans, sum(b) <= 2: 7 solutions, each one once.
     */
    @Test(groups = {"1s", "lcg"}, dataProvider = "enumerationVariants")
    public void testEnumeration(boolean lcg, boolean restart) {
        Model m = model(lcg);
        BoolVar[] b = m.boolVarArray("b", 3);
        m.sum(b, "<=", 2).post();
        Solver s = m.getSolver();
        s.setSearch(Search.inputOrderLBSearch(b));
        if (restart) {
            s.setRestartOnSolutions();
        }
        List<String> sols = new ArrayList<>();
        while (s.solve() && sols.size() < 50) {
            sols.add(Arrays.toString(Arrays.stream(b).mapToInt(IntVar::getValue).toArray()));
        }
        Assert.assertEquals(sols, List.of("[0, 0, 0]", "[0, 0, 1]", "[0, 1, 0]", "[0, 1, 1]",
                "[1, 0, 0]", "[1, 0, 1]", "[1, 1, 0]"));
        Assert.assertEquals(s.getSearchState(), SearchState.TERMINATED);
    }

    /**
     * A cut updated at each solution: the last solution is found at the root node.
     */
    @Test(groups = {"1s", "lcg"}, dataProvider = "variants")
    public void testCutUpdatedOnSolution(boolean lcg, boolean restart) {
        Model m = model(lcg);
        BoolVar x = m.boolVar("x");
        BoolVar y = m.boolVar("y");
        IntVar o = m.intVar("o", 0, 2);
        m.sum(new IntVar[]{x, y}, "=", o).post();
        PropCut cut = new PropCut(o);
        new Constraint("cut", cut).post();
        Solver s = m.getSolver();
        s.plugMonitor((IMonitorSolution) () -> cut.update(o.getValue()));
        s.setSearch(Search.inputOrderUBSearch(x, y));
        if (restart) {
            s.setRestartOnSolutions();
        }
        List<Integer> values = new ArrayList<>();
        while (s.solve() && values.size() < 50) {
            values.add(o.getValue());
        }
        Assert.assertEquals(values, List.of(2, 1, 0));
        Assert.assertEquals(s.getSearchState(), SearchState.TERMINATED);
    }

    @DataProvider
    public Object[][] seeds() {
        Object[][] seeds = new Object[150][];
        for (int i = 0; i < seeds.length; i++) {
            seeds[i] = new Object[]{(long) i};
        }
        return seeds;
    }

    /**
     * Random models (booleans, an integer in [0, 3], scalar products): the same sequence of solutions,
     * with or without LCG, with or without a restart on each solution, for a lexicographic cut updated at each
     * solution and for a simple enumeration (with LCG only when restarting, see {@link #enumerationVariants()}).
     */
    @Test(groups = {"1s", "lcg"}, dataProvider = "seeds")
    public void testRandom(long seed) {
        for (boolean lexCut : new boolean[]{false, true}) {
            List<String> ref = randomModel(seed, false, false, lexCut);
            for (boolean[] v : new boolean[][]{{false, true}, {true, false}, {true, true}}) {
                if (!lexCut && !v[0] && v[1]) {
                    continue;
                }
                Assert.assertEquals(randomModel(seed, v[0], v[1], lexCut), ref,
                        "seed " + seed + ", lcg " + v[0] + ", restart " + v[1] + ", lex cut " + lexCut);
            }
        }
    }

    private static List<String> randomModel(long seed, boolean lcg, boolean restart, boolean lexCut) {
        Random rnd = new Random(seed);
        Model m = model(lcg);
        int n = 3 + rnd.nextInt(3);
        BoolVar[] b = m.boolVarArray("b", n);
        IntVar o = m.intVar("o", 0, 3);
        IntVar[] all = ArrayUtils.append(b, new IntVar[]{o});
        String[] ops = {"<=", ">=", "=", "!="};
        int nc = 1 + rnd.nextInt(3);
        for (int c = 0; c < nc; c++) {
            int[] coefs = rnd.ints(n + 1, -3, 4).toArray();
            m.scalar(all, coefs, ops[rnd.nextInt(ops.length)], rnd.nextInt(7) - 2).post();
        }
        Solver s = m.getSolver();
        if (lexCut) {
            IntVar o2 = m.intVar("o2", 0, n);
            m.sum(b, "=", o2).post();
            PropLexCut cut = new PropLexCut(o, o2);
            new Constraint("lexcut", cut).post();
            s.plugMonitor((IMonitorSolution) () -> cut.update(o.getValue(), o2.getValue()));
            all = ArrayUtils.append(all, new IntVar[]{o2});
        }
        s.setSearch(Search.inputOrderLBSearch(all));
        if (restart) {
            s.setRestartOnSolutions();
        }
        List<String> sols = new ArrayList<>();
        while (s.solve() && sols.size() < 200) {
            sols.add(Arrays.toString(Arrays.stream(all).mapToInt(IntVar::getValue).toArray()));
        }
        Assert.assertEquals(s.getSearchState(), SearchState.TERMINATED);
        return sols;
    }
}
