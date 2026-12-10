/*
 * This file is part of examples, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.docs.guides;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.Solution;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.util.tools.ArrayUtils;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.List;

/**
 * Examples shown in the user documentation, page "Quick guides / Indexing an array with element"
 * (docs/content/guides/Modeling/Element.md).
 * The regions between {@code tag::name[]} and {@code end::name[]} are included in the page.
 *
 * @author Charles Prud'homme
 */
public class ElementExamples {

    @Test(groups = "1s")
    public void element() {
        Model model = new Model();
        // tag::element[]
        int[] price = {10, 15, 30, 25, 10, 5};   // price of each time slot 0..5
        IntVar t = model.intVar("t", 0, 5);      // chosen time slot
        IntVar cost = model.intVar("cost", 5, 30);
        model.element(cost, price, t, 0).post(); // cost = price[t]
        // end::element[]
        List<Solution> sols = model.getSolver().findAllSolutions();
        Assert.assertEquals(sols.size(), 6);
        for (Solution s : sols) {
            Assert.assertEquals(s.getIntVal(cost), price[s.getIntVal(t)]);
        }
    }

    @Test(groups = "1s")
    public void matrix() {
        Model model = new Model();
        int[][] m = {{1, 2, 3}, {4, 5, 6}};
        int p = 3;
        IntVar i = model.intVar("i", 0, 1);
        IntVar j = model.intVar("j", 0, 2);
        IntVar k = model.intVar("k", 0, 5);
        IntVar r = model.intVar("r", 0, 10);
        model.scalar(new IntVar[]{i, j}, new int[]{p, 1}, "=", k).post();
        model.element(r, ArrayUtils.flatten(m), k, 0).post();
        IntVar c = model.intVar("c", 0, 10);
        model.element(c, ArrayUtils.getColumn(m, 2), i, 0).post();
        List<Solution> sols = model.getSolver().findAllSolutions();
        Assert.assertEquals(sols.size(), 6);
        for (Solution s : sols) {
            Assert.assertEquals(s.getIntVal(r), m[s.getIntVal(i)][s.getIntVal(j)]);
            Assert.assertEquals(s.getIntVal(c), m[s.getIntVal(i)][2]);
        }
    }
}
