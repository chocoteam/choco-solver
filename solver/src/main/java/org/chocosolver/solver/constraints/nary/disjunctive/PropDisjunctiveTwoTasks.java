/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.constraints.nary.disjunctive;

import org.chocosolver.sat.Reason;
import org.chocosolver.solver.ICause;
import org.chocosolver.solver.constraints.Explained;
import org.chocosolver.solver.constraints.Propagator;
import org.chocosolver.solver.constraints.PropagatorPriority;
import org.chocosolver.solver.exception.ContradictionException;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.solver.variables.Task;
import org.chocosolver.solver.variables.events.IntEventType;
import org.chocosolver.util.ESat;

import static org.chocosolver.solver.constraints.nary.cumulative.SchedulingUtils.intersect;

/**
 * Disjunctive propagator for only two tasks. It ensures that: <ul>
 *     <li>either the two tasks are in disjunction</li>
 *     <li>either at least one of the tasks is not performed</li>
 * </ul>
 *
 * @author Arthur Godet <arth.godet@gmail.com>
 * @since 31/12/2023
 */
@Explained
public class PropDisjunctiveTwoTasks extends Propagator<IntVar> {
    public static boolean filterDisjunction(Task before, Task after, ICause cause) throws ContradictionException {
        boolean hasFiltered = false;
        if (after.mustBePerformed()) {
            hasFiltered |= before.updateLct(after.getLst(), cause);
        }
        if (before.mustBePerformed()) {
            hasFiltered |= after.updateEst(before.getEct(), cause);
        }
        return hasFiltered;
    }

    public static boolean filterDisjunctive(Task task1, Task task2, ICause cause) throws ContradictionException {
        if (intersect(task1, task2)) {
            if (task1.mustBePerformed()) {
                return task2.forceToBeUnperformed(cause);
            } else if (task2.mustBePerformed()) {
                return task1.forceToBeUnperformed(cause);
            }
        } else if (task1.getLst() < task2.getEct()) { // task1 before task2
            return filterDisjunction(task1, task2, cause);
        } else if (task2.getLst() < task1.getEct()) { // task2 is before task1
            return filterDisjunction(task2, task1, cause);
        }
        return false;
    }

    public static boolean filterDisjunctionLcg(Task before, Task after, Propagator<?> cause) throws ContradictionException {
        boolean hasFiltered = false;
        if (after.mustBePerformed()) {
            final int[] ps = new int[5];
            ps[1] = after.getPerformed().getMinLit();
            ps[2] = before.getStart().getMaxLit();
            ps[3] = after.getEnd().getMinLit();
            ps[4] = after.getStart().getMaxLit();
            Reason reason = cause.r(ps);

            hasFiltered |= before.updateLct(after.getLst(), cause, reason);
        }
        if (before.mustBePerformed()) {
            final int[] ps = new int[5];
            ps[1] = before.getPerformed().getMinLit();
            ps[2] = before.getStart().getMaxLit();
            ps[3] = after.getEnd().getMinLit();
            ps[4] = before.getEnd().getMinLit();
            Reason reason = cause.r(ps);

            hasFiltered |= after.updateEst(before.getEct(), cause, reason);
        }
        return hasFiltered;
    }

    public static boolean filterDisjunctiveLcg(Task task1, Task task2, Propagator<?> cause) throws ContradictionException {
        if (intersect(task1, task2)) {
            if (task1.mustBePerformed()) {
                final int[] ps = new int[6];
                ps[1] = task1.getStart().getMaxLit();
                ps[2] = task1.getEnd().getMinLit();
                ps[3] = task2.getStart().getMaxLit();
                ps[4] = task2.getEnd().getMinLit();
                ps[5] = task1.getPerformed().getMinLit();
                return task2.forceToBeUnperformed(cause, cause.r(ps));
            } else if (task2.mustBePerformed()) {
                final int[] ps = new int[6];
                ps[1] = task1.getStart().getMaxLit();
                ps[2] = task1.getEnd().getMinLit();
                ps[3] = task2.getStart().getMaxLit();
                ps[4] = task2.getEnd().getMinLit();
                ps[5] = task2.getPerformed().getMinLit();
                return task1.forceToBeUnperformed(cause, cause.r(ps));
            }
        } else if (task1.getLst() < task2.getEct()) { // task1 before task2
            return filterDisjunctionLcg(task1, task2, cause);
        } else if (task2.getLst() < task1.getEct()) { // task2 is before task1
            return filterDisjunctionLcg(task2, task1, cause);
        }
        return false;
    }

    private static IntVar[] getVars(Task task1, Task task2) {
        return new IntVar[]{
            task1.getStart(),
            task1.getDuration(),
            task1.getEnd(),
            task1.getPerformed(),
            task2.getStart(),
            task2.getDuration(),
            task2.getEnd(),
            task2.getPerformed()
        };
    }

    private final Task task1;
    private final Task task2;

    public PropDisjunctiveTwoTasks(Task task1, Task task2) {
        super(getVars(task1, task2), PropagatorPriority.BINARY, false);
        this.task1 = task1;
        this.task2 = task2;
    }

    @Override
    public int getPropagationConditions(int idx) {
        return IntEventType.boundAndInst();
    }

    @Override
    public void propagate(int evtmask) throws ContradictionException {
        if (lcg()) {
            filterDisjunctiveLcg(task1, task2, this);
        } else {
            filterDisjunctive(task1, task2, this);
        }
        if (!task1.mayBePerformed() || !task2.mayBePerformed()) {
            setPassive();
        }
    }

    @Override
    public ESat isEntailed() {
        if (!task1.mayBePerformed() || !task2.mayBePerformed() || task1.getLct() <= task2.getEst() || task2.getLct() <= task1.getEst()) {
            return ESat.TRUE;
        } else if (task1.mustBePerformed() && task2.mustBePerformed() && intersect(task1, task2)) {
            return ESat.FALSE;
        } else {
            return ESat.UNDEFINED;
        }
    }
}
