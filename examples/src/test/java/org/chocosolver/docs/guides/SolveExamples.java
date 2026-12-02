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
 * Examples shown in the user documentation, page "Quick guides / Solving: satisfaction or optimization"
 * (docs/content/guides/Solving/Solve.md).
 * The regions between {@code tag::name[]} and {@code end::name[]} are included in the page.
 *
 * @author Charles Prud'homme
 */
public class SolveExamples {

    @Test(groups = "1s")
    public void csp() {
        Model model = new Model();
        IntVar x = model.intVar("x", 0, 3);
        IntVar y = model.intVar("y", 0, 3);
        model.arithm(x, "<", y).post();
        // tag::csp[]
        Solver solver = model.getSolver();
        while (solver.solve()) {
            System.out.println("x = " + x.getValue() + ", y = " + y.getValue());
        }
        // end::csp[]
        Assert.assertEquals(solver.getSolutionCount(), 6);
    }

    private static IntVar cop(Model model) {
        IntVar x = model.intVar("x", 0, 5);
        IntVar y = model.intVar("y", 0, 5);
        model.arithm(x, "+", y, "<=", 7).post();
        IntVar obj = model.intVar("obj", 0, 20);
        model.scalar(new IntVar[]{x, y}, new int[]{2, 3}, "=", obj).post();
        return obj;
    }

    @Test(groups = "1s")
    public void copLoop() {
        Model model = new Model();
        IntVar obj = cop(model);
        // tag::copLoop[]
        // Option 1: a loop, the last solution printed is optimal
        model.setObjective(Model.MAXIMIZE, obj);
        Solver solver = model.getSolver();
        while (solver.solve()) {
            System.out.println("obj = " + obj.getValue());
        }
        // end::copLoop[]
        Assert.assertEquals(solver.getBestSolutionValue().intValue(), 19);
    }

    @Test(groups = "1s")
    public void copDirect() {
        Model model = new Model();
        IntVar obj = cop(model);
        // tag::copDirect[]
        // Option 2, instead of option 1: get the best solution directly
        Solver solver = model.getSolver();
        Solution best = solver.findOptimalSolution(obj, Model.MAXIMIZE);
        System.out.println("obj = " + best.getIntVal(obj));
        // end::copDirect[]
        Assert.assertEquals(best.getIntVal(obj), 19);
    }
}
