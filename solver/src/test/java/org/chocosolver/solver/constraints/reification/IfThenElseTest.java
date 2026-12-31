/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.constraints.reification;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.Providers;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.search.strategy.Search;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.util.tools.ArrayUtils;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * <br/>
 *
 * @author Charles Prud'homme
 * @since 07/06/2021
 */
public class IfThenElseTest {

    @Test(groups = "1s")
    public void test1() {
        Model model = new Model();
        BoolVar[] c = model.boolVarArray("c", 4);
        int[] x = {2, 2, 1, 4};
        IntVar y = model.intVar("y", 1, 4);
        model.ifThenElseDec(c, x, y);
        Solver solver = model.getSolver();
        //solver.showSolutions();
        solver.setSearch(Search.inputOrderLBSearch(model.retrieveIntVars(true)));
        while (solver.solve()) {
            //System.out.printf("%s %s %s%n", Arrays.toString(c), Arrays.toString(x), y);
        }
        Assert.assertEquals(solver.getSolutionCount(), 19);
    }

    @Test(groups = "1s")
    public void test2() {
        Model model = new Model();
        int n = 3;
        BoolVar[] c = model.boolVarArray("c", n);
        IntVar[] x = model.intVarArray("x", n, 1, n);
        IntVar y = model.intVar("y", 1, n - 1);
        model.ifThenElseDec(c, x, y);
        Solver solver = model.getSolver();
        //solver.showSolutions();
        solver.setSearch(Search.randomSearch(ArrayUtils.append(c, x, new IntVar[]{y}), 0));
        while (solver.solve()) {
            //System.out.printf("%s %s %s%n", Arrays.toString(c), Arrays.toString(x), y);
        }
        Assert.assertEquals(solver.getSolutionCount(), 180);
    }

    @Test(groups = "1s", dataProvider = "random", dataProviderClass = Providers.class)
    @Providers.Arguments(values = {"0", "20", "1"})
    public void test3(long seed) {
        Model model = new Model();
        BoolVar[] c = new BoolVar[]{
                model.boolVar("c1"),
                model.boolVar("c2"),
                model.boolVar(true)
        };
        IntVar[] x = new IntVar[]{
                model.intVar("x1", new int[]{0, 4}),
                model.intVar("x1", new int[]{0, 6}),
                model.intVar("x2", 10),
        };
        IntVar y = model.intVar("y", 1, 10);
        model.ifThenElseDec(c, x, y);
        Solver solver = model.getSolver();
        //solver.showSolutions();
        solver.setSearch(Search.randomSearch(ArrayUtils.append(c, x, new IntVar[]{y}), seed));
        while (solver.solve()) {
//            System.out.printf("%s %s %s%n", Arrays.toString(c), Arrays.toString(x), y);
        }
        Assert.assertEquals(solver.getSolutionCount(), 10);
    }

    @Test(groups = "1s", dataProvider = "random", dataProviderClass = Providers.class)
    @Providers.Arguments(values = {"0", "20", "1"})
    public void test4(long seed) {
        Model model = new Model();
        BoolVar[] c = new BoolVar[]{
                model.boolVar("c1"),
                model.boolVar("c2"),
                model.boolVar(true)
        };
        BoolVar[] x = new BoolVar[]{
                model.boolVar("x1"),
                model.boolVar("x2"),
                model.boolVar("x3")
        };
        IntVar y = model.intVar("y", 0, 1);
        model.ifThenElseDec(c, x, y);
        Solver solver = model.getSolver();
        //solver.showSolutions();
        solver.setSearch(Search.randomSearch(ArrayUtils.append(c, x, new IntVar[]{y}), seed));
        while (solver.solve()) {
            //System.out.printf("%s %s %s%n", Arrays.toString(c), Arrays.toString(x), y);
        }
        Assert.assertEquals(solver.getSolutionCount(), 32);
    }

    @Test(groups = "1s")
    public void testConstantOutOfDomain() {
        Model model = new Model();
        BoolVar a = model.boolVar("a", true);
        IntVar y = model.intVar("y", 0, 1);
        model.ifThenElseDec(new BoolVar[]{a, model.boolVar(true)}, new int[]{2, 0}, y);
        Assert.assertFalse(model.getSolver().solve());
    }

    @Test(groups = "1s")
    public void testConstantsAgainstDefinition() {
        for (int x0 = -2; x0 <= 5; x0++) {
            for (int x1 = -2; x1 <= 5; x1++) {
                Model model = new Model();
                BoolVar[] c = model.boolVarArray("c", 2);
                IntVar y = model.intVar("y", new int[]{0, 1, 3});
                int expected = 3; // both conditions are false: y is free
                expected += y.contains(x0) ? 2 : 0; // c[0] is true, c[1] is free
                expected += y.contains(x1) ? 1 : 0; // only c[1] is true
                model.ifThenElseDec(c, new int[]{x0, x1}, y);
                Solver solver = model.getSolver();
                while (solver.solve()) {
                    int chosen = c[0].isInstantiatedTo(1) ? x0 : c[1].isInstantiatedTo(1) ? x1 : y.getValue();
                    Assert.assertEquals(y.getValue(), chosen);
                }
                Assert.assertEquals(solver.getSolutionCount(), expected, "x = [" + x0 + ", " + x1 + "]");
            }
        }
    }
}
