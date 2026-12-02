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
import org.chocosolver.solver.search.strategy.selectors.values.IntDomainMiddle;
import org.chocosolver.solver.search.strategy.selectors.values.IntValueSelector;
import org.chocosolver.solver.search.strategy.selectors.variables.DomOverWDeg;
import org.chocosolver.solver.search.strategy.selectors.variables.VariableSelector;
import org.chocosolver.solver.variables.IntVar;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * Examples shown in the user documentation, page "Quick guides / Choosing a search heuristic"
 * (docs/content/guides/Solving/Heuristics.md).
 * The regions between {@code tag::name[]} and {@code end::name[]} are included in the page.
 *
 * @author Charles Prud'homme
 */
public class HeuristicsExamples {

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
    public void custom() {
        Model model = new Model();
        IntVar[] x = queens(model, 8);
        Solver solver = model.getSolver();
        // tag::custom[]
        // Smallest domain, largest value
        VariableSelector<IntVar> varSel = vars -> {
            IntVar best = null;
            for (IntVar v : vars) {
                if (!v.isInstantiated()
                        && (best == null || v.getDomainSize() < best.getDomainSize())) {
                    best = v;
                }
            }
            return best;   // null: all the variables are instantiated
        };
        IntValueSelector valSel = v -> v.getUB();

        solver.setSearch(Search.intVarSearch(varSel, valSel, x));
        // end::custom[]
        Assert.assertEquals(solver.findAllSolutions().size(), 92);
    }

    @Test(groups = "1s")
    public void meta() {
        Model model = new Model();
        IntVar[] x = queens(model, 8);
        Solver solver = model.getSolver();
        // tag::meta[]
        // DOM/WDEG, middle value, strengthened by last conflict
        solver.setSearch(Search.lastConflict(
                Search.intVarSearch(new DomOverWDeg<>(x, 0), new IntDomainMiddle(true), x)));
        // end::meta[]
        Assert.assertEquals(solver.findAllSolutions().size(), 92);
    }
}
