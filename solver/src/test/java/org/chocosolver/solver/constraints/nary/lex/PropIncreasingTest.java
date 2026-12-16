/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.constraints.nary.lex;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.search.strategy.Search;
import org.chocosolver.solver.search.strategy.strategy.FullyRandom;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.IntVar;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * <br/>
 *
 * @author Charles Prud'homme
 * @since 28/01/2022
 */
public class PropIncreasingTest {

    @Test(groups = "1s")
    public void test1() {
        Model m = new Model();
        IntVar x = m.intVar("x", 1, 3);
        IntVar y = m.intVar("y", 1, 3);
        IntVar z = m.intVar("z", 1, 3);
        m.increasing(new IntVar[]{x, y, z}, 0).post();
        Solver s = m.getSolver();
        s.setSearch(Search.inputOrderLBSearch(z, y, x));
        s.findAllSolutions();
        Assert.assertEquals(s.getSolutionCount(), 10);
    }

    @Test(groups = "1s")
    public void test2() {
        Model m = new Model();
        IntVar x = m.intVar("x", 1, 3);
        IntVar y = m.intVar("y", 1, 3);
        IntVar z = m.intVar("z", 1, 3);
        m.increasing(new IntVar[]{x, y, z}, 1).post();
        Solver s = m.getSolver();
        s.setSearch(Search.inputOrderLBSearch(z, y, x));
        s.findAllSolutions();
        Assert.assertEquals(s.getSolutionCount(), 1);
    }

    @Test(groups = "1s")
    public void test3() {
        Model m = new Model();
        IntVar x = m.intVar("x", 1, 5);
        IntVar y = m.intVar("y", 1, 5);
        IntVar z = m.intVar("z", 1, 5);
        m.increasing(new IntVar[]{x, y, z}, 2).post();
        Solver s = m.getSolver();
        s.setSearch(Search.inputOrderLBSearch(z, y, x));
        s.findAllSolutions();
        Assert.assertEquals(s.getSolutionCount(), 1);
    }

    @Test(groups = "1s")
    public void test10() {
        Model m = new Model();
        IntVar[] x = m.intVarArray("x", 10, 1, 10);
        m.increasing(x, 0).post();
        Solver s = m.getSolver();
        s.setSearch(new FullyRandom(x, 97L));
        s.findAllSolutions();
        Assert.assertEquals(s.getSolutionCount(), 92378);
        Assert.assertEquals(s.getNodeCount(), 184755);
    }

    @Test(groups = "1s")
    public void test1d() {
        Model m = new Model();
        IntVar x = m.intVar("x", 1, 3);
        IntVar y = m.intVar("y", 1, 3);
        IntVar z = m.intVar("z", 1, 3);
        m.decreasing(new IntVar[]{x, y, z}, 0).post();
        Solver s = m.getSolver();
        s.setSearch(Search.inputOrderLBSearch(z, y, x));
        while (s.solve()) {
            Assert.assertTrue(x.getValue() >= y.getValue());
            Assert.assertTrue(y.getValue() >= z.getValue());
        }
        Assert.assertEquals(s.getSolutionCount(), 10);
    }

    @Test(groups = "1s")
    public void test2d() {
        Model m = new Model();
        IntVar x = m.intVar("x", 1, 3);
        IntVar y = m.intVar("y", 1, 3);
        IntVar z = m.intVar("z", 1, 3);
        m.decreasing(new IntVar[]{x, y, z}, 1).post();
        Solver s = m.getSolver();
        s.setSearch(Search.inputOrderLBSearch(z, y, x));
        while (s.solve()) {
            Assert.assertTrue(x.getValue() > y.getValue());
            Assert.assertTrue(y.getValue() > z.getValue());
        }
        Assert.assertEquals(s.getSolutionCount(), 1);
    }

    @Test(groups = "1s")
    public void test3d() {
        Model m = new Model();
        IntVar x = m.intVar("x", 1, 5);
        IntVar y = m.intVar("y", 1, 5);
        IntVar z = m.intVar("z", 1, 5);
        m.decreasing(new IntVar[]{x, y, z}, 2).post();
        Solver s = m.getSolver();
        s.setSearch(Search.inputOrderLBSearch(z, y, x));
        s.findAllSolutions();
        Assert.assertEquals(s.getSolutionCount(), 1);
    }

    @Test(groups = "1s")
    public void test040() {
        Model m = new Model();
        IntVar x = m.intVar("x", 1, 3);
        IntVar y = m.intVar("y", 1, 3);
        BoolVar b = m.increasing(new IntVar[]{x, y}, 0).reify();
        m.arithm(b, "=", 1).post();
        Solver s = m.getSolver();
        while (s.solve()) {
            Assert.assertTrue(x.getValue() <= y.getValue());
        }
        Assert.assertEquals(s.getSolutionCount(), 6);
    }

    @Test(groups = "1s")
     public void test041() {
         Model m = new Model();
         IntVar x = m.intVar("x", 1, 3);
         IntVar y = m.intVar("y", 1, 3);
         BoolVar b = m.increasing(new IntVar[]{x, y}, 1).reify();
         m.arithm(b, "=", 1).post();
         Solver s = m.getSolver();
         s.findAllSolutions();
         Assert.assertEquals(s.getSolutionCount(), 3);
     }

     @Test(groups = "1s")
     public void test050() {
         Model m = new Model();
         IntVar x = m.intVar("x", 1, 3);
         IntVar y = m.intVar("y", 1, 3);
         BoolVar b = m.increasing(new IntVar[]{x, y}, 0).reify();
         m.arithm(b, "=", 0).post();
         Solver s = m.getSolver();
         s.findAllSolutions();
         Assert.assertEquals(s.getSolutionCount(), 3);
     }

    @Test(groups = "1s")
    public void test051() {
        Model m = new Model();
        IntVar x = m.intVar("x", 1, 3);
        IntVar y = m.intVar("y", 1, 3);
        BoolVar b = m.increasing(new IntVar[]{x, y}, 1).reify();
        m.arithm(b, "=", 0).post();
        Solver s = m.getSolver();
        s.findAllSolutions();
        Assert.assertEquals(s.getSolutionCount(), 6);
    }

    /**
     * A variable occurring several times: same solutions as a brute force enumeration, without any invalid solution.
     */
    @Test(groups = "1s", timeOut = 60000)
    public void testRepeatedVariables() {
        java.util.Random random = new java.util.Random(0);
        int seed = 0;
        for (int p = 1; p <= 3; p++) { // number of distinct variables
            for (int n = 2; n <= 4; n++) { // size of the sequence
                for (int lb = -1; lb <= 0; lb++) {
                    for (int ub = lb + 1; ub <= lb + 4; ub++) {
                        for (int delta = -1; delta <= 2; delta++) {
                            for (boolean bounded : new boolean[]{true, false}) {
                                int[] idx = new int[n];
                                for (int i = 0; i < n; i++) {
                                    idx[i] = random.nextInt(p);
                                }
                                Model model = new Model();
                                IntVar[] pool = model.intVarArray("x", p, lb, ub, bounded);
                                IntVar[] X = new IntVar[n];
                                for (int i = 0; i < n; i++) {
                                    X[i] = pool[idx[i]];
                                }
                                model.increasing(X, delta).post();
                                model.getSolver().setSearch(Search.randomSearch(pool, seed++));
                                long count = model.getSolver().streamSolutions().count();
                                int k = ub - lb + 1;
                                long expected = 0;
                                int[] val = new int[p];
                                for (int t = 0; t < Math.pow(k, p); t++) {
                                    for (int v = 0, r = t; v < p; v++, r /= k) {
                                        val[v] = lb + r % k;
                                    }
                                    boolean ok = true;
                                    for (int i = 0; i < n - 1 && ok; i++) {
                                        ok = val[idx[i]] + delta <= val[idx[i + 1]];
                                    }
                                    if (ok) {
                                        expected++;
                                    }
                                }
                                Assert.assertEquals(count, expected, java.util.Arrays.toString(idx) + " in [" + lb + "," + ub + "], delta " + delta);
                            }
                        }
                    }
                }
            }
        }
    }

}
