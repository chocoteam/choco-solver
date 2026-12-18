/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.constraints.nary;

import org.chocosolver.solver.Cause;
import org.chocosolver.solver.Model;
import org.chocosolver.solver.Providers;
import org.chocosolver.solver.SettingsBuilder;
import org.chocosolver.solver.exception.ContradictionException;
import org.chocosolver.solver.search.strategy.Search;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.solver.variables.OptionalTask;
import org.chocosolver.solver.variables.Task;
import org.testng.Assert;
import org.testng.annotations.Test;

import static org.chocosolver.solver.TestUtils.testBounds;

/**
 * <br/>
 *
 * @author Arthur Godet <arth.godet@gmail.com>
 * @since 05/01/2024
 */
public class PropIntersectTest {
    @Test(groups = "1s", timeOut = 60000)
    public void testFilter() {
        Model model = new Model();
        Task task1 = model.taskVar(-10, 0, 10, 0, 10);
        Task task2 = model.taskVar(6, 25, 5, 11, 30);
        IntVar intersection = model.intVar(1, 20);
        model.intersection(task1, task2, intersection).post();
        try {
            model.getSolver().propagate();
            testBounds(task1, -3, 0, 7, 10);
            testBounds(task2, 6, 9, 11, 14);
            testBounds(intersection, 1, 4);
        } catch (ContradictionException ex) {
            Assert.fail();
        }
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testFilter2() {
        Model model = new Model();
        Task task1 = model.taskVar(-2, 0, 10, 8, 10);
        Task task2 = model.taskVar(6, 8, 5, 11, 13);
        IntVar intersection = model.intVar(1, 20);
        model.intersection(task1, task2, intersection).post();
        try {
            model.getSolver().propagate();
            testBounds(task1, -2, 0, 8, 10);
            testBounds(task2, 6, 8, 11, 13);
            testBounds(intersection, 1, 4);
        } catch (ContradictionException ex) {
            Assert.fail();
        }
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testFilter3() {
        Model model = new Model();
        Task task1 = model.taskVar(-10, 0, 10, 0, 10, true);
        Task task2 = model.taskVar(6, 25, 5, 11, 30, true);
        IntVar intersection = model.intVar(1, 20);
        model.intersection(task1, task2, intersection).post();

        // No filtering since both task1 and task2 are still optional
        try {
            model.getSolver().propagate();
            testBounds(task1, -10, 0, 0, 10);
            testBounds(task2, 6, 25, 11, 30);
            testBounds(intersection, 1, 20);
        } catch (ContradictionException ex) {
            Assert.fail();
        }

        // task1 is performed
        // Expected filtering : task2.lst = (task1.lct - intersection.lb) = 9 and no filtering on intersection since task2 is still optional
        try {
            task1.forceToBePerformed(Cause.Null);
            model.getSolver().propagate();
            testBounds(task1, -10, 0, 0, 10);
            testBounds(task2, 6, 9, 11, 14);
            testBounds(intersection, 1, 20);
        } catch (ContradictionException ex) {
            Assert.fail();
        }

        // task2 is performed
        // Expected filtering : task1.ect = (task2.est + intersection.lb) = 7 and intersection in [1,4]
        try {
            task2.forceToBePerformed(Cause.Null);
            model.getSolver().propagate();
            testBounds(task1, -3, 0, 7, 10);
            testBounds(task2, 6, 9, 11, 14);
            testBounds(intersection, 1, 4);
        } catch (ContradictionException ex) {
            Assert.fail();
        }
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testFilter4() {
        Model model = new Model();
        Task task1 = model.taskVar(0, 5, 10, 10, 15, true);
        Task task2 = model.taskVar(6, 13, 5, 11, 18, true);
        IntVar intersection = model.intVar(0, 20);
        model.intersection(task1, task2, intersection).post();

        // No filtering since both task1 and task2 are still optional
        try {
            model.getSolver().propagate();
            testBounds(task1, 0, 5, 10, 15);
            testBounds(task2, 6, 13, 11, 18);
            testBounds(intersection, 0, 20);
        } catch (ContradictionException ex) {
            Assert.fail();
        }

        // task1 is performed and intersection.ub = 0
        // Expected filtering : task2.est = task1.ect = 10 because the two tasks are in disjunction (intersection.ub = 0)
        try {
            intersection.updateUpperBound(0, Cause.Null);
            task1.forceToBePerformed(Cause.Null);
            model.getSolver().propagate();
            testBounds(task1, 0, 5, 10, 15);
            testBounds(task2, 10, 13, 15, 18);
            testBounds(intersection, 0, 0);
        } catch (ContradictionException ex) {
            Assert.fail();
        }

        // task2 is performed
        // Expected filtering : task1.lct = task2.lst = 13 because the two tasks are in disjunction
        try {
            task2.forceToBePerformed(Cause.Null);
            model.getSolver().propagate();
            testBounds(task1, 0, 3, 10, 13);
            testBounds(task2, 10, 13, 15, 18);
            testBounds(intersection, 0, 0);
        } catch (ContradictionException ex) {
            Assert.fail();
        }
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testFilter5() {
        Model model = new Model();
        Task task1 = model.taskVar(-2, 0, 15, 13, 15);
        Task task2 = model.taskVar(6, 8, 5, 11, 13);
        IntVar intersection = model.intVar(1, 20);
        model.intersection(task1, task2, intersection).post();
        try {
            model.getSolver().propagate();
            testBounds(task1, -2, 0, 13, 15);
            testBounds(task2, 6, 8, 11, 13);
            testBounds(intersection, 5, 5);
        } catch (ContradictionException ex) {
            Assert.fail();
        }
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testFilter6() {
        Model model = new Model();
        Task task1 = model.taskVar(10, 10, 0, 10, 10);
        Task task2 = model.taskVar(6, 8, 5, 11, 13);
        IntVar intersection = model.intVar(0, 20);
        model.intersection(task1, task2, intersection).post();

        Task task3 = model.taskVar(15, 15, 0, 15, 15);
        Task task4 = model.taskVar(6, 8, 5, 11, 13);
        IntVar intersection2 = model.intVar(0, 20);
        model.intersection(task3, task4, intersection2).post();
        try {
            model.getSolver().propagate();
            testBounds(task1, 10, 10, 10, 10);
            testBounds(task2, 6, 8, 11, 13);
            testBounds(intersection, 0, 0);

            testBounds(task3, 15, 15, 15, 15);
            testBounds(task4, 6, 8, 11, 13);
            testBounds(intersection2, 0, 0);
        } catch (ContradictionException ex) {
            Assert.fail();
        }
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "trueOrFalse", dataProviderClass = Providers.class)
    public void testSolve(boolean lcg) {
        Model model = lcg ? new Model(SettingsBuilder.dev().setLCG(true)) : new Model();
        IntVar start1 = model.intVar("start1", 0, 5);
        BoolVar performed1 = model.boolVar("performed1");
        OptionalTask task1 = model.taskVar(start1, 10, performed1);
        IntVar start2 = model.intVar("start2", 6, 15);
        BoolVar performed2 = model.boolVar("performed2");
        OptionalTask task2 = model.taskVar(start2, 5, performed2);
        IntVar intersection = model.intersection("intersection", task1, task2);
        model.getSolver().setSearch(Search.inputOrderLBSearch(
                task1.getPerformed(),
                task2.getPerformed(),
                task1.getStart(),
                task2.getStart(),
                intersection
        ));
        while (model.getSolver().solve()) {
        }
        // 1080 if task1, task2 or both are not performed, and 60 solutions when both are performed
        Assert.assertEquals(model.getSolver().getSolutionCount(), 1140);
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "trueOrFalse", dataProviderClass = Providers.class)
    public void testSolve2(boolean lcg) {
        Model model = lcg ? new Model(SettingsBuilder.dev().setLCG(true)) : new Model();
        IntVar start1 = model.intVar("start1", 0, 3);
        IntVar duration1 = model.intVar("duration1", 0, 2);
        BoolVar performed1 = model.boolVar("performed1");
        OptionalTask task1 = model.taskVar(start1, duration1, performed1);
        IntVar start2 = model.intVar("start2", 0, 3);
        IntVar duration2 = model.intVar("duration2", 0, 2);
        BoolVar performed2 = model.boolVar("performed2");
        OptionalTask task2 = model.taskVar(start2, duration2, performed2);
        IntVar intersection = model.intersection("intersection", task1, task2);
        model.getSolver().setSearch(Search.inputOrderLBSearch(
            task1.getPerformed(),
            task2.getPerformed(),
            task1.getStart(),
            task1.getDuration(),
            task2.getStart(),
            task2.getDuration(),
            intersection
        ));
        while (model.getSolver().solve()) {
        }
        // At least one not performed: 4 * 3 * 4 * 3 * 3 * 3 = 1296 solutions (task1.start * task1.duration * task2.start * task2.duration * (task1.notPerformed or task2.notPerformed) * intersection)
        // Both performed: 4 * 3 * 4 * 3 = 144 solutions (task1.start * task1.duration * task2.start * task2.duration)
        Assert.assertEquals(model.getSolver().getSolutionCount(), 1440);
    }
}
