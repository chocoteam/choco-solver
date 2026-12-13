/*
 * This file is part of examples, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.docs.guides;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.search.limits.FailCounter;
import org.chocosolver.solver.search.strategy.Search;
import org.chocosolver.solver.variables.IntVar;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * Examples shown in the user documentation, page "Quick guides / Restarts"
 * (docs/content/guides/Solving/Restarts.md).
 * The regions between {@code tag::name[]} and {@code end::name[]} are included in the page.
 *
 * @author Charles Prud'homme
 */
public class RestartsExamples {

    private static IntVar[] queens(Model model, int n) {
        IntVar[] q = model.intVarArray("q", n, 1, n);
        IntVar[] d1 = new IntVar[n];
        IntVar[] d2 = new IntVar[n];
        for (int i = 0; i < n; i++) {
            d1[i] = model.offset(q[i], i);
            d2[i] = model.offset(q[i], -i);
        }
        model.allDifferent(q).post();
        model.allDifferent(d1).post();
        model.allDifferent(d2).post();
        return q;
    }

    @Test(groups = "1s")
    public void restarts() {
        Model model = new Model();
        IntVar[] x = queens(model, 30);
        // tag::restarts[]
        Solver solver = model.getSolver();
        solver.setSearch(Search.domOverWDegSearch(x));
        // Luby, scale factor 100, counted in fails, at most 1,000 restarts
        solver.setLubyRestart(100, new FailCounter(model, 0), 1_000);
        // or geometric: initial cutoff 10, multiplied by 1.5 at each restart
        // solver.setGeometricalRestart(10, 1.5, new FailCounter(model, 0), 1_000);

        // Do not explore again the subtrees already explored
        solver.setNoGoodRecordingFromRestarts();
        solver.solve();
        // end::restarts[]
        Assert.assertEquals(solver.getSolutionCount(), 1);
    }

    @Test(groups = "1s")
    public void geometrical() {
        Model model = new Model();
        IntVar[] x = queens(model, 30);
        Solver solver = model.getSolver();
        solver.setSearch(Search.domOverWDegSearch(x));
        solver.setGeometricalRestart(10, 1.5, new FailCounter(model, 0), 1_000);
        solver.setNoGoodRecordingFromRestarts();
        Assert.assertTrue(solver.solve());
    }

    @Test(groups = "1s")
    public void enumerateWithRestarts() {
        // Without nogoods on solutions, solutions are found again after each restart
        Model model = new Model();
        IntVar[] x = queens(model, 8);
        Solver solver = model.getSolver();
        solver.setSearch(Search.domOverWDegSearch(x));
        solver.setLubyRestart(2, new FailCounter(model, 0), 1_000);
        Assert.assertTrue(solver.findAllSolutions().size() > 92);

        model = new Model();
        x = queens(model, 8);
        solver = model.getSolver();
        solver.setSearch(Search.domOverWDegSearch(x));
        solver.setLubyRestart(2, new FailCounter(model, 0), 1_000);
        solver.setNoGoodRecordingFromSolutions(x);
        Assert.assertEquals(solver.findAllSolutions().size(), 92);
    }
}
