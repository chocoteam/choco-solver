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

import java.util.*;

import static org.chocosolver.solver.constraints.nary.cumulative.SchedulingUtils.intersect;

/**
 * Propagator for the Disjunctive constraint on non-optional tasks.
 * It uses: <ul>
 * <li>the Edge-Finding and Immediate Selections from Carlier et al. [Carlier1994]</li>
 * <li>the OverloadChecking, Detectable Precedences and Not-First/Not-Last algorithms from Vilim. [Vilim2004]</li>
 * </ul>
 *
 * <a href="https://doi.org/10.1016/0377-2217(94)90379-4">Carlier, J., Pinson, E.: Adjustment of heads and tails for the job-shop problem. In: European Journal of Operational Research, Volume 78, pp. 146-161 (1994).</a>
 * <br>
 * <a href="https://doi.org/10.1007/978-3-540-24664-0_23">Vilim, P.: O(n log(n)) Filtering Algorithms for Unary Resource Constraint. In: Integration of AI and OR Techniques in Constraint Programming for Combinatorial Optimization Problems, First International Conference, CPAIOR 2004, Nice, France, April 20-22, 2004, Proceedings. Ed. by Jean-Charles Régin and Michel Rueher. Vol. 3011. Lecture Notes in Computer Science. Springer, 2004, pp. 335–34 (2004).</a>
 *
 * @author Arthur Godet <arth.godet@gmail.com>
 * @since 18/03/2025
 */
public class PropagatorDisjunctive extends Propagator<IntVar> {
    private static IntVar[] extractIntVars(Task[] tasks) {
        ArrayList<IntVar> list = new ArrayList<>();
        for (int i = 0; i < tasks.length; i++) {
            list.add(tasks[i].getStart());
            list.add(tasks[i].getDuration());
            list.add(tasks[i].getEnd());
        }
        return list.toArray(IntVar[]::new);
    }

    private final boolean shouldRecomputePerformed;
    private final Task[] tasks;
    private final List<Integer> indexes;
    private final List<Task> performedTasks;
    private final List<Task> performedMirrorTasks;
    // For the Not-First/Not-Last rule: bounds at the beginning of the sweep and new lct values
    private final int[] lstBeforeNotLast;
    private final int[] lctBeforeNotLast;
    private final int[] lctAfterNotLast;
    // For algorithms of Vilim2004
    private final List<Integer> queue;
    private final ThetaTree tree;
    private final List<Integer> queue2;
    private final List<Integer> indexes2;
    private final ThetaTree tree2;
    // For algorithms of Carlier1994
    private final List<Integer> l1;
    private final List<Integer> l2;
    private final Map<Integer, Integer> newEst;
    private final Map<Integer, Integer> newLct;
    private final AscendantSetSearchTree ascendantSetSearchTree;
    private final AscendantSetSearchTree ascendantSetSearchTree2;

    public PropagatorDisjunctive(final Task[] tasks) {
        super(extractIntVars(tasks), PropagatorPriority.QUADRATIC, false);
        // For Carlier1994
        l1 = new ArrayList<>(tasks.length);
        l2 = new ArrayList<>(tasks.length);
        newEst = new HashMap<>(tasks.length);
        newLct = new HashMap<>(tasks.length);
        ascendantSetSearchTree = new AscendantSetSearchTree(tasks.length);
        // For Vilim2004
        queue = new ArrayList<>(tasks.length);
        tree = new ThetaTree(tasks.length);

        ascendantSetSearchTree2 = new AscendantSetSearchTree(tasks.length);
        queue2 = new ArrayList<>(tasks.length);
        indexes2 = new ArrayList<>(tasks.length);
        tree2 = new ThetaTree(tasks.length);

        this.tasks = tasks;
        this.lstBeforeNotLast = new int[tasks.length];
        this.lctBeforeNotLast = new int[tasks.length];
        this.lctAfterNotLast = new int[tasks.length];
        this.indexes = new ArrayList<>(tasks.length);
        this.performedTasks = new ArrayList<>(tasks.length);
        this.performedMirrorTasks = new ArrayList<>(tasks.length);

        boolean recompute = false;
        for (int i = 0; i < tasks.length; i++) {
            if (tasks[i].mayBePerformed() && !tasks[i].mustBePerformed()) { // OptionalTask
                recompute = true;
                break;
            }
        }
        this.shouldRecomputePerformed = recompute;
    }

    private boolean immediateSelections(final List<Task> tasks) throws ContradictionException {
        if (tasks.isEmpty()) {
            return false;
        }
        l1.clear();
        l2.clear();
        for (int i = 0; i < tasks.size(); i++) {
            l1.add(i);
            l2.add(i);
        }
        l1.sort(Comparator.comparingInt(i -> -tasks.get(i).getLst())); // sort by decreasing lst
        l2.sort(Comparator.comparingInt(i -> -tasks.get(i).getEct())); // sort by decreasing ect
        int i1 = 0;
        int i2 = 0;

        boolean hasFiltered = false;
        newEst.clear();
        newLct.clear();
        while (i1 < l1.size() && i2 < l2.size()) {
            Task t1 = tasks.get(l1.get(i1));
            Task t2 = tasks.get(l2.get(i2));
            if (t1.equals(t2) || t2.getEst() + t2.getMinDuration() + t1.getMinDuration() <= t1.getLct()) { // t2.ect <= t1.lst
                // Update i1
                i1++;
            } else {
                // task at i2 is after all tasks at i1 and after
                for (int j = i1; j < l1.size(); j++) {
                    // tj.end <= t2.start
                    if (l1.get(j) != l2.get(i2)) {
                        newEst.putIfAbsent(l2.get(i2), tasks.get(l1.get(j)).getEct());
                        newEst.put(l2.get(i2), Math.max(newEst.get(l2.get(i2)), tasks.get(l1.get(j)).getEct()));
                        newLct.putIfAbsent(l1.get(j), t2.getLst());
                        newLct.put(l1.get(j), Math.min(newLct.get(l1.get(j)), t2.getLst()));
                    }
                }
                // Update i2
                i2++;
            }
        }
        for (Map.Entry<Integer, Integer> entry : newEst.entrySet()) {
            hasFiltered |= tasks.get(entry.getKey()).updateEst(entry.getValue(), this);
        }
        for (Map.Entry<Integer, Integer> entry : newLct.entrySet()) {
            hasFiltered |= tasks.get(entry.getKey()).updateLct(entry.getValue(), this);
        }
        return hasFiltered;
    }

    private boolean edgeFinding(final List<Task> tasks, final AscendantSetSearchTree ascendantSetSearchTree) throws ContradictionException {
        return ascendantSetSearchTree.adjust(tasks, this);
    }

    private void overloadChecking() throws ContradictionException {
        tree.init(performedTasks);
        indexes.sort(Comparator.comparingInt(i -> performedTasks.get(i).getLct()));
        for (int k = 0; k < indexes.size(); k++) {
            int id = indexes.get(k);
            tree.add(id);
            if (tree.getEct() > performedTasks.get(id).getLct()) {
                fails();
            }
        }
    }

    private boolean notFirstNotLast(
            final List<Task> tasks,
            final ThetaTree tree,
            final List<Integer> queue,
            final List<Integer> indexes
    ) throws ContradictionException {
        tree.init(tasks);
        queue.sort(Comparator.comparingInt(i -> tasks.get(i).getLst()));
        int q = 0;
        indexes.sort(Comparator.comparingInt(i -> tasks.get(i).getLct()));
        boolean hasFiltered = false;
        saveBoundsForNotLast(tasks);
        for (int k = 0; k < indexes.size(); k++) {
            final int id = indexes.get(k);
            while (q < queue.size() && lctBeforeNotLast[id] > lstBeforeNotLast[queue.get(q)]) {
                tree.add(queue.get(q++));
            }
            if (tree.isPresent(id) && tree.getEctWithout(id) > lstBeforeNotLast[id]) {
                lctAfterNotLast[id] = Math.min(lctAfterNotLast[id], lstBeforeNotLast[queue.get(q - 1)]);
            }
        }
        for (int i = 0; i < tasks.size(); i++) {
            if (hasNewLct(i)) {
                hasFiltered |= tasks.get(i).updateLct(lctAfterNotLast[i], this);
            }
        }
        return hasFiltered;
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

    private boolean detectablePrecedences(
            final List<Task> tasks,
            final ThetaTree tree,
            final List<Integer> queue,
            final List<Integer> indexes
    ) throws ContradictionException {
        boolean hasFiltered = false;
        tree.init(tasks);
        queue.sort(Comparator.comparingInt(i -> tasks.get(i).getLst()));
        int q = 0;
        indexes.sort(Comparator.comparingInt(i -> tasks.get(i).getEct()));
        for (int k = 0; k < indexes.size(); k++) {
            final int id = indexes.get(k);
            while (q < queue.size() && tasks.get(id).getEct() > tasks.get(queue.get(q)).getLst()) {
                tree.add(queue.get(q++));
            }
            int ect = tree.getEct();
            if (tree.isPresent(id)) {
                ect = tree.getEctWithout(id);
            }
            hasFiltered |= tasks.get(id).updateEst(ect, this);
        }
        return hasFiltered;
    }

    private void computeMustBePerformedTasks() {
        if (shouldRecomputePerformed || model.getSolver().getNodeCount() == 0) {
            indexes.clear();
            performedTasks.clear();
            performedMirrorTasks.clear();
            queue.clear();
            queue2.clear();
            indexes2.clear();
            for (int i = 0; i < tasks.length; i++) {
                if (tasks[i].mustBePerformed()) {
                    indexes.add(performedTasks.size());
                    performedTasks.add(tasks[i]);
                    performedMirrorTasks.add(tasks[i].getMirror());
                    int idx = queue.size();
                    queue.add(idx);
                    queue2.add(idx);
                    indexes2.add(idx);
                }
            }
        }
    }

    @Override
    public void propagate(int evtmask) throws ContradictionException {
        computeMustBePerformedTasks();
        boolean hasFiltered = true;
        while (hasFiltered) {
            while (hasFiltered) {
                while (hasFiltered) {
                    while (hasFiltered) {
                        overloadChecking();
                        hasFiltered = detectablePrecedences(performedTasks, tree, queue, indexes)
                                      || detectablePrecedences(performedMirrorTasks, tree2, queue2, indexes2);
                    }
                    hasFiltered = notFirstNotLast(performedTasks, tree, queue, indexes)
                                  || notFirstNotLast(performedMirrorTasks, tree2, queue2, indexes2);
                }
                hasFiltered = edgeFinding(performedTasks, ascendantSetSearchTree) || edgeFinding(performedMirrorTasks, ascendantSetSearchTree2);
            }
            hasFiltered = immediateSelections(performedTasks);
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
}
