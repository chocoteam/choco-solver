/*
 * This file is part of examples, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.docs.guides;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.Solution;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.IntVar;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.List;

/**
 * Examples shown in the user documentation, page "Quick guides / Linking two viewpoints: channeling"
 * (docs/content/guides/Modeling/Channeling.md).
 * The regions between {@code tag::name[]} and {@code end::name[]} are included in the page.
 *
 * @author Charles Prud'homme
 */
public class ChannelingExamples {

    @Test(groups = "1s")
    public void inverse() {
        Model model = new Model();
        int n = 4;
        // tag::inverse[]
        // n people, n tasks: task[p] is the task of person p, person[t] is the person doing task t
        IntVar[] task = model.intVarArray("task", n, 0, n - 1);
        IntVar[] person = model.intVarArray("person", n, 0, n - 1);
        // task[p] = t <=> person[t] = p
        model.inverseChanneling(task, person).post();

        // each viewpoint makes some rules easy to state:
        model.arithm(task[0], "!=", 2).post();     // person 0 cannot do task 2
        model.arithm(person[3], "<", 2).post();    // task 3 is done by person 0 or 1
        // end::inverse[]
        List<Solution> sols = model.getSolver().findAllSolutions();
        Assert.assertFalse(sols.isEmpty());
        for (Solution s : sols) {
            for (int p = 0; p < n; p++) {
                Assert.assertEquals(s.getIntVal(person[s.getIntVal(task[p])]), p);
            }
        }
    }

    @Test(groups = "1s")
    public void bools() {
        Model model = new Model();
        // tag::bools[]
        IntVar day = model.intVar("day", 0, 6);
        BoolVar[] isDay = model.boolVarArray("isDay", 7);
        // day = d <=> isDay[d] = 1
        model.boolsIntChanneling(isDay, day, 0).post();
        // end::bools[]
        List<Solution> sols = model.getSolver().findAllSolutions();
        Assert.assertEquals(sols.size(), 7);
        for (Solution s : sols) {
            Assert.assertEquals(s.getIntVal(isDay[s.getIntVal(day)]), 1);
        }
    }
}
