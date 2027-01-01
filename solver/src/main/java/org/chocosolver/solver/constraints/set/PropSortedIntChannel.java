/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.constraints.set;

import org.chocosolver.solver.constraints.Propagator;
import org.chocosolver.solver.constraints.PropagatorPriority;
import org.chocosolver.solver.exception.ContradictionException;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.solver.variables.SetVar;
import org.chocosolver.solver.variables.Variable;
import org.chocosolver.util.ESat;
import org.chocosolver.util.tools.ArrayUtils;

import java.util.Arrays;

/**
 * Channeling between a set variable and integer variables such that:
 * <p>
 * intvars[i] = v iff the ith element of the sorted set elements is v.
 *
 * @author Dimitri Justeau-Allaire
 */
public class PropSortedIntChannel extends Propagator<Variable> {

    private final SetVar set;
    private final IntVar[] ints;
    private final int nullValue;
    private final int offset;

    public PropSortedIntChannel(SetVar set, IntVar[] ints, final int nullValue, final int offset) {
        super(ArrayUtils.append(new Variable[]{set}, ints), PropagatorPriority.LINEAR, false);
        this.set = set;
        this.ints = ints;
        this.nullValue = nullValue;
        this.offset = offset;
    }

    @Override
    public void propagate(int evtmask) throws ContradictionException {
        // Instantiate ints that are positioned out of the set to nullValue.
        for (int i = set.getUB().size(); i < ints.length; i++) {
            ints[i].instantiateTo(nullValue, this);
        }
        int[] lb = set.getLB().toArray();
        int[] ub = set.getUB().toArray();
        // A mandatory element v ends up at a rank between the number of mandatory elements
        // smaller than v and the number of possible elements smaller than v, because smaller
        // optional elements may or may not be added to the set.
        for (int v : lb) {
            int minRank = 0;
            int maxRank = 0;
            for (int k : lb) {
                if (k < v) {
                    minRank++;
                }
            }
            for (int k : ub) {
                if (k < v) {
                    maxRank++;
                }
            }
            if (minRank == maxRank && minRank < ints.length) {
                ints[minRank].instantiateTo(v + offset, this);
            }
            // Positions outside the kernel can hold a mandatory element only within its possible ranks.
            for (int i = lb.length; i < ub.length && i < ints.length; i++) {
                if ((i < minRank || i > maxRank) && v + offset != nullValue) {
                    ints[i].removeValue(v + offset, this);
                }
            }
        }
    }

    @Override
    public ESat isEntailed() {
        if (isCompletelyInstantiated()) {
            int[] sortedValues = set.getValue().toArray();
            Arrays.sort(sortedValues);
            for (int i = 0; i < ints.length; i++) {
                if (i < sortedValues.length && ints[i].getValue() != sortedValues[i] + offset) {
                    return ESat.FALSE;
                } else {
                    if (i >= sortedValues.length && ints[i].getValue() != nullValue) {
                        return ESat.FALSE;
                    }
                }
            }
            return ESat.TRUE;
        }
        return ESat.UNDEFINED;
    }

}
