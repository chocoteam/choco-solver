/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
/**
 * @author Jean-Guillaume Fages
 * @since 17/09/14
 * Created by IntelliJ IDEA.
 */
package org.chocosolver.solver.constraints.nary;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.Providers;
import org.chocosolver.solver.Solution;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.search.loop.monitors.IMonitorSolution;
import org.chocosolver.solver.search.strategy.Search;
import org.chocosolver.solver.search.strategy.strategy.FullyRandom;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.util.tools.ArrayUtils;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.Arrays;
import java.util.BitSet;

public class NValueTest {

    @Test(groups = "1s", timeOut = 60000)
    public void testAtLeast() {
        Model model = new Model();
        final IntVar[] XS = model.intVarArray("XS", 4, 0, 2, false);
        final IntVar N = model.intVar("N", 2, 3, false);
        model.atLeastNValues(XS, N, false).post();


        final BitSet values = new BitSet(3);
        model.getSolver().plugMonitor((IMonitorSolution) () -> {
            values.clear();
            for (IntVar v : XS) {
                if (!v.isInstantiated()) {
                    throw new UnsupportedOperationException();
                }
                values.set(v.getValue());
            }
            if (!N.isInstantiated()) {
                throw new UnsupportedOperationException();
            }
            if (values.cardinality() < N.getValue()) {
                throw new UnsupportedOperationException();
            }
        });
        while (model.getSolver().solve()) ;
        Assert.assertEquals(model.getSolver().getSolutionCount(), 114);
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testAtMost() {
        Model model = new Model();
        final IntVar[] XS = model.intVarArray("XS", 4, 0, 2, false);
        final IntVar N = model.intVar("N", 2, 3, false);
        model.atMostNValues(XS, N, false).post();


        final BitSet values = new BitSet(3);
        model.getSolver().plugMonitor((IMonitorSolution) () -> {
            values.clear();
            for (IntVar v : XS) {
                if (!v.isInstantiated()) {
                    throw new UnsupportedOperationException();
                }
                values.set(v.getValue());
            }
            if (!N.isInstantiated()) {
                throw new UnsupportedOperationException();
            }
            if (values.cardinality() > N.getValue()) {
                throw new UnsupportedOperationException();
            }
        });
        while (model.getSolver().solve()) ;
        Assert.assertEquals(model.getSolver().getSolutionCount(), 126);
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testAtMostBoundedMaximize() {
        Model model = new Model();
        IntVar x = model.intVar("x", 1, 5, true);
        IntVar y = model.intVar("y", 0);
        model.atMostNValues(new IntVar[]{x, y}, model.intVar(2), false).post();
        Solution best = model.getSolver().findOptimalSolution(x, Model.MAXIMIZE);
        Assert.assertEquals(best.getIntVal(x), 5);
    }

    @Test(groups = "1s", timeOut = 60000, dataProviderClass = Providers.class, dataProvider = "trueOrFalse")
    public void testAtMostAllSolutions(boolean bounded) {
        for (boolean strong : new boolean[]{false, true}) {
            Model model = new Model();
            IntVar[] xs = model.intVarArray("X", 3, 0, 3, bounded);
            IntVar n = model.intVar("N", 1, 3);
            model.atMostNValues(xs, n, strong).post();
            model.getSolver().findAllSolutions();
            // 4 assignments with 1 value, 36 with 2 and 24 with 3
            Assert.assertEquals(model.getSolver().getSolutionCount(), 4 * 3 + 36 * 2 + 24, "strong=" + strong);
        }
    }

    @Test(groups = "1s", timeOut = 60000, dataProviderClass = Providers.class, dataProvider = "trueOrFalse")
    public void testAtMostReified(boolean bounded) {
        Model model = new Model();
        IntVar[] xs = model.intVarArray("X", 3, 0, 3, bounded);
        IntVar n = model.intVar("N", 1, 3);
        BoolVar b = model.atMostNValues(xs, n, false).reify();
        while (model.getSolver().solve()) {
            long nb = Arrays.stream(xs).mapToInt(IntVar::getValue).distinct().count();
            Assert.assertEquals(b.getValue() == 1, nb <= n.getValue(), Arrays.toString(xs) + " " + n);
        }
        Assert.assertEquals(model.getSolver().getSolutionCount(), 4 * 4 * 4 * 3);
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testAtLeastFixed() {
        Model model = new Model();
        final IntVar[] XS = model.intVarArray("XS", 6, 0, 5, false);
        final IntVar N = model.intVar("N", 6);
        model.atLeastNValues(XS, N, false).post();


        model.getSolver().solve();
        Assert.assertEquals(model.getSolver().getBackTrackCount(), 0);
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testAtLeastFixed2() {
        Model model = new Model();
        for (int i = 0; i < 1_000; i++) {
            final IntVar[] XS = model.intVarArray("XS", 3, 0, 80, false);
            final IntVar N = model.intVar("N", 2, 3);
            model.atLeastNValues(XS, N, true).post();
        }

//
        model.getSolver().solve();
        Assert.assertEquals(model.getSolver().getBackTrackCount(), 0);
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testAtMostFixed() {
        Model model = new Model();
        final IntVar[] XS = model.intVarArray("XS", 6, 0, 5, false);
        final IntVar N = model.intVar("N", 6);
        model.atMostNValues(XS, N, false).post();


        model.getSolver().solve();
        Assert.assertEquals(model.getSolver().getBackTrackCount(), 0);
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testNValuesFixed() {
        Model model = new Model();
        final IntVar[] XS = model.intVarArray("XS", 6, 0, 5, false);
        final IntVar N = model.intVar("N", 6);
        model.nValues(XS, N).post();


        model.getSolver().solve();
        Assert.assertEquals(model.getSolver().getBackTrackCount(), 0);
    }

    @Test(groups = "10s", timeOut = 60000)
    public void testNValuesOrderSearch() {
        int nVars = 5;
        int domainSize = 10;
        Model model = new Model();
        IntVar[] x = model.intVarArray("x", nVars, 0, domainSize, false);
        IntVar n = model.intVar("n", 1, nVars, true);
        model.nValues(x, n).post();
        model.getSolver().setSearch(Search.inputOrderLBSearch(ArrayUtils.append(new IntVar[]{n}, x)));
        while (model.getSolver().solve()) ;
        Assert.assertEquals(model.getSolver().getSolutionCount(), 161051);

        Model model2 = new Model();
        IntVar[] x2 = model2.intVarArray("x2", nVars, 0, domainSize, false);
        IntVar n2 = model2.intVar("n2", 1, nVars, true);
        model2.nValues(x2, n2).post();
        model2.getSolver().setSearch(Search.inputOrderLBSearch(ArrayUtils.concat(x2, n2)));
        while (model2.getSolver().solve()) ;
        Assert.assertEquals(model2.getSolver().getSolutionCount(), 161051);

        Model model3 = new Model();
        IntVar[] x3 = model3.intVarArray("x3", nVars, 0, domainSize, false);
        IntVar n3 = model3.intVar("n3", 1, nVars, true);
        model3.nValues(x3, n3).post();
        while (model3.getSolver().solve()) ;
        Assert.assertEquals(model3.getSolver().getSolutionCount(), 161051);
    }

    @Test(groups = "10s", timeOut = 60000)
    public void testNValuesRnd() {
        for (int i = 0; i < 50; i++) {
            Model model = new Model();
            final IntVar[] XS = model.intVarArray("XS", 6, 0, 3, false);
            final IntVar N = model.intVar("N", 3, 4);
            model.nValues(XS, N).post();
            model.getSolver().setSearch(new FullyRandom(ArrayUtils.append(XS, new IntVar[]{N}), i));
            model.getSolver().findAllSolutions();
            Assert.assertEquals(model.getSolver().getSolutionCount(), 3720, "Seed:" + i);
        }
    }

    @Test(groups = "1s")
    public void testMats1() {
        Model model = new Model();
        IntVar C = model.intVar("C", new int[]{2, 3});
        IntVar D = model.intVar("D", new int[]{3, 4});
        IntVar _1 = model.intVar("1", 1);
        model.nValues(new IntVar[]{_1, D, C, _1}, D).post();
        Solver solver = model.getSolver();
        solver.setSearch(Search.inputOrderLBSearch(C, D, _1));
        solver.findAllSolutions();
        Assert.assertEquals(model.getSolver().getSolutionCount(), 1);
    }
}
