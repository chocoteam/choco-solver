/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.variables;

import org.chocosolver.solver.Cause;
import org.chocosolver.solver.Model;
import org.chocosolver.solver.Solver;
import org.chocosolver.solver.TestUtils;
import org.chocosolver.solver.exception.ContradictionException;
import org.chocosolver.solver.search.strategy.Search;
import org.chocosolver.solver.variables.events.PropagatorEventType;
import org.chocosolver.solver.variables.impl.BitsetIntVarImpl;
import org.chocosolver.solver.variables.view.integer.IntAffineView;
import org.chocosolver.util.ESat;
import org.chocosolver.util.objects.setDataStructures.iterable.IntIterableBitSet;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import static org.testng.Assert.*;

/**
 * @author Alexandre LEBRUN
 */
public class TaskTest {

    private Model model;
    private Task task;
    private IntVar start;
    private IntVar duration;
    private IntVar end;


    @BeforeMethod(alwaysRun = true)
    public void setup() {
        model = new Model();
        start = model.intVar(0, 5);
        end = model.intVar(5, 10);
        duration = model.intVar(0, 10);
        task = new Task(start, duration, end);
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testDecreaseDuration() throws ContradictionException {
        checkVariable(duration, 0, 10);
        start.removeValue(0, Cause.Null);
        task.propagate(PropagatorEventType.FULL_PROPAGATION.getMask());
        checkVariable(duration, 0, 9);

        end.removeValue(10, Cause.Null);
        task.propagate(PropagatorEventType.FULL_PROPAGATION.getMask());
        checkVariable(duration, 0, 8);
    }


    @Test(groups = "1s", timeOut = 60000)
    public void testIncreaseDuration() throws ContradictionException {
        start.removeInterval(4, 5, Cause.Null);
        task.propagate(PropagatorEventType.FULL_PROPAGATION.getMask());
        checkVariable(duration, 2, 10);

        end.removeValue(5, Cause.Null);
        end.removeValue(6, Cause.Null);
        end.removeValue(7, Cause.Null);
        task.propagate(PropagatorEventType.FULL_PROPAGATION.getMask());
        checkVariable(duration, 5, 10);
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testBadDomainFilteringOK() throws ContradictionException {
        Task task = new Task(end, duration, start);
        task.propagate(PropagatorEventType.FULL_PROPAGATION.getMask());
        checkVariable(duration, 0, 0);
        checkVariable(start, 5, 5);
        checkVariable(end, 5, 5);
    }

    @Test(groups = "1s", timeOut = 60000, expectedExceptions = ContradictionException.class)
    public void testBadDomainFilteringKO() throws ContradictionException {
        IntVar start = model.intVar(5, 6);
        IntVar end = model.intVar(1, 2);
        task = new Task(start, duration, end);
        task.propagate(PropagatorEventType.FULL_PROPAGATION.getMask());
    }


    @Test(groups = "1s", timeOut = 60000)
    public void testUpdateStart() throws ContradictionException {
        duration.removeValue(10, Cause.Null);
        // we don't know which bound is updated
        checkVariable(start, 0, 5);
        checkVariable(end, 5, 10);
    }

    @Test(groups = "1s", timeOut = 60000, expectedExceptions = ContradictionException.class)
    public void testRemoveValueSameVariable() throws ContradictionException {
        IntVar start = model.intVar(-5, 0);
        IntVar durationAndEnd = model.intVar(10);
        Task task = new Task(start, durationAndEnd, durationAndEnd);
        start.removeValue(0, Cause.Null);
        task.propagate(PropagatorEventType.FULL_PROPAGATION.getMask());
    }

    @Test(groups = "1s", timeOut = 60000, expectedExceptions = ContradictionException.class)
    public void testNegativeDuration() throws ContradictionException {
        IntVar start = model.intVar(0);
        IntVar end = model.intVar(-5);
        IntVar duration = model.intVar(-5);
        Task task = new Task(start, duration, end);
        task.propagate(PropagatorEventType.FULL_PROPAGATION.getMask());
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testCumulativeConstraintKO() {
        Task[] tasks = new Task[2];
        IntVar[] heights = model.intVarArray(2, 50, 75);
        tasks[0] = new Task(model.intVar(0), model.intVar(20), model.intVar(20));
        tasks[1] = new Task(model.intVar(19), model.intVar(5), model.intVar(24));
        model.cumulative(tasks, heights, model.intVar(75)).post();
        assertEquals(model.getSolver().isSatisfied(), ESat.FALSE);
        assertFalse(model.getSolver().solve());
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testCumulativeConstraint() {
        Task[] tasks = new Task[3];
        IntVar[] heights = model.intVarArray(3, 73, 75);
        for (int i = 0; i < tasks.length; i++) {
            tasks[i] = new Task(model.intVar(0, 5, true), model.intVar(1, 5, true), model.intVar(0, 5, true));
        }
        model.cumulative(tasks, heights, model.intVar(74, 75)).post();
        int nbSol = 0;
        while (model.getSolver().solve()) {
            nbSol++;
            if (collide(tasks[0], tasks[1]) || collide(tasks[1], tasks[2]) || collide(tasks[0], tasks[2])) {
                System.err.println("Tasks overlapping :");
                for (Task task : tasks) {
                    System.err.println(task);
                }
                fail("Tasks overlapping");
            }
        }
        assertTrue(nbSol > 0);
    }

    /**
     * Detect tasks overlapping between two tasks
     *
     * @param one first task
     * @param two second check
     * @return if an overlapping exists between the tasks
     */
    private boolean collide(Task one, Task two) {
        return one.getStart().getValue() < two.getEnd().getValue() && one.getEnd().getValue() > two.getStart().getValue();
    }

    private void checkVariable(IntVar var, int lb, int ub) {
        assertEquals(var.getLB(), lb);
        assertEquals(var.getUB(), ub);
    }

    ///////////////////////////////////////////////////////////////
    /////////////////    Task constructors test    ////////////////
    ///////////////////////////////////////////////////////////////

    private static boolean sameTaskVars(Task t1, Task t2) {
        return t1.getEst() == t2.getEst() && t1.getLst() == t2.getLst()
                && t1.getDuration().getLB() == t2.getDuration().getLB() && t1.getDuration().getUB() == t2.getDuration().getUB()
                && t1.getEct() == t2.getEct() && t1.getLct() == t2.getLct();
    }

    @FunctionalInterface
    private interface TaskCreator {
        Task create();
    }

    private static Task[] createTasks(TaskCreator[] creators) {
        Task[] tasks = new Task[creators.length];
        for (int i = 0; i < tasks.length; i++) {
            tasks[i] = creators[i].create();
        }
        return tasks;
    }

    @FunctionalInterface
    private interface TaskTester {
        boolean test(Task task);
    }

    private void testTaskVars(Task[] tasks, boolean shouldHaveMonitor, TaskTester[] testers) {
        for (int i = 0; i < tasks.length; i++) {
            Assert.assertEquals(!tasks[i].isPassive(), shouldHaveMonitor);
            if (testers != null) {
                for (int j = 0; j < testers.length; j++) {
                    Assert.assertTrue(testers[j].test(tasks[i]));
                }
            }
            if (tasks[i] instanceof OptionalTask) {
                Assert.assertTrue(tasks[i].mayBePerformed());
                Assert.assertFalse(tasks[i].mustBePerformed());
            } else {
                Assert.assertTrue(tasks[i].mayBePerformed());
                Assert.assertTrue(tasks[i].mustBePerformed());
            }
            if (i > 0) {
                Assert.assertTrue(sameTaskVars(tasks[0], tasks[i]));
            }
        }
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testTaskConstructors() {
        Model m = new Model();
        int d = 2;
        boolean shouldHaveMonitor = false;

        // Task(Model m, int est, int lst, int d, int ect, int lct)
        TaskCreator[] creators = new TaskCreator[]{
                () -> new Task(m, 1, 10, 2, 0, 10),
                () -> new OptionalTask(m, 1, 10, 2, 0, 10),
                () -> new OptionalTask(m, 1, 10, 2, 0, 10, m.boolVar()),
                () -> m.taskVar(1, 10, 2, 0, 10),
                () -> m.taskVar(1, 10, 2, 0, 10, false),
                () -> m.taskVar(1, 10, 2, 0, 10, true),
                () -> m.taskVar(1, 10, 2, 0, 10, m.boolVar())
        };
        TaskTester[] testers = new TaskTester[]{
                t -> t.getEnd() instanceof IntAffineView,
                t -> t.getEst() == 1,
                t -> t.getLst() == 8,
                t -> t.getEct() == 3,
                t -> t.getLct() == 10
        };
        testTaskVars(createTasks(creators), shouldHaveMonitor, testers);

        shouldHaveMonitor = false;
        creators = new TaskCreator[]{
                () -> new Task(m, 0, 10, 2, 2, 12),
                () -> new OptionalTask(m, 0, 10, 2, 2, 12),
                () -> new OptionalTask(m, 0, 10, 2, 2, 12, m.boolVar()),
                () -> m.taskVar(0, 10, 2, 2, 12),
                () -> m.taskVar(0, 10, 2, 2, 12, false),
                () -> m.taskVar(0, 10, 2, 2, 12, true),
                () -> m.taskVar(0, 10, 2, 2, 12, m.boolVar())
        };
        testers = new TaskTester[]{
                t -> t.getEnd() instanceof IntAffineView,
                t -> t.getEst() == 0,
                t -> t.getLst() == 10,
                t -> t.getEct() == 2,
                t -> t.getLct() == 12
        };
        testTaskVars(createTasks(creators), shouldHaveMonitor, testers);

        // Task(IntVar s, int d)
        shouldHaveMonitor = false;
        creators = new TaskCreator[]{
                () -> new Task(m.intVar(0, 10), d),
                () -> new OptionalTask(m.intVar(0, 10), d),
                () -> new OptionalTask(m.intVar(0, 10), d, m.boolVar()),
                () -> m.taskVar(m.intVar(0, 10), d),
                () -> m.taskVar(m.intVar(0, 10), d, false),
                () -> m.taskVar(m.intVar(0, 10), d, true),
                () -> m.taskVar(m.intVar(0, 10), d, m.boolVar())
        };
        testers = null;
        testTaskVars(createTasks(creators), shouldHaveMonitor, testers);

        // Task(IntVar s, int d, IntVar e)
        shouldHaveMonitor = true;
        creators = new TaskCreator[]{
                () -> new Task(m.intVar(0, 10), d, m.intVar(0, 10)),
                () -> new OptionalTask(m.intVar(0, 10), d, m.intVar(0, 10)),
                () -> new OptionalTask(m.intVar(0, 10), d, m.intVar(0, 10), m.boolVar()),
                () -> m.taskVar(m.intVar(0, 10), d, m.intVar(0, 10)),
                () -> m.taskVar(m.intVar(0, 10), d, m.intVar(0, 10), false),
                () -> m.taskVar(m.intVar(0, 10), d, m.intVar(0, 10), true),
                () -> m.taskVar(m.intVar(0, 10), d, m.intVar(0, 10), m.boolVar())
        };
        testers = null;
        testTaskVars(createTasks(creators), shouldHaveMonitor, testers);

        shouldHaveMonitor = false;
        creators = new TaskCreator[]{
                () -> {IntVar s = m.intVar(0, 10); return new Task(s, d, m.offset(s, d));},
                () -> {IntVar s = m.intVar(0, 10); return new OptionalTask(s, d, m.offset(s, d));},
                () -> {IntVar s = m.intVar(0, 10); return new OptionalTask(s, d, m.offset(s, d), m.boolVar());},
                () -> {IntVar s = m.intVar(0, 10); return m.taskVar(s, d, m.offset(s, d));},
                () -> {IntVar s = m.intVar(0, 10); return m.taskVar(s, d, m.offset(s, d), false);},
                () -> {IntVar s = m.intVar(0, 10); return m.taskVar(s, d, m.offset(s, d), true);},
                () -> {IntVar s = m.intVar(0, 10); return m.taskVar(s, d, m.offset(s, d), m.boolVar());}
        };
        testers = null;
        testTaskVars(createTasks(creators), shouldHaveMonitor, testers);

        // Task(IntVar s, IntVar d, IntVar e)
        shouldHaveMonitor = true;
        creators = new TaskCreator[]{
                () -> new Task(m.intVar(0, 10), m.intVar(1, 5), m.intVar(0, 10)),
                () -> new OptionalTask(m.intVar(0, 10), m.intVar(1, 5), m.intVar(0, 10)),
                () -> new OptionalTask(m.intVar(0, 10), m.intVar(1, 5), m.intVar(0, 10), m.boolVar()),
                () -> m.taskVar(m.intVar(0, 10), m.intVar(1, 5), m.intVar(0, 10)),
                () -> m.taskVar(m.intVar(0, 10), m.intVar(1, 5), m.intVar(0, 10), false),
                () -> m.taskVar(m.intVar(0, 10), m.intVar(1, 5), m.intVar(0, 10), true),
                () -> m.taskVar(m.intVar(0, 10), m.intVar(1, 5), m.intVar(0, 10), m.boolVar())
        };
        testers = null;
        testTaskVars(createTasks(creators), shouldHaveMonitor, testers);

        shouldHaveMonitor = false;
        creators = new TaskCreator[]{
                () -> {IntVar s = m.intVar(0, 10); return new Task(s, m.intVar(d), m.offset(s, d));},
                () -> {IntVar s = m.intVar(0, 10); return new OptionalTask(s, m.intVar(d), m.offset(s, d));},
                () -> {IntVar s = m.intVar(0, 10); return new OptionalTask(s, m.intVar(d), m.offset(s, d), m.boolVar());},
                () -> {IntVar s = m.intVar(0, 10); return m.taskVar(s, m.intVar(d), m.offset(s, d));},
                () -> {IntVar s = m.intVar(0, 10); return m.taskVar(s, m.intVar(d), m.offset(s, d), false);},
                () -> {IntVar s = m.intVar(0, 10); return m.taskVar(s, m.intVar(d), m.offset(s, d), true);},
                () -> {IntVar s = m.intVar(0, 10); return m.taskVar(s, m.intVar(d), m.offset(s, d), m.boolVar());}
        };
        testers = null;
        testTaskVars(createTasks(creators), shouldHaveMonitor, testers);

        // taskVar(IntVar s, IntVar d)
        shouldHaveMonitor = true;
        creators = new TaskCreator[]{
                () -> {IntVar s = m.intVar(0, 10); return new Task(s, m.intVar(1, 5));},
                () -> {IntVar s = m.intVar(0, 10); return new OptionalTask(s, m.intVar(1, 5));},
                () -> {IntVar s = m.intVar(0, 10); return new OptionalTask(s, m.intVar(1, 5), m.boolVar());},
                () -> {IntVar s = m.intVar(0, 10); return m.taskVar(s, m.intVar(1, 5));},
                () -> {IntVar s = m.intVar(0, 10); return m.taskVar(s, m.intVar(1, 5), false);},
                () -> {IntVar s = m.intVar(0, 10); return m.taskVar(s, m.intVar(1, 5), true);},
                () -> {IntVar s = m.intVar(0, 10); return m.taskVar(s, m.intVar(1, 5), m.boolVar());}
        };
        testers = null;
        testTaskVars(createTasks(creators), shouldHaveMonitor, testers);

        shouldHaveMonitor = false;
        creators = new TaskCreator[]{
                () -> {IntVar s = m.intVar(0, 10); return new Task(s, m.intVar(2));},
                () -> {IntVar s = m.intVar(0, 10); return new OptionalTask(s, m.intVar(2));},
                () -> {IntVar s = m.intVar(0, 10); return new OptionalTask(s, m.intVar(2), m.boolVar());},
                () -> {IntVar s = m.intVar(0, 10); return m.taskVar(s, m.intVar(2));},
                () -> {IntVar s = m.intVar(0, 10); return m.taskVar(s, m.intVar(2), false);},
                () -> {IntVar s = m.intVar(0, 10); return m.taskVar(s, m.intVar(2), true);},
                () -> {IntVar s = m.intVar(0, 10); return m.taskVar(s, m.intVar(2), m.boolVar());}
        };
        testers = new TaskTester[]{
                t -> t.getEnd() instanceof IntAffineView
        };
        testTaskVars(createTasks(creators), shouldHaveMonitor, testers);
    }

    @Test(groups = "1s")
    public void testMonitor1() {
        Model model = new Model();
        IntVar first = model.intVar("first", new int[]{1, 2, 3, 4, 5});
        IntVar dur = model.intVar("dur", new int[]{1, 2, 4, 5});
        IntVar last = model.intVar("last", 5, 6);
        IntVar IV390 = model.intVar("IV390", 6);
        model.arithm(first, "+", dur, "=", last).post();
        new Task(first, dur, IV390).post();
        Solver s = model.getSolver();
        s.setSearch(Search.inputOrderLBSearch(last));  // <- for the issue
        Assert.assertTrue(s.solve());
    }

    @Test(groups = "1s")
    public void testMonitor2() {
        Model model = new Model();
        IntVar first = new BitsetIntVarImpl("first", new int[]{1, 2, 3, 4, 5}, model);
        IntVar dur = new BitsetIntVarImpl("dur", new int[]{1, 2, 4, 5}, model);
        IntVar last = model.intVar("last", 5, 6);
        IntVar IV390 = model.intVar("IV390", 6);
        model.arithm(first, "+", dur, "=", last).post();
        new Task(first, dur, IV390).post();
        Solver s = model.getSolver();
        s.setSearch(Search.inputOrderLBSearch(last));  // <- for the issue
        Assert.assertTrue(s.solve());
    }

    @Test(groups = "1s")
    public void testMonitorAndView() {
        Model model = new Model();
        IntVar first = model.offset(model.intVar("first", new int[]{1, 2, 3, 4, 5}), 2);
        IntVar dur = model.offset(model.intVar("dur", new int[]{1, 2, 4, 5}), 2);
        IntVar last = model.offset(model.intVar("last", 5, 6), 2);
        IntVar IV390 = model.offset(model.intVar("IV390", 6), 2);
        model.arithm(first, "+", dur, "=", last).post();
        new Task(first, dur, IV390).post();
        Solver s = model.getSolver();
        s.setSearch(Search.inputOrderLBSearch(last));  // <- for the issue
        Assert.assertTrue(s.solve());
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testScalarAndTaskBug1() {
        int[] coeffs = new int[]{3, -2,-1,-2};
        IntVar[] vars = new IntVar[4];
        vars[0] = model.intVar(8, 9);
        vars[1] = model.intVar(2, 4);
        vars[2] = model.intVar(new int[]{1,2,4,5,6});
        vars[3] = model.intVar(3, 5);
        model.scalar(vars, coeffs, "<=", 1).post();
        IntVar ee = model.intVar(4, 9);
        Task task = new Task(vars[3], vars[2], ee);
        model.getSolver().solve();
        Assert.assertEquals(model.getSolver().getSolutionCount(), 1);
        model.getSolver().reset();
        task.post();
        model.getSolver().solve();
        Assert.assertEquals(model.getSolver().getSolutionCount(), 0);
    }

    @DataProvider(name = "testForceToBe")
    public static Object[][] testForceToBeProvider() {
        return new Object[][] {{true, true, false}, {true, false, false}, {false, true, false}, {false, false, true}};
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testRemoveAllDurationsBut() {
        Task task1 = model.taskVar(model.intVar(0, 10), model.intVar(1, 10, true));
        Task task2 = model.taskVar(model.intVar(0, 10), model.intVar(1, 10, false));

        IntIterableBitSet durationDomain = new IntIterableBitSet();
        durationDomain.addAll(2, 4, 6, 8);
        try {
            task1.removeAllDurationsBut(durationDomain, Cause.Null);
            task2.removeAllDurationsBut(durationDomain, Cause.Null);

            Assert.assertEquals(TestUtils.getDomain(task1.getDuration()), new int[]{2, 3, 4, 5, 6, 7, 8});
            Assert.assertEquals(TestUtils.getDomain(task2.getDuration()), new int[]{2, 4, 6, 8});
        } catch(ContradictionException ex) {
            fail();
        }
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testOptionalTaskNotPerformedInCumulative1284() {
        for (int order = 0; order < 3; order++) {
            Model m = new Model();
            IntVar start = m.intVar("start", 0, 6);
            IntVar end = m.intVar("end", 0, 9);
            BoolVar performed = m.boolVar("performed");
            Task task = new OptionalTask(start, m.intVar(2), end, performed);
            m.cumulative(new Task[]{task}, new IntVar[]{m.intVar(1)}, m.intVar(1)).post();
            Solver s = m.getSolver();
            if (order == 1) {
                s.setSearch(Search.inputOrderLBSearch(performed, start, end));
            } else if (order == 2) {
                s.setSearch(Search.inputOrderLBSearch(start, end, performed));
            }
            int nbPerformed = 0;
            int nbNotPerformed = 0;
            while (s.solve()) {
                if (performed.getValue() == 1) {
                    Assert.assertEquals(end.getValue(), start.getValue() + 2);
                    nbPerformed++;
                } else {
                    nbNotPerformed++;
                }
            }
            Assert.assertEquals(nbPerformed, 7, "order " + order);
            Assert.assertTrue(nbNotPerformed > 0, "order " + order);
        }
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testOptionalRemoveAllDurationsBut() {
        OptionalTask task1 = model.taskVar(model.intVar(0, 10), model.intVar(1, 10, true), model.boolVar());
        OptionalTask task2 = model.taskVar(model.intVar(0, 10), model.intVar(1, 10, false), model.boolVar());
        OptionalTask task3 = model.taskVar(model.intVar(0, 10), 10, model.boolVar());
        OptionalTask task4 = model.taskVar(model.intVar(0, 10), model.intVar(new int[]{3, 5, 6, 7, 9}), model.boolVar());
        OptionalTask task5 = model.taskVar(model.intVar(0, 10), model.intVar(new int[]{3, 5, 7, 9}), model.boolVar());

        IntIterableBitSet durationDomain = new IntIterableBitSet();
        durationDomain.addAll(2, 4, 6, 8);
        try {
            task1.removeAllDurationsBut(durationDomain, Cause.Null);
            task2.removeAllDurationsBut(durationDomain, Cause.Null);
            task3.removeAllDurationsBut(durationDomain, Cause.Null);
            task4.removeAllDurationsBut(durationDomain, Cause.Null);
            task5.removeAllDurationsBut(durationDomain, Cause.Null);

            Assert.assertEquals(TestUtils.getDomain(task1.getDuration()), new int[]{2, 3, 4, 5, 6, 7, 8});
            Assert.assertEquals(TestUtils.getDomain(task2.getDuration()), new int[]{2, 4, 6, 8});
            Assert.assertEquals(TestUtils.getDomain(task4.getDuration()), new int[]{6});

            Assert.assertTrue(task1.mayBePerformed());
            Assert.assertTrue(task2.mayBePerformed());
            Assert.assertFalse(task3.mayBePerformed());
            Assert.assertTrue(task4.mayBePerformed());
            Assert.assertFalse(task5.mayBePerformed());
        } catch(ContradictionException ex) {
            fail();
        }
    }

    // This test will run 4 times since we have 5 parameters defined
    @Test(dataProvider = "testForceToBe")
    public void testForceToBe(boolean optional, boolean forceTo, boolean shouldFail) {
        try {
            Task t = optional ? model.taskVar(start, 10, model.boolVar()) : model.taskVar(start, 10);
            t.forceToBe(forceTo, Cause.Null);
            Assert.assertFalse(shouldFail);
            Assert.assertEquals(forceTo, t.mayBePerformed());
            Assert.assertEquals(forceTo, t.mustBePerformed());
        } catch (ContradictionException ex) {
            Assert.assertTrue(shouldFail);
        }
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testOptionalTaskIsEntailed1284() throws ContradictionException {
        IntVar start = model.intVar("start", 1);
        IntVar end = model.intVar("end", 2);
        BoolVar performed = model.boolVar("performed");
        Task task = new OptionalTask(start, model.intVar(2), end, performed);
        Assert.assertEquals(task.isEntailed(), ESat.UNDEFINED);
        model.getEnvironment().worldPush();
        performed.instantiateTo(0, Cause.Null);
        Assert.assertEquals(task.isEntailed(), ESat.TRUE);
        model.getEnvironment().worldPop();
        performed.instantiateTo(1, Cause.Null);
        Assert.assertEquals(task.isEntailed(), ESat.FALSE);
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testTasksAsPropagatorCanBeInSeveralConstraints() {
        int nbR = 3;
        int nbT = 25;
        int opt = 27;
        IntVar[] starts = new IntVar[nbT];
        IntVar[] durations = new IntVar[nbT];
        IntVar[] ends = new IntVar[nbT];
        IntVar[] resource = new IntVar[nbT];
        Task[] tasks = new Task[nbT];
        Model helper = new Model();
        for (int t = 0; t < nbT; t++) {
            starts[t] = helper.intVar("start_" + t, 0, 100);
            durations[t] = helper.intVar("duration_" + t, 3);
            ends[t] = starts[t].add(durations[t]).intVar();
            resource[t] = helper.intVar("resource_" + t, 0, nbR - 1);
            tasks[t] = new Task(starts[t], durations[t], ends[t]);
        }
        for (int r = 0; r < nbR; r++) {
            BoolVar[] isPresent = new BoolVar[nbT];
            for (int t = 0; t < nbT; t++) {
                isPresent[t] = helper.arithm(resource[t], "=", r).reify();
            }
            helper.cumulative(tasks, isPresent, helper.intVar(1)).post();
        }
        IntVar makespan = helper.max("makespan", ends);
        helper.setObjective(Model.MINIMIZE, makespan);
        helper.getSolver().limitTime("3s");

        while (helper.getSolver().solve()) {
        }
        Assert.assertTrue(helper.getSolver().getSolutionCount() > 0);
        Assert.assertEquals(helper.getSolver().getBestSolutionValue().intValue(), opt);
    }
}