/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.constraints.nary;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.SettingsBuilder;
import org.chocosolver.solver.constraints.Constraint;
import org.chocosolver.solver.constraints.nary.disjunctive.PropDisjunctiveTwoTasks;
import org.chocosolver.solver.constraints.nary.disjunctive.PropagatorDisjunctive;
import org.chocosolver.solver.constraints.nary.disjunctive.PropagatorDisjunctiveOptional;
import org.chocosolver.solver.constraints.unary.BooleanConstraint;
import org.chocosolver.solver.exception.ContradictionException;
import org.chocosolver.solver.search.strategy.Search;
import org.chocosolver.solver.search.strategy.selectors.values.IntDomainMin;
import org.chocosolver.solver.search.strategy.selectors.variables.Smallest;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.solver.variables.Task;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.chocosolver.solver.TestUtils.testBounds;

public class DisjunctiveTest {
    private static void listPartRec(List<List<Task>> res, Task[] allTasks, List<Task> current, int remainingSize) {
        if (remainingSize == 0) {
            res.add(current.stream().distinct().toList());
        } else {
            for (int i = 0; i < allTasks.length; ++i) {
                List<Task> next = new ArrayList<>(current);
                next.add(allTasks[i]);
                listPartRec(res, allTasks, next, remainingSize - 1);
            }
        }
    }

    private static List<List<Task>> generateAllParts(Task[] allTasks) {
        List<List<Task>> res = new ArrayList<>();
        for (int i = 0; i <= allTasks.length; ++i) {
            listPartRec(res, allTasks, List.of(), i);
        }
        return res.stream().distinct().toList();
    }

    @Test(groups = "1s", timeOut = 60000)
    public void testDisjunctiveCreator() {
        Model model = new Model();
        Task taskP = model.taskVar(model.intVar("start[0]", 0, 20), 5, false);
        Task taskP2 = model.taskVar(model.intVar("start[0]", 0, 20), 5, false);
        Task taskP3 = model.taskVar(model.intVar("start[0]", 0, 20), 5, false);
        Task taskO = model.taskVar(model.intVar("start[1]", 0, 20), 3, model.boolVar());
        Task taskO2 = model.taskVar(model.intVar("start[1]", 0, 20), 3, model.boolVar());
        Task taskU = model.taskVar(model.intVar("start[2]", 0, 20), 5, model.boolVar(false));
        Task[] allTasks = new Task[]{taskP, taskP2, taskP3, taskO, taskO2, taskU};

        List<List<Task>> allParts = generateAllParts(allTasks);
        Assert.assertEquals(allParts.size(), 1957);

        Task[][] tasksTrueConstraint = allParts.stream()
                                               .filter(l -> l.size() <= 1
                                                            || l.size() == 2 && l.contains(taskU))
                                               .map(l -> l.toArray(Task[]::new))
                                               .toArray(Task[][]::new);
        for (Task[] tasks : tasksTrueConstraint) {
            Constraint disjunctive = model.disjunctive(tasks);
            Assert.assertTrue(disjunctive instanceof BooleanConstraint);
            Assert.assertTrue(disjunctive.getPropagator(0) instanceof BooleanConstraint.PropBoolean propBoolean
                              && propBoolean.bool);
        }

        Task[][] tasksDisjunctiveTwoTasks = allParts.stream()
                                                    .filter(l -> l.size() == 2 && !l.contains(taskU)
                                                                 || l.size() == 3 && l.contains(taskU))
                                                    .map(l -> l.toArray(Task[]::new))
                                                    .toArray(Task[][]::new);
        for (Task[] tasks : tasksDisjunctiveTwoTasks) {
            Constraint disjunctive = model.disjunctive(tasks);
            Assert.assertEquals(disjunctive.getPropagators().length, 1);
            Assert.assertTrue(disjunctive.getPropagator(0) instanceof PropDisjunctiveTwoTasks);
        }

        Task[][] tasksDisjunctive = allParts.stream()
                                            .filter(l -> l.size() == 3 && !l.contains(taskU) || l.size() >= 4)
                                            .filter(l -> !l.contains(taskO) && !l.contains(taskO2))
                                            .map(l -> l.toArray(Task[]::new))
                                            .toArray(Task[][]::new);
        for (Task[] tasks : tasksDisjunctive) {
            Constraint disjunctive = model.disjunctive(tasks);
            Assert.assertEquals(disjunctive.getPropagators().length, 1);
            Assert.assertTrue(disjunctive.getPropagator(0) instanceof PropagatorDisjunctive);
        }

        Task[][] tasksDisjunctiveOptional = allParts.stream()
                                                    .filter(l -> l.size() == 3 && !l.contains(taskU)
                                                                 || l.size() >= 4)
                                                    .filter(l -> l.contains(taskO) || l.contains(taskO2))
                                                    .map(l -> l.toArray(Task[]::new))
                                                    .toArray(Task[][]::new);
        for (Task[] tasks : tasksDisjunctiveOptional) {
            Constraint disjunctive = model.disjunctive(tasks);
            Assert.assertEquals(disjunctive.getPropagators().length, 1);
            Assert.assertTrue(disjunctive.getPropagator(0) instanceof PropagatorDisjunctiveOptional);
        }
    }

    private void propagationTest(FilteringInstance filteringInstance) {
        Model model = new Model();
        Task[] tasks = new Task[filteringInstance.tasks().length];
        for (int i = 0; i < tasks.length; i++) {
            FilteringTask task = filteringInstance.tasks()[i];
            IntVar start = model.intVar("start[" + i + "]", task.est(), task.lct() - task.proc());
            IntVar dur = model.intVar("dur[" + i + "]", task.proc());
            IntVar end = model.intVar("end[" + i + "]", task.est() + task.proc(), task.lct());
            tasks[i] = new Task(start, dur, end);
        }

        model.disjunctive(tasks).post();

        try {
            model.getSolver().propagate();
        } catch (ContradictionException ex) {
            Assert.fail(ex.toString());
        }

        for (int i = 0; i < tasks.length; i++) {
            FilteringTask task = filteringInstance.tasks()[i];
            Assert.assertTrue(task.filteredEst() <= tasks[i].getEst());
            Assert.assertTrue(task.filteredLct() >= tasks[i].getLct());
        }
    }

    private record FilteringInstance(FilteringTask[] tasks){}
    private record FilteringTask(int est, int proc, int lct, int filteredEst, int filteredLct){}

    @DataProvider
    private FilteringInstance[] edgeFindingFilters() {
        return new FilteringInstance[]{
            new FilteringInstance(new FilteringTask[]{
                new FilteringTask(4, 4, 30, 18, 30),
                new FilteringTask(5, 3, 15, 5, 13),
                new FilteringTask(5, 3, 15, 5, 13),
                new FilteringTask(13, 5, 18, 13, 18)
            }),
            new FilteringInstance(new FilteringTask[]{
                new FilteringTask(45, 8, 62, 45, 54),
                new FilteringTask(18, 9, 39, 18, 39),
                new FilteringTask(21, 6, 46, 21, 39),
                new FilteringTask(17, 6, 46, 17, 39),
                new FilteringTask(36, 7, 46, 38, 46),
                new FilteringTask(47, 8, 62, 53, 62)
            })
        };
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "edgeFindingFilters")
    void testEdgeFinding(FilteringInstance filteringInstance) {
        propagationTest(filteringInstance);
    }

    @DataProvider
    private FilteringInstance[] notFirstNotLastFilters() {
        return new FilteringInstance[]{
            new FilteringInstance(new FilteringTask[]{
                new FilteringTask(0, 11, 25, 0, 25),
                new FilteringTask(1, 10, 27, 1, 27),
                new FilteringTask(4, 2, 20, 4, 17)
            })
        };
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "notFirstNotLastFilters")
    void testNotFirstNotLast(FilteringInstance filteringInstance) {
        propagationTest(filteringInstance);
    }

    @DataProvider
    private FilteringInstance[] detectablePrecedencesFilters() {
        return new FilteringInstance[]{
            new FilteringInstance(new FilteringTask[]{
                new FilteringTask(0, 5, 13, 0, 13),
                new FilteringTask(1, 5, 14, 1, 14),
                new FilteringTask(7, 3, 17, 10, 17)
            })
        };
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "detectablePrecedencesFilters")
    void testDetectablePrecedences(FilteringInstance filteringInstance) {
        propagationTest(filteringInstance);
    }

    @Test(groups = "1s", timeOut = 60000)
    void testDisjunctiveWithZeroDurationTasks() {
        Model model = new Model();
        Task task1 = model.taskVar(model.intVar("start[0]", 3, 3), 0);
        Task task2 = model.taskVar(model.intVar("start[1]", 0, 20), model.intVar("duration[1]", 5, 10), model.intVar("end[1]", 0, 20));
        Task task3 = model.taskVar(model.intVar("start[2]", 17, 17), 0);
        Task task4 = model.taskVar(model.intVar("start[3]", 23, 27), 5);
        Task task5 = model.taskVar(model.intVar("start[4]", 27, 27), 0);

        model.disjunctive(task1, task2, task3, task4, task5).post();
        task1.post();
        task2.post();
        task3.post();
        task4.post();
        task5.post();
        try {
            model.getSolver().propagate();

            testBounds(task2, 3, 12, 8, 17);
        } catch (ContradictionException ex) {
            Assert.fail();
        }

        while (model.getSolver().solve()) {
        }
        Assert.assertEquals(model.getSolver().getSolutionCount(), 45);
    }

    @Test(groups = "1s", timeOut = 60000)
    void testDisjunctiveWithZeroDurationTasksOptional() {
        Model model = new Model();
        Task task1 = model.taskVar(model.intVar("start[0]", 3, 3), 0);
        Task task2 = model.taskVar(model.intVar("start[1]", 0, 20), model.intVar("duration[1]", 5, 10), model.intVar("end[1]", 0, 20), true);
        Task task3 = model.taskVar(model.intVar("start[2]", 17, 17), 0);
        Task task4 = model.taskVar(model.intVar("start[3]", 23, 26), 5, true);
        Task task5 = model.taskVar(model.intVar("start[4]", 27, 27), 0);

        model.disjunctive(task1, task2, task3, task4, task5).post();
        task1.post();
        task2.post();
        task3.post();
        task4.post();
        task5.post();
        try {
            model.getSolver().propagate();

            testBounds(task2, 3, 12, 8, 17);
            Assert.assertTrue(task2.mayBePerformed());
            Assert.assertFalse(task2.mustBePerformed());

            Assert.assertFalse(task4.mayBePerformed());
        } catch (ContradictionException ex) {
            Assert.fail(ex.toString());
        }

        model.getSolver().setSearch(model.smallest(new Task[]{task2, task4}));
        while (model.getSolver().solve()) {
        }
        Assert.assertEquals(model.getSolver().getSolutionCount(), 46);
    }

    @DataProvider
    JsspInstance[] testJSSPInstances() {
        return new JsspInstance[]{jssp0, jssp1, jssp2, jssp3, ft06};
    }

    @Test(groups = "1s", timeOut = 60000, dataProvider = "testJSSPInstances")
    void testJSSP(JsspInstance instance) {
        Assert.assertEquals(createJsspModel(instance, false), instance.optimalMakespan());
        Assert.assertEquals(createJsspModel(instance, true), instance.optimalMakespan());
    }

    private int createJsspModel(JsspInstance instance, boolean lcg) {
        Model model = lcg ? new Model(SettingsBuilder.dev().setLCG(true)) : new Model();
        int size = instance.jobs().size() * instance.jobs().size();
        Task[] tasks = new Task[size];
        IntVar[] starts = new IntVar[size];
        int hor = 0;
        List<List<Task>> tasksByMachine = new ArrayList<>();
        for (int i = 0; i < instance.nbMachines(); i++) {
            tasksByMachine.add(new ArrayList<>());
        }
        for (int i = 0; i < instance.jobs().size(); i++) {
            for (int j = 0; j < instance.jobs().get(i).processingTime().length; j++) {
                hor += instance.jobs().get(i).processingTime()[j];
            }
        }
        int idxTask = 0;
        for (int k = 0; k < instance.jobs().size(); k++) {
            JsspJob job = instance.jobs().get(k);
            List<Task> tasksOfJob = new ArrayList<>();
            for (int i = 0; i < job.idMachine().length; i++) {
                int d = job.processingTime()[i];
                int idMachine = job.idMachine()[i];
                starts[idxTask] = model.intVar("start[" + k + "][" + i + "]", 0, hor - d);
                tasks[idxTask] = new Task(starts[idxTask], d);
                tasksOfJob.add(tasks[idxTask]);
                tasksByMachine.get(idMachine).add(tasks[idxTask]);
                idxTask++;
            }
            // precedence relations between job's activities
            for (int i = 0; i + 1 < tasksOfJob.size(); i++) {
                model.arithm(tasksOfJob.get(i).getEnd(), "<=", tasksOfJob.get(i + 1).getStart()).post();
            }
        }

        // resource management
        for (int i = 0; i < tasksByMachine.size(); i++) {
            model.disjunctive(tasksByMachine.get(i).toArray(Task[]::new)).post();
        }
        IntVar makespan = model.intVar("makespan", 0, hor);
        model.max(makespan, Arrays.stream(tasks).map(Task::getEnd).toArray(IntVar[]::new)).post();
        model.setObjective(false, makespan);
        model.getSolver().setSearch(Search.intVarSearch(new Smallest(), new IntDomainMin(), starts));

        int found = -1;
        while (model.getSolver().solve()) {
            found = ((IntVar) model.getObjective()).getValue();
        }
        return found;
    }

    private record JsspJob(int[] idMachine, int[] processingTime){}
    private record JsspInstance(int nbMachines, List<JsspJob> jobs, int optimalMakespan){}

    private static final JsspInstance ft06 = new JsspInstance(6, List.of(
        new JsspJob(new int[]{2, 0, 1, 3, 5, 4}, new int[]{1, 3, 6, 7, 3, 6}),
        new JsspJob(new int[]{1, 2, 4, 5, 0, 3}, new int[]{8, 5, 10, 10, 10, 4}),
        new JsspJob(new int[]{2, 3, 5, 0, 1, 4}, new int[]{5, 4, 8, 9, 1, 7}),
        new JsspJob(new int[]{1, 0, 2, 3, 4, 5}, new int[]{5, 5, 5, 3, 8, 9}),
        new JsspJob(new int[]{2, 1, 4, 5, 0, 3}, new int[]{9, 3, 5, 4, 3, 1}),
        new JsspJob(new int[]{1, 3, 5, 0, 4, 2}, new int[]{3, 3, 9, 10, 4, 1})
    ), 55);
    private static final JsspInstance jssp0 = new JsspInstance(4, List.of(
        new JsspJob(new int[]{3, 0, 1, 2}, new int[]{8, 6, 4, 2}),
        new JsspJob(new int[]{1, 0, 2, 3}, new int[]{8, 8, 4, 3}),
        new JsspJob(new int[]{1, 0, 2, 3}, new int[]{6, 2, 1, 4}),
        new JsspJob(new int[]{3, 1, 2, 0}, new int[]{3, 1, 4, 3})
    ), 29);
    private static final JsspInstance jssp1 = new JsspInstance(5, List.of(
        new JsspJob(new int[]{1, 2, 3, 4, 0}, new int[]{6, 8, 8, 3, 3}),
        new JsspJob(new int[]{4, 3, 2, 0, 1}, new int[]{1, 6, 6, 1, 9}),
        new JsspJob(new int[]{3, 4, 1, 2, 0}, new int[]{3, 6, 5, 5, 6}),
        new JsspJob(new int[]{1, 2, 0, 3, 4}, new int[]{5, 8, 3, 1, 4}),
        new JsspJob(new int[]{4, 2, 1, 3, 0}, new int[]{6, 4, 2, 2, 10})
    ), 43);
    private static final JsspInstance jssp2 = new JsspInstance(6, List.of(
        new JsspJob(new int[]{4, 1, 3, 2, 5, 0}, new int[]{5, 6, 2, 1, 4, 9}),
        new JsspJob(new int[]{2, 1, 4, 3, 5, 0}, new int[]{8, 9, 6, 9, 9, 8}),
        new JsspJob(new int[]{4, 1, 2, 5, 3, 0}, new int[]{4, 2, 2, 10, 5, 8}),
        new JsspJob(new int[]{4, 0, 5, 2, 1, 3}, new int[]{9, 6, 1, 6, 6, 1}),
        new JsspJob(new int[]{5, 2, 1, 4, 0, 3}, new int[]{3, 3, 4, 6, 6, 8}),
        new JsspJob(new int[]{4, 2, 3, 5, 0, 1}, new int[]{3, 10, 8, 7, 7, 8})
    ), 62);
    private static final JsspInstance jssp3 = new JsspInstance(3, List.of(
        new JsspJob(new int[]{2, 0, 1}, new int[]{5, 5, 9}),
        new JsspJob(new int[]{0, 1, 2}, new int[]{9, 2, 1}),
        new JsspJob(new int[]{2, 0, 1}, new int[]{2, 5, 3})
    ), 24);
}
