/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.constraints.nary;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.SettingsBuilder;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.util.ESat;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.Arrays;
import java.util.stream.Collectors;

import static org.chocosolver.solver.search.strategy.Search.randomSearch;

/**
 * Created by cprudhom on 07/07/15.
 * Project: choco.
 */
public class IntValuePrecedeChainTest {

    @Test(groups = "10s", timeOut = 60000)
    public void test1() {
        for (int i = 0; i < 200; i++) {
            long s1, s2;
            {
                Model model = new Model();
                IntVar[] vars = model.intVarArray("X", 5, 0, 5, false);
                model.intValuePrecedeChain(vars, 1, 2).post();
                model.getSolver().setSearch(randomSearch(vars, i));
                while (model.getSolver().solve()) ;
                s1 = model.getSolver().getSolutionCount();
            }
            {
                Model model = new Model();
                IntVar[] vars = model.intVarArray("X", 5, 0, 5, false);
                model.intValuePrecedeChainDec(vars, 1, 2);
                model.getSolver().setSearch(randomSearch(vars, i));
                while (model.getSolver().solve()) ;
                s2 = model.getSolver().getSolutionCount();
            }
            Assert.assertEquals(s1, s2);

        }
    }

    @Test(groups = "1s")
    public void test2() {
        long s1, s2;
        for (int i = 0; i < 200; i++) {
            {
                Model model = new Model();
                IntVar[] vars = model.intVarArray("X", 5, 0, 5, false);
                model.intValuePrecedeChain(vars, Arrays.stream(vars)
                        .flatMapToInt(IntVar::stream)
                        .boxed()
                        .collect(Collectors.toSet())
                        .stream().mapToInt(k -> k)
                        .sorted().toArray()).post();
                model.getSolver().setSearch(randomSearch(vars, i));
                while (model.getSolver().solve()) ;
                s1 = model.getSolver().getSolutionCount();
            }
            {
                Model model = new Model();
                IntVar[] vars = model.intVarArray("X", 5, 0, 5, false);
                model.intValuePrecedeChainDec(vars, Arrays.stream(vars)
                        .flatMapToInt(IntVar::stream)
                        .boxed()
                        .collect(Collectors.toSet())
                        .stream().mapToInt(k -> k)
                        .sorted().toArray());
                model.getSolver().setSearch(randomSearch(vars, i));
                while (model.getSolver().solve()) ;
                s2 = model.getSolver().getSolutionCount();
            }
            Assert.assertEquals(s1, s2);
        }
    }

    private static long countBounded(boolean bounded, int[] values, int seed) {
        Model model = new Model(SettingsBuilder.init().setModelChecker(s -> true).build());
        IntVar[] vars = model.intVarArray("X", 4, 0, 2, bounded);
        if (values.length == 2) {
            model.intValuePrecedeChain(vars, values[0], values[1]).post();
        } else {
            model.intValuePrecedeChain(vars, values).post();
        }
        if (seed >= 0) {
            model.getSolver().setSearch(randomSearch(vars, seed));
        }
        long count = 0;
        while (model.getSolver().solve()) {
            Assert.assertEquals(model.getSolver().isSatisfied(), ESat.TRUE, Arrays.toString(vars));
            count++;
        }
        return count;
    }

    private static long countAffineView(boolean bounded, int seed) {
        Model model = new Model(SettingsBuilder.init().setModelChecker(s -> true).build());
        IntVar[] ys = model.intVarArray("y", 4, 0, 2, bounded);
        IntVar[] vars = new IntVar[4];
        for (int i = 0; i < 4; i++) {
            vars[i] = model.intAffineView(2, ys[i], 0); // {0, 2, 4}
        }
        model.intValuePrecedeChain(vars, 0, 2).post();
        if (seed >= 0) {
            // branch on ys: refuting a value of a view over a bounded domain may have no effect
            model.getSolver().setSearch(randomSearch(ys, seed));
        }
        long count = 0;
        while (model.getSolver().solve()) {
            Assert.assertEquals(model.getSolver().isSatisfied(), ESat.TRUE, Arrays.toString(vars));
            count++;
        }
        return count;
    }

    @Test(groups = "1s")
    public void testBoundedDomains1303() {
        int[][] vs = {{1, 2}, {0, 2}, {0, 1}, {2, 1}, {1, 0}, {0, 1, 2}, {2, 0, 1}};
        for (int[] v : vs) {
            long expected = countBounded(false, v, -1);
            Assert.assertEquals(countBounded(true, v, -1), expected, Arrays.toString(v));
            for (int seed = 0; seed < 20; seed++) {
                Assert.assertEquals(countBounded(true, v, seed), expected, Arrays.toString(v));
            }
        }
        long expected = countAffineView(false, -1);
        Assert.assertEquals(countAffineView(true, -1), expected);
        for (int seed = 0; seed < 20; seed++) {
            Assert.assertEquals(countAffineView(true, seed), expected);
        }
    }
}
