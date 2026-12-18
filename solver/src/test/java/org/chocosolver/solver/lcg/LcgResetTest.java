/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.lcg;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.Providers;
import org.chocosolver.solver.SettingsBuilder;
import org.chocosolver.solver.Solution;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.exception.ContradictionException;
import org.chocosolver.solver.variables.IntVar;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotNull;

/**
 * Solving again after {@link Solver#reset()}. With LCG, the new search on the same solver fails, whatever the first
 * one was (first solution, all solutions, optimum, lexicographic optimum): with assertions, the initial propagation
 * enqueues a literal whose reason is not true ({@code MiniSat.cEnqueue}) or {@code LazyClauseGeneration.onSolution}
 * fails; without assertions, an {@code IndexOutOfBoundsException} in {@code MiniSat.addLearnt}, an
 * "Unexpected contradiction ... sat failure", or a search that never ends. Without LCG, every case works.
 *
 * @author Jean-Guillaume Fages
 */
public class LcgResetTest {

    private IntVar[] x;
    private IntVar[] obj;

    /**
     * x[i] in [0, 3], 2.x0 - x1 + 3.x2 - 2.x3 + x4 <= 4, x0 + x1 + x2 + x3 + x4 >= 5,
     * obj0 = x0 + 2.x1 - x2 + 3.x3 - x4, obj1 = 3.x0 - x1 + 2.x2 + x3 - 2.x4.
     */
    private Model model(boolean lcg) {
        Model model = new Model(SettingsBuilder.init().setLCG(lcg).setWarnUser(false));
        x = model.intVarArray("x", 5, 0, 3, false);
        model.scalar(x, new int[]{2, -1, 3, -2, 1}, "<=", 4).post();
        model.sum(x, ">=", 5).post();
        obj = new IntVar[]{model.intVar("obj0", -50, 50), model.intVar("obj1", -50, 50)};
        model.scalar(x, new int[]{1, 2, -1, 3, -1}, "=", obj[0]).post();
        model.scalar(x, new int[]{3, -1, 2, 1, -2}, "=", obj[1]).post();
        return model;
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000, dataProviderClass = Providers.class, dataProvider = "trueOrFalse")
    public void testFindAllSolutionsTwice(boolean lcg) {
        Solver solver = model(lcg).getSolver();
        long first = solver.streamSolutions().count();
        solver.reset();
        assertEquals(solver.streamSolutions().count(), first);
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000, dataProviderClass = Providers.class, dataProvider = "trueOrFalse")
    public void testFindOptimalSolutionTwice(boolean lcg) {
        Solver solver = model(lcg).getSolver();
        Solution first = solver.findOptimalSolution(obj[0], true);
        assertNotNull(first);
        int best = first.getIntVal(obj[0]);
        solver.reset();
        Solution second = solver.findOptimalSolution(obj[0], true);
        assertNotNull(second);
        assertEquals(second.getIntVal(obj[0]), best);
    }

    /**
     * Same as {@link #testFindOptimalSolutionTwice(boolean)}, each search being wrapped in pushTrail / cancelTrail
     * after the initial propagation (as in a lexicographic resolution objective by objective).
     * The reset is still required: without it, the second search does not start and finds no solution,
     * with or without LCG.
     */
    @Test(groups = {"1s", "lcg"}, timeOut = 60000, dataProviderClass = Providers.class, dataProvider = "trueOrFalse")
    public void testFindOptimalSolutionTwiceWithTrail(boolean lcg) throws ContradictionException {
        Solver solver = model(lcg).getSolver();
        solver.propagate();
        Integer best = optimumInTrail(solver);
        assertNotNull(best);
        solver.reset();
        assertEquals(optimumInTrail(solver), best);
    }

    private Integer optimumInTrail(Solver solver) {
        solver.pushTrail();
        Solution sol = solver.findOptimalSolution(obj[0], true);
        Integer value = sol == null ? null : sol.getIntVal(obj[0]);
        solver.getEngine().flush();
        solver.cancelTrail();
        return value;
    }

    @Test(groups = {"1s", "lcg"}, timeOut = 60000, dataProviderClass = Providers.class, dataProvider = "trueOrFalse")
    public void testFindLexOptimalSolutionTwice(boolean lcg) {
        Solver solver = model(lcg).getSolver();
        Solution first = solver.findLexOptimalSolution(obj, true);
        assertNotNull(first);
        int best0 = first.getIntVal(obj[0]);
        int best1 = first.getIntVal(obj[1]);
        solver.reset();
        Solution second = solver.findLexOptimalSolution(obj, true);
        assertNotNull(second);
        assertEquals(second.getIntVal(obj[0]), best0);
        assertEquals(second.getIntVal(obj[1]), best1);
    }

    /**
     * A search stopped on its first solution, then all solutions after a reset.
     */
    @Test(groups = {"1s", "lcg"}, timeOut = 60000, dataProviderClass = Providers.class, dataProvider = "trueOrFalse")
    public void testFirstSolutionThenAllSolutions(boolean lcg) {
        long expected = model(false).getSolver().streamSolutions().count();
        Solver solver = model(lcg).getSolver();
        solver.solve();
        solver.reset();
        assertEquals(solver.streamSolutions().count(), expected);
    }
}
