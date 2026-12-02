/*
 * This file is part of examples, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.docs.guides;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.Solution;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.search.limits.FailCounter;
import org.chocosolver.solver.search.loop.lns.INeighborFactory;
import org.chocosolver.solver.search.strategy.Search;
import org.chocosolver.solver.variables.IntVar;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * Examples shown in the user documentation, page "Quick guides / Starting from a solution: hints and LNS"
 * (docs/content/guides/Solving/HintsAndLns.md).
 * The regions between {@code tag::name[]} and {@code end::name[]} are included in the page.
 *
 * @author Charles Prud'homme
 */
public class HintsAndLnsExamples {

    /**
     * Golomb ruler with 6 marks: the objective is the length of the ruler.
     */
    private static IntVar[] golomb(Model model) {
        int m = 6;
        IntVar[] x = model.intVarArray("x", m, 0, 20);
        model.arithm(x[0], "=", 0).post();
        for (int i = 0; i < m - 1; i++) {
            model.arithm(x[i + 1], ">", x[i]).post();
        }
        IntVar[] diffs = new IntVar[m * (m - 1) / 2];
        for (int k = 0, i = 0; i < m - 1; i++) {
            for (int j = i + 1; j < m; j++, k++) {
                diffs[k] = model.intVar("d" + i + "_" + j, 1, 20);
                model.arithm(diffs[k], "=", x[j], "-", x[i]).post();
            }
        }
        model.allDifferent(diffs).post();
        return x;
    }

    @Test(groups = "1s")
    public void hints() {
        Model model = new Model();
        IntVar[] x = golomb(model);
        IntVar obj = x[x.length - 1];
        // tag::hints[]
        Solver solver = model.getSolver();
        solver.setSearch(Search.domOverWDegSearch(x));
        // A known solution (by hand, greedy algorithm, close instance...)
        int[] known = {0, 1, 4, 10, 12, 17};
        for (int i = 0; i < x.length; i++) {
            solver.addHint(x[i], known[i]);
        }
        Solution best = solver.findOptimalSolution(obj, Model.MINIMIZE);
        // end::hints[]
        Assert.assertEquals(best.getIntVal(obj), 17);
    }

    @Test(groups = "1s")
    public void firstSolutionIsTheHint() {
        Model model = new Model();
        IntVar[] x = golomb(model);
        Solver solver = model.getSolver();
        solver.setSearch(Search.domOverWDegSearch(x));
        int[] known = {0, 1, 4, 10, 12, 17};
        for (int i = 0; i < x.length; i++) {
            solver.addHint(x[i], known[i]);
        }
        Assert.assertTrue(solver.solve());
        for (int i = 0; i < x.length; i++) {
            Assert.assertEquals(x[i].getValue(), known[i]);
        }
        Assert.assertEquals(solver.getBackTrackCount(), 0);
    }

    @Test(groups = "1s")
    public void lns() {
        Model model = new Model();
        IntVar[] x = golomb(model);
        IntVar obj = x[x.length - 1];
        // keep the test short: the 30 seconds below would always be reached
        model.getSolver().limitFail(20_000);
        // tag::lns[]
        Solver solver = model.getSolver();
        solver.setSearch(Search.domOverWDegSearch(x));
        // LNS: give up a neighborhood after 100 fails (fast restart)
        solver.setLNS(INeighborFactory.blackBox(x), new FailCounter(model, 100));
        // Mandatory: the LNS never stops by itself
        solver.limitTime("30s");
        Solution best = solver.findOptimalSolution(obj, Model.MINIMIZE);
        // end::lns[]
        Assert.assertNotNull(best);
    }

    @Test(groups = "1s")
    public void combine() {
        Model model = new Model();
        IntVar[] x = golomb(model);
        IntVar obj = x[x.length - 1];
        Solver solver = model.getSolver();
        solver.setSearch(Search.domOverWDegSearch(x));
        int[] greedy = {0, 1, 3, 7, 12, 20};
        // keep the test short: the 30 seconds below would always be reached
        solver.limitFail(20_000);
        // tag::combine[]
        for (int i = 0; i < x.length; i++) {
            solver.addHint(x[i], greedy[i]);      // greedy solution computed beforehand
        }
        solver.setLNS(INeighborFactory.blackBox(x), new FailCounter(model, 100));
        solver.limitTime("30s");
        Solution best = solver.findOptimalSolution(obj, Model.MINIMIZE);
        // end::combine[]
        Assert.assertNotNull(best);
        Assert.assertTrue(best.getIntVal(obj) <= 20);
    }
}
