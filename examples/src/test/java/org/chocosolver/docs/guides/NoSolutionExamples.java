/*
 * This file is part of examples, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.docs.guides;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.constraints.Constraint;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.solver.variables.Variable;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.List;

/**
 * Examples shown in the user documentation, page "Quick guides / Understanding a problem without solution"
 * (docs/content/guides/Solving/NoSolution.md).
 * The regions between {@code tag::name[]} and {@code end::name[]} are included in the page.
 *
 * @author Charles Prud'homme
 */
public class NoSolutionExamples {

    @Test(groups = "1s")
    public void conflictingSet() {
        Model model = new Model();
        // tag::conflictingSet[]
        IntVar x = model.intVar("x", 0, 10);
        IntVar y = model.intVar("y", 0, 10);
        Constraint budget = model.arithm(x, "+", y, "=", 10);
        Constraint xMin = model.arithm(x, ">=", 7);
        Constraint yMin = model.arithm(y, ">=", 5);
        Constraint different = model.arithm(x, "!=", y);
        budget.setName("budget");
        xMin.setName("x min");
        yMin.setName("y min");
        different.setName("different");
        model.post(budget, xMin, yMin, different);

        Solver solver = model.getSolver();
        if (!solver.solve()) {
            solver.reset();   // mandatory: not allowed while the solver is still in a search state
            // a smallest subset of constraints that has no solution on its own
            List<Constraint> conflict = solver.findMinimumConflictingSet();
            conflict.forEach(c -> System.out.println(c.getName()));   // budget, x min, y min
        }
        // end::conflictingSet[]
        Assert.assertEquals(solver.getSolutionCount(), 0);
        List<Constraint> conflict = solver.findMinimumConflictingSet();
        Assert.assertEquals(conflict.size(), 3);
        Assert.assertTrue(conflict.stream().noneMatch(c -> c.getName().equals("different")));
    }

    @Test(groups = "1s")
    public void trace() {
        Model model = new Model();
        IntVar[] x = model.intVarArray("x", 3, 0, 1);
        model.allDifferent(x).post();
        Solver solver = model.getSolver();
        // tag::trace[]
        solver.showDecisions();       // print each decision taken
        solver.showContradiction();   // print the cause of each failure
        solver.solve();
        // end::trace[]
        Assert.assertEquals(solver.getSolutionCount(), 0);
    }

    @Test(groups = "1s")
    public void unconstrained() {
        Model model = new Model();
        IntVar x = model.intVar("x", 0, 3);
        IntVar y = model.intVar("y", 0, 3);
        IntVar z = model.intVar("z", 0, 3);
        model.arithm(x, "<", y).post();
        // tag::unconstrained[]
        List<Variable> forgotten = model.getModelAnalyser().getUnconstrainedVariables();
        forgotten.forEach(v -> System.out.println("No constraint on " + v.getName()));
        // end::unconstrained[]
        Assert.assertEquals(forgotten.size(), 1);
        Assert.assertSame(forgotten.get(0), z);
    }
}
