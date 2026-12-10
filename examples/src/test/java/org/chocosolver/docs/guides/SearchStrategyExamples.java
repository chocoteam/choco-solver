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
import org.chocosolver.solver.search.strategy.selectors.values.IntDomainMin;
import org.chocosolver.solver.search.strategy.selectors.variables.FirstFail;
import org.chocosolver.solver.variables.IntVar;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * Examples shown in the user documentation, page "Quick guides / Declaring a search strategy"
 * (docs/content/guides/Solving/SearchStrategy.md).
 * The regions between {@code tag::name[]} and {@code end::name[]} are included in the page.
 *
 * @author Charles Prud'homme
 */
public class SearchStrategyExamples {

    @Test(groups = "1s")
    public void selectors() {
        Model model = new Model();
        IntVar[] x = model.intVarArray("x", 4, 0, 3);
        model.allDifferent(x).post();
        // tag::selectors[]
        Solver solver = model.getSolver();
        solver.setSearch(Search.intVarSearch(
                new FirstFail(model),   // which variable: the smallest domain
                new IntDomainMin(),     // which value: the smallest
                x                       // the variables to branch on
        ));
        // end::selectors[]
        Assert.assertEquals(solver.findAllSolutions().size(), 24);
    }

    @Test(groups = "1s")
    public void chain() {
        Model model = new Model();
        IntVar[] x = model.intVarArray("x", 3, 0, 2);
        IntVar[] y = model.intVarArray("y", 3, 0, 2);
        model.allDifferent(x).post();
        for (int i = 0; i < 3; i++) {
            model.arithm(x[i], "!=", y[i]).post();
        }
        Solver solver = model.getSolver();
        // tag::chain[]
        // First the main variables, then the auxiliary ones
        solver.setSearch(Search.inputOrderLBSearch(x), Search.domOverWDegSearch(y));
        // end::chain[]
        Assert.assertTrue(solver.solve());
        for (int i = 0; i < 3; i++) {
            Assert.assertTrue(x[i].isInstantiated() && y[i].isInstantiated());
        }
    }

    @Test(groups = "1s")
    public void forgottenVariables() {
        // A strategy that ignores some variables may leave them uninstantiated
        Model model = new Model();
        IntVar[] x = model.intVarArray("x", 2, 0, 2);
        IntVar z = model.intVar("z", 0, 5);
        model.allDifferent(x).post();
        Solver solver = model.getSolver();
        solver.setSearch(Search.inputOrderLBSearch(x));
        Assert.assertTrue(solver.solve());
        Assert.assertFalse(z.isInstantiated());
    }
}
