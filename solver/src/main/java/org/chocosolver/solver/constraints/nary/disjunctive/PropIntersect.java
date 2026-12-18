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
import org.chocosolver.solver.variables.events.IntEventType;
import org.chocosolver.solver.variables.events.PropagatorEventType;
import org.chocosolver.util.ESat;

import static org.chocosolver.solver.constraints.nary.cumulative.SchedulingUtils.intersect;
import static org.chocosolver.solver.constraints.nary.disjunctive.PropDisjunctiveTwoTasks.filterDisjunction;

/**
 * Intersect constraint such that intersect(task1, task2, intersection) is true iff at least one of the two tasks is not performed,
 * or the two tasks are in disjunction and intersection = 0,
 * or the two tasks are intersecting by exactly intersection time units.
 *
 * @author Arthur Godet <arth.godet@gmail.com>
 * @since 05/01/2024
 */
public class PropIntersect extends Propagator<IntVar> {
    private static IntVar[] getVars(Task task1, Task task2, IntVar intersection) {
        IntVar[] vars = new IntVar[9];
        int k = 0;
        vars[k++] = task1.getStart();
        vars[k++] = task1.getDuration();
        vars[k++] = task1.getEnd();
        vars[k++] = task1.getPerformed();
        vars[k++] = task2.getStart();
        vars[k++] = task2.getDuration();
        vars[k++] = task2.getEnd();
        vars[k++] = task2.getPerformed();
        vars[k] = intersection;
        return vars;
    }

    private final Task task1;
    private final Task task2;
    private final IntVar intersection;

    public PropIntersect(Task task1, Task task2, IntVar intersection) {
        super(getVars(task1, task2, intersection), PropagatorPriority.LINEAR, true);
        this.task1 = task1;
        this.task2 = task2;
        this.intersection = intersection;
    }

    @Override
    public int getPropagationConditions(int idx) {
        if (idx == 8) { // intersection
            return IntEventType.boundAndInst();
        } else if (idx % 4 == 0) { // start
            return IntEventType.lowerBoundAndInst();
        } else if (idx % 4 == 1) { // duration
            return IntEventType.upperBoundAndInst();
        } else if (idx % 4 == 2) { // end
            return IntEventType.upperBoundAndInst();
        } else { // performed
            return IntEventType.lowerBoundAndInst();
        }
    }

    @Override
    public void propagate(int idxVarInProp, int mask) throws ContradictionException {
        if ((task1.mustBePerformed() && task2.mustBePerformed()) ||
            (intersection.getLB() > 0 || intersection.getUB() == 0)) {
            // to filter either the intersection variables, either the tasks
            forcePropagate(PropagatorEventType.CUSTOM_PROPAGATION);
        }
    }

    @Override
    public void propagate(int evtmask) throws ContradictionException {
        if (PropagatorEventType.isFullPropagation(evtmask)) {
            intersection.updateLowerBound(0, this);
        }
        if (!task1.mayBePerformed() || !task2.mayBePerformed()) {
            setPassive();
            return;
        }
        if (intersection.getUB() == 0 && (task1.getMaxDuration() > 0 && task2.getMaxDuration() > 0)) {
            if (task1.getLst() < task2.getEct()) { // task1 before task2
                filterDisjunction(task1, task2, this);
            } else if (task2.getLst() < task1.getEct()) { // task2 before task1
                filterDisjunction(task2, task1, this);
            }
        } else if (intersection.getLB() > 0) {
            boolean hasFiltered;
            do {
                hasFiltered = filterTaskWithIntersection(task1, task2);
                hasFiltered |= filterTaskWithIntersection(task2, task1);
            } while (hasFiltered);
        }
        if (task1.mustBePerformed() && task2.mustBePerformed()) {
            intersection.updateUpperBound(task1.getMaxDuration(), this);
            intersection.updateUpperBound(task2.getMaxDuration(), this);
            int lb = Math.max(0, Math.min(task1.getEct(), task2.getEct()) - Math.max(task1.getLst(), task2.getLst()));
            int ub = Math.max(0, Math.min(task1.getLct(), task2.getLct()) - Math.max(task1.getEst(), task2.getEst()));
            intersection.updateBounds(lb, ub, this);
            if (includes(task1, task2) || includes(task2, task1)) {
                intersection.updateLowerBound(Math.min(task1.getDuration().getLB(), task2.getDuration().getLB()), this);
            }
        }
    }

    private boolean includes(Task t1, Task t2) {
        return t1.getLst() <= t2.getEst() && t2.getLct() <= t1.getEct();
    }

    private boolean filterTaskWithIntersection(Task toFilter, Task otherTask) throws ContradictionException {
        boolean hasFiltered = false;
        if (otherTask.mustBePerformed()) {
            hasFiltered = toFilter.updateEst(otherTask.getEst() + intersection.getLB() - toFilter.getMaxDuration(),
                                             this);
            hasFiltered |= toFilter.updateLct(otherTask.getLct() - intersection.getLB() + toFilter.getMaxDuration(),
                                              this);
        }
        return hasFiltered;
    }

    @Override
    public ESat isEntailed() {
        if (!task1.mayBePerformed() || !task2.mayBePerformed()) {
            return ESat.TRUE;
        } else if (!isCompletelyInstantiated()) {
            return ESat.UNDEFINED;
        } else {
            if (intersection.getValue() > 0) {
                int startIntersection = Math.max(task1.getEst(), task2.getEst());
                int endIntersection = Math.min(task1.getLct(), task2.getLct());
                if (intersection.getValue() != endIntersection - startIntersection) {
                    return ESat.FALSE;
                }
            } else {
                if (task1.getMinDuration() != 0 && task2.getMinDuration() != 0 && intersect(task1, task2)) {
                    return ESat.FALSE;
                }
            }
            return ESat.TRUE;
        }
    }
}
