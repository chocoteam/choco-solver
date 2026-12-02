/*
 * This file is part of examples, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.docs.guides;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.Solution;
import org.chocosolver.solver.constraints.extension.Tuples;
import org.chocosolver.solver.variables.IntVar;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.List;

/**
 * Examples shown in the user documentation, page "Quick guides / Constraints in extension: table"
 * (docs/content/guides/Modeling/Table.md).
 * The regions between {@code tag::name[]} and {@code end::name[]} are included in the page.
 *
 * @author Charles Prud'homme
 */
public class TableExamples {

    @Test(groups = "1s")
    public void allowed() {
        Model model = new Model();
        // tag::allowed[]
        // A car: (engine, color, price); only some combinations are sold
        IntVar engine = model.intVar("engine", 0, 2);
        IntVar color = model.intVar("color", 0, 3);
        IntVar price = model.intVar("price", 10, 40);
        Tuples catalog = new Tuples(true);   // true: allowed tuples
        catalog.add(0, 0, 10);
        catalog.add(0, 1, 12);
        catalog.add(1, 1, 20);
        catalog.add(2, 3, 40);
        model.table(new IntVar[]{engine, color, price}, catalog).post();
        // end::allowed[]
        List<Solution> sols = model.getSolver().findAllSolutions();
        Assert.assertEquals(sols.size(), 4);
    }

    @Test(groups = "1s")
    public void forbidden() {
        Model model = new Model();
        IntVar x = model.intVar("x", 0, 2);
        IntVar y = model.intVar("y", 0, 2);
        // tag::forbidden[]
        Tuples conflicts = new Tuples(false);  // false: forbidden tuples
        conflicts.add(0, 0);
        conflicts.add(1, 2);
        model.table(new IntVar[]{x, y}, conflicts).post();
        // end::forbidden[]
        Assert.assertEquals(model.getSolver().findAllSolutions().size(), 7);
    }

    @Test(groups = "1s")
    public void universal() {
        Model model = new Model();
        IntVar[] x = model.intVarArray("x", 3, 0, 3);
        // tag::universal[]
        Tuples tuples = new Tuples(-1);      // allowed tuples, where -1 stands for "any value"
        tuples.add(0, -1, 3);                // x0 = 0, any x1, x2 = 3
        tuples.add(1, 1, -1);                // x0 = 1, x1 = 1, any x2
        model.table(x, tuples, "CT+").post();
        // end::universal[]
        Assert.assertEquals(model.getSolver().findAllSolutions().size(), 8);
    }
}
