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
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.Arrays;

/**
 * Examples shown in the user documentation, page "Quick guides / Counting"
 * (docs/content/guides/Modeling/Counting.md).
 * The regions between {@code tag::name[]} and {@code end::name[]} are included in the page.
 *
 * @author Charles Prud'homme
 */
public class CountingExamples {

    @Test(groups = "1s")
    public void counting() {
        Model model = new Model();
        // tag::counting[]
        // a week of shifts: 0 = off, 1 = morning, 2 = evening, 3 = night
        IntVar[] shift = model.intVarArray("shift", 7, 0, 3);

        // exactly 2 days off
        model.count(0, shift, model.intVar(2)).post();
        // at most 2 night or evening shifts
        IntVar late = model.intVar("late", 0, 2);
        model.among(late, shift, new int[]{2, 3}).post();
        // exactly 3 different kinds of day
        model.nValues(shift, model.intVar(3)).post();
        // end::counting[]
        int n = 0;
        for (Solution s : model.getSolver().findAllSolutions()) {
            int[] v = Arrays.stream(shift).mapToInt(s::getIntVal).toArray();
            Assert.assertEquals(Arrays.stream(v).filter(i -> i == 0).count(), 2);
            Assert.assertTrue(Arrays.stream(v).filter(i -> i >= 2).count() <= 2);
            Assert.assertEquals(Arrays.stream(v).distinct().count(), 3);
            n++;
        }
        Assert.assertTrue(n > 0);
    }
}
