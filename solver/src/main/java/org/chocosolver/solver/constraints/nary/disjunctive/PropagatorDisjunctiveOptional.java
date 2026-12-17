/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.constraints.nary.disjunctive;

import org.chocosolver.solver.constraints.Propagator;
import org.chocosolver.solver.constraints.PropagatorPriority;
import org.chocosolver.solver.exception.ContradictionException;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.solver.variables.Task;
import org.chocosolver.util.ESat;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static org.chocosolver.solver.constraints.nary.cumulative.SchedulingUtils.intersect;
import static org.chocosolver.solver.constraints.nary.disjunctive.PropDisjunctiveTwoTasks.filterDisjunctive;

/**
 * Propagator for the Disjunctive constraint on optional tasks.
 * It uses: <ul>
 * <li>the OverloadChecking, Edge-Finding, Detectable Precedences and Not-First/Not-Last algorithms from Vilim. [VilimBC2004]</li>
 * </ul>
 *
 * <a href="https://doi.org/10.1007/978-3-540-30201-8_8">Vilim, P., Bartak, R., Cepek, O.: Unary Resource Constraint with Optional Activities. In: Principles and Practice of Constraint Programming - CP 2004, 10th International Conference, CP 2004, Toronto, Canada, September 27 - October 1, 2004, Proceedings. Ed. by Mark Wallace. Vol. 3258. Lecture 35 Notes in Computer Science. Springer, 2004, pp. 62–76</a>
 *
 * @author Arthur Godet <arth.godet@gmail.com>
 * @since 18/03/2025
 */
public class PropagatorDisjunctiveOptional extends Propagator<IntVar> {
    private static IntVar[] extractIntVars(Task[] tasks) {
        ArrayList<IntVar> list = new ArrayList<>();
        for (int i = 0; i < tasks.length; i++) {
            list.add(tasks[i].getStart());
            list.add(tasks[i].getDuration());
            list.add(tasks[i].getEnd());
            list.add(tasks[i].getPerformed());
        }
        return list.toArray(IntVar[]::new);
    }

    private final boolean shouldRecomputePerformed;
    private final Task[] tasks;
    private final List<Integer> indexes;
    private final List<Task> performedTasks;
    private final List<Task> performedMirrorTasks;
    private final List<Task> performedAndOptionalTasks;
    private final List<Task> performedAndOptionalMirrorTasks;
    private final List<Integer> indexesWithOptional;
    // For the Not-First/Not-Last rule: bounds at the beginning of the sweep and new lct values
    private final int[] lstBeforeNotLast;
    private final int[] lctBeforeNotLast;
    private final int[] lctAfterNotLast;
    // For algorithms of VilimBC2004
    private final List<Integer> queueOptional;
    private final ThetaLambdaTree thetaLambdaTree;

    public PropagatorDisjunctiveOptional(final Task[] tasks) {
        super(extractIntVars(tasks), PropagatorPriority.QUADRATIC, false);
        // For VilimBC2004
        queueOptional = new ArrayList<>(tasks.length);
        thetaLambdaTree = new ThetaLambdaTree(tasks.length);

        this.tasks = tasks;
        this.lstBeforeNotLast = new int[tasks.length];
        this.lctBeforeNotLast = new int[tasks.length];
        this.lctAfterNotLast = new int[tasks.length];
        this.indexes = new ArrayList<>(tasks.length);
        this.performedTasks = new ArrayList<>(tasks.length);
        this.performedMirrorTasks = new ArrayList<>(tasks.length);
        this.performedAndOptionalTasks = new ArrayList<>(tasks.length);
        this.performedAndOptionalMirrorTasks = new ArrayList<>(tasks.length);
        this.indexesWithOptional = new ArrayList<>(tasks.length);

        boolean recompute = false;
        for (int i = 0; i < tasks.length; i++) {
            if (tasks[i].mayBePerformed()) {
                indexesWithOptional.add(performedAndOptionalTasks.size());
                performedAndOptionalTasks.add(tasks[i]);
                performedAndOptionalMirrorTasks.add(tasks[i].getMirror());
                if (tasks[i].mustBePerformed()) {
                    indexes.add(performedTasks.size());
                    performedTasks.add(tasks[i]);
                    performedMirrorTasks.add(tasks[i].getMirror());
                } else {
                    recompute = true;
                }
            }
        }
        this.shouldRecomputePerformed = recompute;
    }

    private boolean edgeFinding(List<Task> tasks) throws ContradictionException {
        boolean hasFiltered = false;
        queueOptional.clear();
        for (int i = 0; i < tasks.size(); i++) {
            if (tasks.get(i).mustBePerformed()) {
                queueOptional.add(i);
            }
        }
        if (queueOptional.isEmpty()) {
            return false;
        }
        thetaLambdaTree.init(tasks, true);
        queueOptional.sort(Comparator.comparingInt(i -> -tasks.get(i).getLct()));
        int q = 0;
        int j = queueOptional.get(q);
        int i;
        while (q + 1 < queueOptional.size()) {
            if (thetaLambdaTree.getEct() > tasks.get(j).getLct()) {
                fails();
            }
            thetaLambdaTree.removeFromThetaAndAddToLambda(j);
            j = queueOptional.get(++q);
            while (thetaLambdaTree.getEctLambda() > tasks.get(j).getLct()) {
                i = thetaLambdaTree.getResponsibleEctLambda();
                hasFiltered |= tasks.get(i).updateEst(thetaLambdaTree.getEct(), this);
                thetaLambdaTree.removeFromLambda(i);
            }
        }
        return hasFiltered;
    }

    private void overloadChecking() throws ContradictionException {
        thetaLambdaTree.init(performedAndOptionalTasks);
        indexesWithOptional.sort(Comparator.comparingInt(i -> performedAndOptionalTasks.get(i).getLct()));
        for (int k = 0; k < indexesWithOptional.size(); k++) {
            int id = indexesWithOptional.get(k);
            if (performedAndOptionalTasks.get(id).mayBePerformed()) {
                if (!performedAndOptionalTasks.get(id).mustBePerformed()) { // task is optional
                    thetaLambdaTree.addToLambda(id);
                } else {
                    thetaLambdaTree.add(id);
                    if (thetaLambdaTree.getEct() > performedAndOptionalTasks.get(id).getLct()) {
                        fails();
                    }
                }
                while (thetaLambdaTree.getEctLambda() > performedAndOptionalTasks.get(id).getLct()) {
                    int o = thetaLambdaTree.getResponsibleEctLambda();
                    performedAndOptionalTasks.get(o).forceToBeUnperformed(this);
                    thetaLambdaTree.removeFromLambda(o);
                }
            }
        }
    }

    private boolean detectablePrecedences(List<Task> tasks) throws ContradictionException {
        boolean hasFiltered = false;
        thetaLambdaTree.init(tasks);
        queueOptional.clear();
        for (int i = 0; i < tasks.size(); i++) {
            if (tasks.get(i).mustBePerformed()) {
                queueOptional.add(i);
            }
        }
        queueOptional.sort(Comparator.comparingInt(i -> tasks.get(i).getLst()));
        int q = 0;
        indexesWithOptional.sort(Comparator.comparingInt(i -> tasks.get(i).getEct()));
        for (int k = 0; k < indexesWithOptional.size(); k++) {
            int id = indexesWithOptional.get(k);
            while (q < queueOptional.size() && tasks.get(id).getEct() > tasks.get(queueOptional.get(q)).getLst()) {
                if (tasks.get(id).mustBePerformed()) {
                    thetaLambdaTree.add(queueOptional.get(q++));
                } else if (tasks.get(id).mayBePerformed()) {
                    thetaLambdaTree.addToLambda(queueOptional.get(q++));
                } else {
                    q++;
                }
            }
            int ect = thetaLambdaTree.getEctWithout(id);
            if (tasks.get(id).mustBePerformed()) {
                hasFiltered |= tasks.get(id).updateEst(ect, this);
                boolean isPresent = thetaLambdaTree.isPresent(id);
                thetaLambdaTree.remove(id);
                while (thetaLambdaTree.getEctLambda() > tasks.get(id).getLst()
                       && tasks.get(thetaLambdaTree.getResponsibleEctLambda()).mayBePerformed()) {
                    int o = thetaLambdaTree.getResponsibleEctLambda();
                    performedAndOptionalTasks.get(o).forceToBeUnperformed(this);
                    thetaLambdaTree.removeFromLambda(o);
                }
                if (isPresent) {
                    thetaLambdaTree.add(id);
                }
            }
        }
        return hasFiltered;
    }

    private boolean notFirstNotLast(List<Task> tasks) throws ContradictionException {
        boolean hasFiltered = false;
        thetaLambdaTree.init(tasks);
        queueOptional.clear();
        for (int i = 0; i < tasks.size(); i++) {
            if (tasks.get(i).mustBePerformed()) {
                queueOptional.add(i);
            }
        }
        queueOptional.sort(Comparator.comparingInt(i -> tasks.get(i).getLst()));
        int q = 0;
        indexes.sort(Comparator.comparingInt(i -> tasks.get(i).getLct()));
        saveBoundsForNotLast(tasks);
        for (int k = 0; k < indexes.size(); k++) {
            int id = indexes.get(k);
            while (q < queueOptional.size() && lctBeforeNotLast[id] > lstBeforeNotLast[queueOptional.get(q)]) {
                thetaLambdaTree.add(queueOptional.get(q++));
            }
            if (thetaLambdaTree.isPresent(id) && thetaLambdaTree.getEctWithout(id) > lstBeforeNotLast[id]) {
                lctAfterNotLast[id] = Math.min(lctAfterNotLast[id], lstBeforeNotLast[queueOptional.get(q - 1)]);
            }
        }
        for (int i = 0; i < tasks.size(); i++) {
            if (hasNewLct(i)) {
                hasFiltered |= tasks.get(i).updateLct(lctAfterNotLast[i], this);
            }
        }
        return hasFiltered;
    }

    private boolean filterTwoByTwo() throws ContradictionException {
        boolean hasFiltered = false;
        for (int i = 0; i < tasks.length; ++i) {
            Task taski = tasks[i];
            if (!taski.mayBePerformed()) {
                continue;
            }
            for (int j = i + 1; j < tasks.length; ++j) {
                Task taskj = tasks[j];
                if (!taskj.mayBePerformed()) {
                    continue;
                }
                hasFiltered |= filterDisjunctive(taski, taskj, this);
            }
        }
        return hasFiltered;
    }

    @Override
    public void propagate(int evtmask) throws ContradictionException {
        computeMustBePerformedTasks();
        boolean hasFiltered = true;
        while (hasFiltered) {
            while (hasFiltered) {
                while (hasFiltered) {
                    hasFiltered = filterTwoByTwo();
                    overloadChecking();
                    hasFiltered |= detectablePrecedences(performedAndOptionalTasks);
                    hasFiltered |= detectablePrecedences(performedAndOptionalMirrorTasks);
                }
                hasFiltered = notFirstNotLast(performedAndOptionalTasks);
                hasFiltered |= notFirstNotLast(performedAndOptionalMirrorTasks);
            }
            hasFiltered = edgeFinding(performedTasks);
            hasFiltered |= edgeFinding(performedMirrorTasks);
        }
    }

    @Override
    public ESat isEntailed() {
        for (int i = 0; i < tasks.length; ++i) {
            if (!tasks[i].mayBePerformed()) {
                continue;
            } else if (!tasks[i].isInstantiated()) {
                return ESat.UNDEFINED;
            }
            for (int j = i + 1; j < tasks.length; ++j) {
                if (!tasks[j].isInstantiated()) {
                    return ESat.UNDEFINED;
                } else if (tasks[j].mustBePerformed() && intersect(tasks[i], tasks[j])) {
                    return ESat.FALSE;
                }
            }
        }
        return ESat.TRUE;
    }

    /**
     * Stores the lst and lct of the tasks before a Not-First/Not-Last sweep, see {@link #hasNewLct(int)}.
     *
     * @param tasks the tasks of the sweep
     */
    private void saveBoundsForNotLast(List<Task> tasks) {
        for (int i = 0; i < tasks.size(); i++) {
            lstBeforeNotLast[i] = tasks.get(i).getLst();
            lctBeforeNotLast[i] = tasks.get(i).getLct();
            lctAfterNotLast[i] = lctBeforeNotLast[i];
        }
    }

    /**
     * Returns true iff the Not-Last rule found a new lct for the i-th task of the sweep.
     * <p>
     * The Not-Last rule sets lct'_i = max{lst_j : j in Theta \ {i}}, where the max is read on the last task added to Theta
     * (Theta is built in increasing order of lst). This requires that the bounds do not change during the sweep: new
     * values are stored in {@link #lctAfterNotLast} and applied once the sweep is over [Vilim2004]. Updating a task during the
     * sweep would decrease the lst of a task already in Theta, and the computed lct could remove solutions.
     *
     * @param i index of the task in the sweep
     * @return true iff a new lct was found for the i-th task
     */
    private boolean hasNewLct(int i) {
        return lctAfterNotLast[i] < lctBeforeNotLast[i];
    }

    private void computeMustBePerformedTasks() {
        if (shouldRecomputePerformed || model.getSolver().getNodeCount() == 0) {
            indexes.clear();
            indexesWithOptional.clear();
            performedTasks.clear();
            performedMirrorTasks.clear();
            performedAndOptionalTasks.clear();
            performedAndOptionalMirrorTasks.clear();
            for (int i = 0; i < tasks.length; i++) {
                if (tasks[i].mayBePerformed()) {
                    indexesWithOptional.add(performedAndOptionalTasks.size());
                    performedAndOptionalTasks.add(tasks[i]);
                    performedAndOptionalMirrorTasks.add(tasks[i].getMirror());
                    if (tasks[i].mustBePerformed()) {
                        indexes.add(performedTasks.size());
                        performedTasks.add(tasks[i]);
                        performedMirrorTasks.add(tasks[i].getMirror());
                    }
                }
            }
        }
    }
}
