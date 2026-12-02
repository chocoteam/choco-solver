/*
 * This file is part of examples, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.docs.guides;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.variables.IntVar;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.Arrays;

/**
 * Examples shown in the user documentation, page "Quick guides / Breaking symmetries"
 * (docs/content/guides/Modeling/Symmetries.md).
 * The regions between {@code tag::name[]} and {@code end::name[]} are included in the page.
 *
 * @author Charles Prud'homme
 */
public class SymmetriesExamples {

    /**
     * 3 identical trucks, 5 items with a weight, at most 10 per truck: truck[i] is the truck of item i.
     */
    private static IntVar[] trucks(Model model) {
        int[] weight = {6, 5, 4, 3, 2};
        IntVar[] truck = model.intVarArray("truck", 5, 0, 2);
        IntVar[] loads = model.intVarArray("l", 3, 0, 10);
        model.binPacking(truck, weight, loads, 0).post();
        return truck;
    }

    @Test(groups = "1s")
    public void values() {
        Model model = new Model();
        IntVar[] truck = trucks(model);
        long withSymmetries = model.getSolver().findAllSolutions().size();

        model = new Model();
        truck = trucks(model);
        // tag::values[]
        // The trucks are identical: item 0 goes in truck 0, and each next item goes
        // in a truck already used or in the first unused one
        model.arithm(truck[0], "=", 0).post();
        for (int i = 1; i < truck.length; i++) {
            IntVar maxBefore = model.intVar("max" + i, 0, 2);
            model.max(maxBefore, Arrays.copyOfRange(truck, 0, i)).post();
            model.arithm(truck[i], "<=", maxBefore, "+", 1).post();
        }
        // end::values[]
        long without = model.getSolver().findAllSolutions().size();
        Assert.assertTrue(without > 0);
        Assert.assertEquals(withSymmetries, 6 * without);
    }

    @Test(groups = "1s")
    public void lex() {
        int n = 3, p = 3;
        Model model = new Model();
        IntVar[][] m = model.intVarMatrix("m", n, p, 0, 1);
        for (int i = 0; i < n; i++) {
            model.sum(m[i], "=", 1).post();
        }
        long withSymmetries = model.getSolver().findAllSolutions().size();

        model = new Model();
        m = model.intVarMatrix("m", n, p, 0, 1);
        for (int i = 0; i < n; i++) {
            model.sum(m[i], "=", 1).post();
        }
        // tag::lex[]
        // The rows of m are interchangeable: order them
        model.lexChainLessEq(m).post();
        // end::lex[]
        long without = model.getSolver().findAllSolutions().size();
        Assert.assertEquals(withSymmetries, 27);
        Assert.assertEquals(without, 10);
    }
}
