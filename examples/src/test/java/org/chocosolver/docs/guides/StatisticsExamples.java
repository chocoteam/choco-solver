/*
 * This file is part of examples, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.docs.guides;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.variables.IntVar;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * Examples shown in the user documentation, page "Quick guides / Reading the solver statistics"
 * (docs/content/guides/Solving/Statistics.md).
 * The regions between {@code tag::name[]} and {@code end::name[]} are included in the page.
 *
 * @author Charles Prud'homme
 */
public class StatisticsExamples {

    @Test(groups = "1s")
    public void statistics() {
        Model model = new Model();
        IntVar[] x = model.intVarArray("x", 4, 1, 4);
        model.allDifferent(x).post();
        // tag::statistics[]
        Solver solver = model.getSolver();
        while (solver.solve()) { /* ... */ }
        solver.printShortStatistics();   // one line
        solver.printStatistics();        // details

        long nodes = solver.getNodeCount();
        long fails = solver.getFailCount();
        float time = solver.getTimeCount();   // in seconds
        // end::statistics[]
        Assert.assertEquals(solver.getSolutionCount(), 24);
        Assert.assertTrue(nodes > 0);
        Assert.assertTrue(fails >= 0 && time >= 0);
    }
}
