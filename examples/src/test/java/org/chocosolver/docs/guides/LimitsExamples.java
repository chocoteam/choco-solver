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
import org.chocosolver.solver.variables.IntVar;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * Examples shown in the user documentation, page "Quick guides / Limiting the search"
 * (docs/content/guides/Solving/Limits.md).
 * The regions between {@code tag::name[]} and {@code end::name[]} are included in the page.
 *
 * @author Charles Prud'homme
 */
public class LimitsExamples {

    @Test(groups = "1s")
    public void interpret() {
        Model model = new Model();
        IntVar[] x = model.intVarArray("x", 4, 0, 5);
        model.allDifferent(x).post();
        IntVar obj = model.intVar("obj", 0, 20);
        model.sum(x, "=", obj).post();
        // tag::interpret[]
        Solver solver = model.getSolver();
        solver.limitTime("10s");
        Solution best = solver.findOptimalSolution(obj, Model.MINIMIZE);

        if (best == null) {
            // limit reached? Or really no solution?
            System.out.println(solver.isStopCriterionMet() ? "Stopped by a limit" : "No solution");
        } else {
            System.out.println("obj = " + best.getIntVal(obj)
                    + (solver.isObjectiveOptimal() ? " (optimal)" : " (not proven optimal)"));
        }
        // end::interpret[]
        Assert.assertNotNull(best);
        Assert.assertEquals(best.getIntVal(obj), 6);
        Assert.assertTrue(solver.isObjectiveOptimal());
    }

    @Test(groups = "1s")
    public void limitReached() {
        Model model = new Model();
        IntVar[] x = model.intVarArray("x", 6, 0, 5);
        for (int i = 0; i < x.length; i++) {
            for (int j = i + 1; j < x.length; j++) {
                model.arithm(x[i], "!=", x[j]).post();
            }
        }
        IntVar obj = model.intVar("obj", 0, 40);
        model.sum(x, "=", obj).post();
        Solver solver = model.getSolver();
        solver.limitSolution(1);
        Solution best = solver.findOptimalSolution(obj, Model.MAXIMIZE);
        Assert.assertNotNull(best);
        Assert.assertTrue(solver.isStopCriterionMet());
    }
}
