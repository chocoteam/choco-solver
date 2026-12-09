/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.search.strategy.selectors.values;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.Providers;
import org.chocosolver.solver.Solution;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.search.strategy.selectors.variables.InputOrder;
import org.chocosolver.solver.search.strategy.strategy.IntStrategy;
import org.chocosolver.solver.variables.IntVar;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * Tests for {@link IntDomainLast}.
 * <p>
 * Model: {@code x[0..3] in [0,5]}, {@code allDifferent(x)}, minimize
 * {@code x[0] + 2.x[1] + 3.x[2] + 4.x[3]}. The optimum is 10, reached with {@code (3,2,1,0)}.
 * The search branches on {@code x} in input order, with {@link IntDomainLast} falling back to
 * {@link IntDomainMin}: without any recorded solution, the first solution is {@code (0,1,2,3)}.
 *
 * @author Jean-Guillaume Fages
 */
public class IntDomainLastTest {

    private static final int OPTIMUM = 10;

    private Model model;
    private IntVar[] x;
    private IntVar obj;
    private Solution solution;

    private void buildModel(boolean bounded) {
        model = new Model();
        x = model.intVarArray("x", 4, 0, 5, bounded);
        obj = model.intVar("obj", 0, 100);
        model.allDifferent(x).post();
        model.scalar(x, new int[]{1, 2, 3, 4}, "=", obj).post();
        model.setObjective(Model.MINIMIZE, obj);
        Solver solver = model.getSolver();
        solution = new Solution(model, x);
        solver.attach(solution);
        solver.setSearch(new IntStrategy(x, new InputOrder<>(model),
                new IntDomainLast(solution, new IntDomainMin(), null)));
    }

    /**
     * Solves to optimality and returns the first solution found.
     */
    private int[] solveAndGetFirstSolution() {
        Solver solver = model.getSolver();
        int[] first = null;
        while (solver.solve()) {
            if (first == null) {
                first = new int[x.length];
                for (int i = 0; i < x.length; i++) {
                    first[i] = x[i].getValue();
                }
            }
            // the attached solution is recorded at each solution
            for (IntVar v : x) {
                Assert.assertEquals(solution.getIntVal(v), v.getValue());
            }
        }
        Assert.assertNotNull(first);
        Assert.assertFalse(solver.isStopCriterionMet());
        Assert.assertEquals(solver.getBestSolutionValue().intValue(), OPTIMUM);
        return first;
    }

    @Test(groups = "1s", timeOut = 60000, dataProviderClass = Providers.class, dataProvider = "trueOrFalse")
    public void testNominal(boolean bounded) {
        buildModel(bounded);
        Assert.assertFalse(solution.exists());
        int[] first = solveAndGetFirstSolution();
        // no initial solution: the first one comes from the fallback selector
        Assert.assertEquals(first, new int[]{0, 1, 2, 3}, "bounded=" + bounded);
    }

    @Test(groups = "1s", timeOut = 60000, dataProviderClass = Providers.class, dataProvider = "trueOrFalse")
    public void testWithValidInitialSolution(boolean bounded) {
        buildModel(bounded);
        // valid assignment, given by hand (not computed by the solver), objective = 30
        int[] given = {5, 4, 3, 2};
        for (int i = 0; i < x.length; i++) {
            solution.setIntVal(x[i], given[i]);
        }
        Assert.assertTrue(solution.exists());
        int[] first = solveAndGetFirstSolution();
        // the first solution follows the given assignment, not the fallback selector
        Assert.assertEquals(first, given, "bounded=" + bounded);
    }

    @Test(groups = "1s", timeOut = 60000, dataProviderClass = Providers.class, dataProvider = "trueOrFalse")
    public void testWithInvalidInitialSolution(boolean bounded) {
        buildModel(bounded);
        // invalid assignment: violates allDifferent, and 7 is out of the domains
        int[] given = {1, 1, 7, 1};
        for (int i = 0; i < x.length; i++) {
            solution.setIntVal(x[i], given[i]);
        }
        Assert.assertTrue(solution.exists());
        int[] first = solveAndGetFirstSolution();
        // irrelevant values are skipped and the fallback selector takes over.
        // x[0] = 1 is kept on an enumerated domain only: on a bounded domain, 1 is not a bound.
        int[] expected = bounded ? new int[]{0, 1, 2, 3} : new int[]{1, 0, 2, 3};
        Assert.assertEquals(first, expected, "bounded=" + bounded);
    }

    @Test(groups = "1s", timeOut = 60000, dataProviderClass = Providers.class, dataProvider = "trueOrFalse")
    public void testWithPartialInitialSolution(boolean bounded) {
        buildModel(bounded);
        // valid values, but x[2] and x[3] are not covered
        solution.setIntVal(x[0], 5);
        solution.setIntVal(x[1], 4);
        Assert.assertTrue(solution.exists());
        Assert.assertFalse(solution.exists(x[2]));
        int[] first = solveAndGetFirstSolution();
        // x[0] and x[1] follow the partial solution, x[2] and x[3] come from the fallback
        Assert.assertEquals(first, new int[]{5, 4, 0, 1}, "bounded=" + bounded);
    }
}
