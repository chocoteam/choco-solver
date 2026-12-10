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

import java.util.ArrayList;
import java.util.List;

/**
 * Examples shown in the user documentation, page "Quick guides / Getting and keeping solutions"
 * (docs/content/guides/Solving/Solutions.md).
 * The regions between {@code tag::name[]} and {@code end::name[]} are included in the page.
 *
 * @author Charles Prud'homme
 */
public class SolutionsExamples {

    private static IntVar[] model(Model model) {
        IntVar[] x = model.intVarArray("x", 3, 0, 3);
        model.allDifferent(x).post();
        IntVar obj = model.intVar("obj", 0, 9);
        model.sum(x, "=", obj).post();
        return new IntVar[]{x[0], x[1], x[2], obj};
    }

    @Test(groups = "1s")
    public void record() {
        Model model = new Model();
        IntVar[] v = model(model);
        IntVar obj = v[3];
        model.setObjective(Model.MAXIMIZE, obj);
        // tag::record[]
        Solver solver = model.getSolver();
        Solution best = new Solution(model);
        while (solver.solve()) {
            best.record();            // overwrites the previous solution
        }
        // after the loop, the variables are no longer instantiated: read the Solution
        System.out.println("obj = " + best.getIntVal(obj));
        // end::record[]
        Assert.assertEquals(best.getIntVal(obj), 6);
    }

    @Test(groups = "1s")
    public void keepAll() {
        Model model = new Model();
        IntVar[] v = model(model);
        Solver solver = model.getSolver();
        // tag::keepAll[]
        List<Solution> all = new ArrayList<>();
        while (solver.solve()) {
            all.add(new Solution(model).record());   // a new object for each solution
        }
        // or, equivalently: List<Solution> all = solver.findAllSolutions();
        // end::keepAll[]
        Assert.assertEquals(all.size(), 24);
        Assert.assertEquals(all.stream().map(s -> s.getIntVal(v[0]) * 100 + s.getIntVal(v[1]) * 10 + s.getIntVal(v[2]))
                .distinct().count(), 24);
    }

    @Test(groups = "1s")
    public void restore() throws Exception {
        Model model = new Model();
        IntVar[] v = model(model);
        Solver solver = model.getSolver();
        // tag::restore[]
        Solution sol = solver.findSolution();
        // put the variables back in the state of the solution, e.g. to call toString() on them
        sol.restore();
        System.out.println(v[0] + " " + v[1] + " " + v[2]);
        // end::restore[]
        Assert.assertTrue(v[0].isInstantiated());
    }
}
