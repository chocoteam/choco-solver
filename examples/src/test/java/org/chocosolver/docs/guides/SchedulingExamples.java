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
import org.chocosolver.solver.variables.Task;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * Examples shown in the user documentation, page "Quick guides / Modeling scheduling problems"
 * (docs/content/guides/Modeling/Scheduling.md).
 * The regions between {@code tag::name[]} and {@code end::name[]} are included in the page.
 *
 * @author Charles Prud'homme
 */
public class SchedulingExamples {

    @Test(groups = "1s")
    public void cumulative() {
        // tag::cumulative[]
        int[] duration = {3, 2, 4, 2};
        int[] workers = {2, 1, 2, 3};          // resource consumption of each task
        int capacity = 3;                      // workers available at any time
        int horizon = 3 + 2 + 4 + 2;           // all tasks one after the other

        Model model = new Model();
        IntVar[] start = model.intVarArray("start", 4, 0, horizon);
        Task[] tasks = new Task[4];
        IntVar[] heights = new IntVar[4];
        for (int i = 0; i < 4; i++) {
            tasks[i] = model.taskVar(start[i], duration[i]);   // end = start + duration
            heights[i] = model.intVar(workers[i]);
        }
        model.cumulative(tasks, heights, model.intVar(capacity)).post();

        // task 0 precedes task 2
        model.arithm(tasks[0].getEnd(), "<=", tasks[2].getStart()).post();

        // minimize the end of the last task
        IntVar makespan = model.intVar("makespan", 0, horizon);
        model.max(makespan, new IntVar[]{
                tasks[0].getEnd(), tasks[1].getEnd(), tasks[2].getEnd(), tasks[3].getEnd()}).post();
        Solution best = model.getSolver().findOptimalSolution(makespan, Model.MINIMIZE);
        // end::cumulative[]
        Assert.assertEquals(best.getIntVal(makespan), 9);
    }
}
