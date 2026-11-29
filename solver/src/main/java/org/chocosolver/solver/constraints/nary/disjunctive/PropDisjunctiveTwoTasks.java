/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.constraints.nary.disjunctive;

import org.chocosolver.solver.ICause;
import org.chocosolver.solver.constraints.Propagator;
import org.chocosolver.solver.constraints.PropagatorPriority;
import org.chocosolver.solver.exception.ContradictionException;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.solver.variables.Task;
import org.chocosolver.solver.variables.events.IntEventType;
import org.chocosolver.util.ESat;

import static org.chocosolver.solver.constraints.nary.cumulative.SchedulingUtils.intersect;

public class PropDisjunctiveTwoTasks extends Propagator<IntVar> {
    public static void filterDisjunction(Task before, Task after, ICause cause) throws ContradictionException {
        if (after.mustBePerformed()) {
            before.updateLct(after.getLst(), cause);
        }
        if (before.mustBePerformed()) {
            after.updateEst(before.getEct(), cause);
        }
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
        if (!task1.mayBePerformed() || !task2.mayBePerformed()) {
            setPassive();
            return;
        }
        if (intersect(task1, task2)) {
            if (task1.mustBePerformed()) {
                task2.forceToBeUnperformed(this);
            } else if (task2.mustBePerformed()) {
                task1.forceToBeUnperformed(this);
            }
        } else if (task1.getLst() < task2.getEct()) { // task1 before task2
            filterDisjunction(task1, task2, this);
        } else if (task2.getLst() < task1.getEct()) { // task2 is before task1
            filterDisjunction(task2, task1, this);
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
