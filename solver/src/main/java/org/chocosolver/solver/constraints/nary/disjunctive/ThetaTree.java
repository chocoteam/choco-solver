/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.constraints.nary.disjunctive;

import org.chocosolver.solver.variables.Task;

import java.util.Comparator;
import java.util.List;

/**
 * Implementation of the Theta-Tree data structure as described in:
 * <a href="https://doi.org/10.1007/978-3-540-24664-0_23">Vilim, P.: O(n log(n)) Filtering Algorithms for Unary Resource Constraint. In: Integration of AI and OR Techniques in Constraint Programming for Combinatorial Optimization Problems, First International Conference, CPAIOR 2004, Nice, France, April 20-22, 2004, Proceedings. Ed. by Jean-Charles Régin and Michel Rueher. Vol. 3011. Lecture Notes in Computer Science. Springer, 2004, pp. 335–34 (2004).</a>
 *
 * @author Arthur Godet <arth.godet@gmail.com>
 * @since 31/07/2023
 */
public class ThetaTree extends CompleteBinaryTree {
    protected static final int INF = Integer.MAX_VALUE / 2;

    protected final boolean[] present;
    protected final int[] est;
    protected final int[] proc;
    protected final int[] sigmaP;
    protected final int[] ect;

    public ThetaTree(int maxSize) {
        super(maxSize);
        present = new boolean[maxSize];
        est = new int[maxSize];
        proc = new int[maxSize];
        sigmaP = new int[maxSize];
        ect = new int[maxSize];
    }

    @Override
    public void reset() {
        for (int i = 0; i < at.length; i++) {
            reset(i);
            present[i] = false;
            est[i] = 0;
            proc[i] = 0;
            sigmaP[i] = 0;
            ect[i] = -INF;
        }
        ids.clear();
    }

    protected void initData(List<Task> tasks) {
        if (ids.size() != tasks.size()) {
            ids.clear();
            for (int k = 0; k < tasks.size(); k++) {
                ids.add(k);
            }
        }
        ids.sort(Comparator.comparingInt(i -> tasks.get(i).getEst()));
        for (int k = 0; k < tasks.size(); k++) {
            int id = ids.get(k);
            int i = indexes[k];
            pos[id] = i;
            at[i] = id;
            this.est[i] = tasks.get(id).getEst();
            proc[i] = tasks.get(id).getDuration().getLB();
            sigmaP[i] = 0;
            ect[i] = -INF;
            present[i] = false;
        }
    }

    public void init(List<Task> tasks) {
        reset();
        initData(tasks);
    }

    protected void updateAt(int i) {
        int p = present[i] ? proc[i] : 0;
        int e = present[i] ? est[i] : -INF;
        sigmaP[i] = p;
        int ectLeft = -INF;
        int ectRight = -INF;
        int sigmaPRight = 0;
        if (hasLeft(i)) {
            sigmaP[i] += sigmaP[left(i)];
            ectLeft = ect[left(i)];
        }
        if (hasRight(i)) {
            sigmaP[i] += sigmaP[right(i)];
            ectRight = ect[right(i)];
            sigmaPRight = sigmaP[right(i)];
        }
        ect[i] = max(ectLeft + p + sigmaPRight, e + p + sigmaPRight, ectRight);
    }

    public void add(int id) {
        int i = pos[id];
        present[i] = true;
        updateUpToRoot(i);
    }

    public void remove(int id) {
        int i = pos[id];
        present[i] = false;
        updateUpToRoot(i);
    }

    public boolean isPresent(int id) {
        return present[pos[id]];
    }

    public int getEctWithout(int id) {
        if (!isPresent(id)) {
            return getEct();
        }
        remove(id);
        int ect1 = getEct();
        add(id);
        return ect1;
    }

    public int getEct() {
        return ect[root];
    }
}
