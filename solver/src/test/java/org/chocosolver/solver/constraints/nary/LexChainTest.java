/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.constraints.nary;

/**
 * Created by IntelliJ IDEA.
 * User: Ashish
 * Date: Jun 26, 2008
 * Time: 1:31:37 PM
 * LexChain test file
 */

import org.chocosolver.solver.Model;
import org.chocosolver.solver.constraints.Constraint;
import org.chocosolver.solver.constraints.nary.cnf.ILogical;
import org.chocosolver.solver.constraints.nary.cnf.LogOp;
import org.chocosolver.solver.exception.ContradictionException;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.util.tools.ArrayUtils;
import org.testng.annotations.Test;

import java.util.Random;

import static java.lang.String.format;
import static org.chocosolver.solver.Cause.Null;
import static org.chocosolver.solver.search.strategy.Search.randomSearch;
import static org.chocosolver.util.ESat.TRUE;
import static org.chocosolver.util.tools.ArrayUtils.flatten;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.fail;

public class LexChainTest {

    @Test(groups="10s", timeOut=60000)
    public void lexChainTest1() {
        Model s = new Model();

        IntVar[] ar1 = s.intVarArray("v1", 3, 0, 10, true);
        IntVar[] ar2 = s.intVarArray("v2", 3, -1, 9, true);

        Constraint c = s.lexChainLessEq(ar1, ar2);
        c.post();
        //SearchMonitorFactory.log(s, true, true);
        while (s.getSolver().solve()) {
            assertEquals(TRUE, c.isSatisfied());
        }
    }


    private ILogical reformulate(int i, IntVar[] X, IntVar[] Y, Model model) {
        BoolVar b1 = model.boolVar("A" + i);
        model.ifThenElse(b1, model.arithm(Y[i], ">", X[i]), model.arithm(Y[i], "<=", X[i]));
        if (i == X.length - 1) {
            return b1;
        } else {
            BoolVar b2 = model.boolVar("B" + i);
            model.ifThenElse(b2, model.arithm(Y[i], "=", X[i]), model.arithm(X[i], "!=", Y[i]));
            return LogOp.or(b1, LogOp.and(b2, reformulate(i + 1, X, Y, model)));
        }
    }

    private Model reformulate(int n, int m, int k, int seed, boolean bounded) {
        Model model = new Model();
        IntVar[][] X = new IntVar[n][m];
        for (int i = 0; i < n; i++) {
            X[i] = bounded ?
                    model.intVarArray("X_" + i, m, 0, k, true) :
                    model.intVarArray("X_" + i, m, 0, k, false);
        }
        ILogical[] trees = new ILogical[n - 1];
        for (int i = 0; i < n - 1; i++) {
            trees[i] = reformulate(0, X[i], X[i + 1], model);
            //refor.post(new SatConstraint(reformulate(0, X[i], X[i + 1], refor), refor));
        }

        model.addClauses(LogOp.and(trees));
        model.getSolver().setSearch(randomSearch(ArrayUtils.flatten(X), seed));
        return model;
    }

    private Model lex(int n, int m, int k, int seed, boolean bounded) {
        Model model = new Model();
        IntVar[][] X = new IntVar[n][m];
        for (int i = 0; i < n; i++) {
            X[i] = bounded ?
                    model.intVarArray("X_" + i, m, 0, k, true) :
                    model.intVarArray("X_" + i, m, 0, k, false);
        }
        model.lexChainLess(X).post();
        model.getSolver().setSearch(randomSearch(flatten(X),seed));
        return model;
    }

    @Test(groups="10s", timeOut=300000)
    public void testE() {
        Random random = new Random();
        for (int seed = 0; seed < 100; seed++) {
            random.setSeed(seed);
            int n = 2 + random.nextInt(2);
            int m = 2 + random.nextInt(2);
            int k = 1 + random.nextInt(2);

            Model refor = reformulate(n, m, k, seed, false);
            Model lex = lex(n, m, k, seed, false);

            while (refor.getSolver().solve()) ;
            while (lex.getSolver().solve()) ;

            assertEquals(refor.getSolver().getSolutionCount(), lex.getSolver().getSolutionCount(), format("seed:%d", seed));
        }
    }

    @Test(groups="10s", timeOut=300000)
    public void testB() {
        Random random = new Random();
        for (int seed = 0; seed < 100; seed++) {
            random.setSeed(seed);
            int n = 2 + random.nextInt(2);
            int m = 2 + random.nextInt(2);
            int k = 1 + random.nextInt(2);

            Model refor = reformulate(n, m, k, seed, true);
            Model lex = lex(n, m, k, seed, true);

            while (refor.getSolver().solve()) ;
            while (lex.getSolver().solve()) ;

            assertEquals(refor.getSolver().getSolutionCount(), lex.getSolver().getSolutionCount(), format("seed:%d", seed));
        }
    }

    @Test(groups="1s", timeOut=60000)
    public void testB1() {
        int n = 3, m = 2, k = 2, seed = 47;
        Model refor = reformulate(n, m, k, seed, true);
        Model lex = lex(n, m, k, seed, true);
        while (refor.getSolver().solve()) ;
        while (lex.getSolver().solve()) ;
        assertEquals(refor.getSolver().getSolutionCount(), lex.getSolver().getSolutionCount(), format("seed:%d", seed));
    }

    @Test(groups="1s", timeOut=60000)
    public void testB2() {
        Model model = new Model();
        IntVar[][] X = new IntVar[3][2];
        for (int i = 0; i < 3; i++) {
            X[i] = model.intVarArray("X_" + i, 2, 0, 2, true);
        }

        model.lexChainLess(X).post();


        try {
            model.getSolver().propagate();
            X[0][0].updateLowerBound(1, Null);
            X[0][1].updateLowerBound(1, Null);
            X[1][0].updateLowerBound(1, Null);
            X[2][1].updateLowerBound(1, Null);
            model.getSolver().propagate();
            X[2][1].instantiateTo(1, Null);
            model.getSolver().propagate();
        } catch (ContradictionException e) {
            fail();
        }
    }


    /**
     * Vectors sharing variables (e.g. a vector and a permutation of it, as in symmetry breaking constraints):
     * same solutions as a brute force enumeration, without any invalid solution.
     */
    @Test(groups = "1s", timeOut = 60000)
    public void testSharedVariables() {
        Random random = new Random();
        for (int seed = 0; seed < 300; seed++) {
            random.setSeed(seed);
            int n = 2 + random.nextInt(2); // number of vectors
            int m = 2 + random.nextInt(3); // size of the vectors
            int p = 2 + random.nextInt(3); // number of distinct variables
            int k = 1 + random.nextInt(2); // upper bound of the domains
            boolean strict = random.nextBoolean();
            boolean bounded = random.nextBoolean();
            int[][] idx = new int[n][m];
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < m; j++) {
                    idx[i][j] = random.nextInt(p);
                }
            }
            Model model = new Model();
            IntVar[] pool = model.intVarArray("x", p, 0, k, bounded);
            IntVar[][] X = new IntVar[n][m];
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < m; j++) {
                    X[i][j] = pool[idx[i][j]];
                }
            }
            if (strict) {
                model.lexChainLess(X).post();
            } else {
                model.lexChainLessEq(X).post();
            }
            model.getSolver().setSearch(randomSearch(pool, seed));
            long count = model.getSolver().streamSolutions().count();
            // brute force
            long expected = 0;
            int[] val = new int[p];
            for (int t = 0; t < Math.pow(k + 1, p); t++) {
                for (int v = 0, r = t; v < p; v++, r /= k + 1) {
                    val[v] = r % (k + 1);
                }
                boolean ok = true;
                for (int i = 0; i < n - 1 && ok; i++) {
                    int cmp = 0;
                    for (int j = 0; j < m && cmp == 0; j++) {
                        cmp = Integer.compare(val[idx[i][j]], val[idx[i + 1][j]]);
                    }
                    ok = cmp < 0 || cmp == 0 && !strict;
                }
                if (ok) {
                    expected++;
                }
            }
            assertEquals(count, expected, format("seed:%d", seed));
        }
    }
}
