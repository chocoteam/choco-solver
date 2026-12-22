/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.constraints.nary;

import org.chocosolver.solver.Cause;
import org.chocosolver.solver.Model;
import org.chocosolver.solver.constraints.Constraint;
import org.chocosolver.solver.constraints.nary.disjunctive.PropDisjunctiveTwoTasks;
import org.chocosolver.solver.exception.ContradictionException;
import org.chocosolver.solver.variables.Task;
import org.testng.Assert;
import org.testng.annotations.Test;

import static org.chocosolver.solver.TestUtils.testBounds;

/**
 * <br/>
 *
 * @author Arthur Godet <arth.godet@gmail.com>
 * @since 31/12/2023
 */
public class PropDisjunctiveTwoTasksTest {
    private static Task createTask(Model model, int slb, int sub, int dlb, int dub, boolean optional) {
        return model.taskVar(model.intVar(slb, sub), model.intVar(dlb, dub), optional);
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testFilterTime() {
        Model model = new Model();
        Task t1 = createTask(model, 0, 5, 5, 10, false); // start in [0, 5], end in [5, 15]
        Task t2 = createTask(model, 0, 13, 7, 7, true); // start in [0, 13], end in [7, 20]
        model.disjunctive(t1, t2).post();
        try {
            // Expected filtering : t2.est = 5 as it would intersect with t1 if it starts earlier (as t1.lst = 5 < t2.minDuration)
            model.getSolver().propagate();
            testBounds(t1, 0, 5, 5, 15);
            testBounds(t2, 5, 13, 12, 20);
            Assert.assertTrue(t2.mayBePerformed());

            // t2 is performed
            // Expected filtering : t1.lct = 13 as it would intersect with t2 if it starts later
            t2.forceToBePerformed(Cause.Null);
            model.getSolver().propagate();
            testBounds(t1, 0, 5, 5, 13);
            testBounds(t2, 5, 13, 12, 20);
        } catch (ContradictionException ex) {
            Assert.fail();
        }
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testFail() {
        Model model = new Model();
        Task t1 = createTask(model, 0, 5, 5, 10, false);
        Task t2 = createTask(model, 0, 3, 7, 17, false);
        model.disjunctive(t1, t2).post();
        Assert.assertThrows(ContradictionException.class, () -> model.getSolver().propagate());
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testFilter1() {
        Model model = new Model();
        Task t1 = createTask(model, 0, 5, 5, 10, true); // start in [0, 5], end in [5, 15]
        Task t2 = createTask(model, 0, 3, 7, 17, true); // start in [0, 3], end in [7, 20]
        model.disjunctive(t1, t2).post();

        try {
            // No filtering expected
            model.getSolver().propagate();
            testBounds(t1, 0, 5, 5, 15);
            Assert.assertTrue(t1.mayBePerformed());
            testBounds(t2, 0, 3, 7, 20);
            Assert.assertTrue(t2.mayBePerformed());

            // t1 is performed
            // Expected filtering : t2 is not performed (otherwise the tasks would be intersected)
            t1.forceToBePerformed(Cause.Null);
            model.getSolver().propagate();
            testBounds(t1, 0, 5, 5, 15);
            Assert.assertTrue(t1.mustBePerformed());
            Assert.assertFalse(t2.mayBePerformed());
        } catch (ContradictionException ex) {
            Assert.fail();
        }
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testFilter2() {
        Model model = new Model();
        Task t1 = createTask(model, 0, 5, 5, 10, false); // start in [0, 5], end in [5, 15]
        Task t2 = createTask(model, -2, 13, 7, 7, true); // start in [-2, 13], end in [5, 20]
        model.disjunctive(t1, t2).post();

        try {
            // No filtering expected
            model.getSolver().propagate();
            testBounds(t1, 0, 5, 5, 15);
            Assert.assertTrue(t1.mustBePerformed());
            testBounds(t2, -2, 13, 5, 20);
            Assert.assertTrue(t2.mayBePerformed());
            Assert.assertFalse(t2.mustBePerformed());

            // t1.lct = 10
            // No filtering expected
            t1.updateLct(10, Cause.Null);
            model.getSolver().propagate();
            testBounds(t1, 0, 5, 5, 10);
            Assert.assertTrue(t1.mustBePerformed());
            testBounds(t2, -2, 13, 5, 20);
            Assert.assertTrue(t2.mayBePerformed());
            Assert.assertFalse(t2.mustBePerformed());

            // t2.est = 0
            // Expected filtering : t2.est = 5 (as if it starts earlier, it would intersect t1)
            t2.updateEst(0, Cause.Null);
            model.getSolver().propagate();
            testBounds(t1, 0, 5, 5, 10);
            Assert.assertTrue(t1.mustBePerformed());
            testBounds(t2, 5, 13, 12, 20);
            Assert.assertTrue(t2.mayBePerformed());
            Assert.assertFalse(t2.mustBePerformed());

            // t2.lct = 11
            // Expected filtering : t2 is not performed
            t2.updateLct(11, Cause.Null);
            model.getSolver().propagate();
            testBounds(t1, 0, 5, 5, 10);
            Assert.assertTrue(t1.mustBePerformed());
            Assert.assertFalse(t2.mayBePerformed());
        } catch (ContradictionException ex) {
            Assert.fail();
        }
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testFilter3() {
        Model model = new Model();
        Task t1 = createTask(model, 0, 5, 5, 10, true); // start in [0, 5], end in [5, 15]
        Task t2 = createTask(model, 0, 13, 7, 7, false); // start in [0, 13], end in [7, 20]
        model.disjunctive(t1, t2).post();

        try {
            // Expected filtering : t1.lct = 13 as it would intersect with t2 if it starts later
            model.getSolver().propagate();
            testBounds(t1, 0, 5, 5, 13);
            Assert.assertTrue(t1.mayBePerformed());
            Assert.assertFalse(t1.mustBePerformed());
            testBounds(t2, 0, 13, 7, 20);
            Assert.assertTrue(t2.mustBePerformed());

            // t2.lct = 11
            // Expected filtering : t1 is not performed
            t2.updateLct(11, Cause.Null);
            model.getSolver().propagate();
            Assert.assertFalse(t1.mayBePerformed());
            testBounds(t2, 0, 4, 7, 11);
            Assert.assertTrue(t2.mustBePerformed());
        } catch (ContradictionException ex) {
            Assert.fail();
        }
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testFilterZeroDuration() {
        Model model = new Model();
        Task t1 = createTask(model, 0, 5, 5, 10, true); // start in [0, 5], end in [5, 15]
        Task t2 = createTask(model, 4, 4, 0, 0, false); // start in [4, 4], end in [4, 4]
        model.disjunctive(t1, t2).post();

        try {
            // Expected filtering : t1.est = 4 as it would intersect with t2 if it starts earlier
            model.getSolver().propagate();
            testBounds(t1, 4, 5, 9, 15);
            Assert.assertTrue(t1.mayBePerformed());
            Assert.assertFalse(t1.mustBePerformed());
            testBounds(t2, 4, 4, 4, 4);
            Assert.assertTrue(t2.mustBePerformed());
        } catch (ContradictionException ex) {
            Assert.fail();
        }
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testFilteringAllSolutions() {
        Model model = new Model();
        Task[] tasks = new Task[] {
            model.taskVar(model.intVar("start[0]", 0, 5), 5, false),
            model.taskVar(model.intVar("start[1]", 0, 7), 3, true),
            model.taskVar(model.intVar("start[2]", 0, 7), 5, false)
        };
        for (int i = 0; i < tasks.length; i++) {
            for (int j = i + 1; j < tasks.length; j++) {
                model.disjunctive(tasks[i], tasks[j]).post();
            }
        }

        model.getSolver().setSearch(model.smallest(tasks));
        while (model.getSolver().solve()) {
            Assert.assertFalse(tasks[1].mayBePerformed());
        }
        Assert.assertEquals(model.getSolver().getSolutionCount(), 7);

        try {
            model.getSolver().hardReset();
            tasks[1].forceToBePerformed(Cause.Null);
        } catch (ContradictionException ex) {
            Assert.fail();
        }
        while (model.getSolver().solve()) {
            // No solution will be found
        }
        Assert.assertEquals(model.getSolver().getSolutionCount(), 0);
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testDisjunctiveCreator() {
        Model model = new Model();
        Task[] tasks = new Task[] {
            model.taskVar(model.intVar("start[0]", 0, 20), 5, false),
            model.taskVar(model.intVar("start[1]", 0, 20), 3, model.boolVar()),
            model.taskVar(model.intVar("start[2]", 0, 20), 5, model.boolVar(false))
        };
        Constraint disjunctive = model.disjunctive(tasks);
        Assert.assertEquals(disjunctive.getPropagators().length, 1);
        Assert.assertTrue(disjunctive.getPropagator(0) instanceof PropDisjunctiveTwoTasks);
    }
}
