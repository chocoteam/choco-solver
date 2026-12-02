/*
 * This file is part of examples, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.docs.guides;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.search.strategy.Search;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.IntVar;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/**
 * Checks the claims of the user documentation, page "Quick guides / Global constraint or decomposition?"
 * (docs/content/guides/Modeling/GlobalConstraints.md).
 *
 * @author Charles Prud'homme
 */
public class GlobalConstraintsExamples {

    @Test(groups = "1s")
    public void smallExample() {
        Model model = new Model();
        IntVar[] x = model.intVarArray("x", 3, 1, 2);
        model.allDifferent(x).post();
        Solver solver = model.getSolver();
        Assert.assertFalse(solver.solve());
        Assert.assertEquals(solver.getNodeCount(), 0);
    }

    @DataProvider
    public Object[][] pigeons() {
        return new Object[][]{{6, 719L}, {8, 40_319L}};
    }

    @Test(groups = "1s", dataProvider = "pigeons")
    public void pigeonHole(int n, long nodesDecomposition) {
        Assert.assertEquals(pigeonHole(n, true), nodesDecomposition);
        Assert.assertEquals(pigeonHole(n, false), 0L);
    }

    private static long pigeonHole(int n, boolean decomposition) {
        Model model = new Model();
        IntVar[] x = model.intVarArray("x", n + 1, 1, n);
        if (decomposition) {
            for (int i = 0; i < x.length; i++) {
                for (int j = i + 1; j < x.length; j++) {
                    model.arithm(x[i], "!=", x[j]).post();
                }
            }
        } else {
            model.allDifferent(x).post();
        }
        Solver solver = model.getSolver();
        solver.setSearch(Search.inputOrderLBSearch(x));
        Assert.assertFalse(solver.solve());
        return solver.getNodeCount();
    }

    @Test(groups = "1s")
    public void counts() {
        // at least three 0s and at least two 1s among 4 Booleans: impossible,
        // two count constraints do not detect it before search, globalCardinality does
        Model model = new Model();
        BoolVar[] b = model.boolVarArray("b", 4);
        IntVar zeros = model.intVar("zeros", 3, 4);
        IntVar ones = model.intVar("ones", 2, 4);
        model.count(0, b, zeros).post();
        model.count(1, b, ones).post();
        Solver solver = model.getSolver();
        Assert.assertFalse(solver.solve());
        Assert.assertTrue(solver.getNodeCount() > 0);

        model = new Model();
        b = model.boolVarArray("b", 4);
        zeros = model.intVar("zeros", 3, 4);
        ones = model.intVar("ones", 2, 4);
        model.globalCardinality(b, new int[]{0, 1}, new IntVar[]{zeros, ones}, false).post();
        solver = model.getSolver();
        Assert.assertFalse(solver.solve());
        Assert.assertEquals(solver.getNodeCount(), 0);
    }
}
