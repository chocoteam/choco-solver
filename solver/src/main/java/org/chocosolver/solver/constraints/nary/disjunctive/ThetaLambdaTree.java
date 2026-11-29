/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.constraints.nary.disjunctive;

import org.chocosolver.solver.variables.Task;

import java.util.List;

/**
 * Implementation of the Theta-Tree data structure as described in:
 * <a href="https://doi.org/10.1007/978-3-540-30201-8_8">Vilim, P., Bartak, R., Cepek, O.: Unary Resource Constraint with Optional Activities. In: Principles and Practice of Constraint Programming - CP 2004, 10th International Conference, CP 2004, Toronto, Canada, September 27 - October 1, 2004, Proceedings. Ed. by Mark Wallace. Vol. 3258. Lecture 35 Notes in Computer Science. Springer, 2004, pp. 62–76</a>
 *
 * @author Arthur Godet <arth.godet@gmail.com>
 * @since 31/07/2023
 */
public class ThetaLambdaTree extends ThetaTree {
    private static final int NONE = 0;
    private static final int THETA = 1;
    private static final int LAMBDA = 2;

    protected int[] ectLambda;
    protected int[] sigmaPLambda;
    protected int[] responsibleEctLambda;
    protected int[] responsibleSigmaPLambda;
    protected int[] inSet;

    public ThetaLambdaTree(int nbElements) {
        super(nbElements);
        int treeSize = at.length;
        ectLambda = new int[treeSize];
        sigmaPLambda = new int[treeSize];
        responsibleEctLambda = new int[treeSize];
        responsibleSigmaPLambda = new int[treeSize];
        inSet = new int[treeSize];
    }

    @Override
    public void reset() {
        super.reset();
        for (int i = 0; i < at.length; i++) {
            sigmaPLambda[i] = 0;
            ectLambda[i] = -INF;
            responsibleEctLambda[i] = -1;
            responsibleSigmaPLambda[i] = -1;
            inSet[i] = NONE;
        }
    }

    @Override
    public void init(List<Task> tasks) {
        init(tasks, false);
    }

    public void init(List<Task> tasks, boolean allPresent) {
        reset();
        super.initData(tasks);
        if (allPresent) { // Otherwise present[i] is already at false from ThetaTree.init()
            for (int k = 0; k < tasks.size(); k++) {
                add(k);
            }
        }
    }

    @Override
    protected void updateAt(int i) {
        int p = present[i] ? proc[i] : 0;
        int e = present[i] ? est[i] : -INF;
        int ectLeft = -INF;
        int ectRight = -INF;
        int ectLambdaLeft = -INF;
        int ectLambdaRight = -INF;
        int sigmaPLeft = 0;
        int sigmaPRight = 0;
        int sigmaPLambdaLeft = 0;
        int sigmaPLambdaRight = 0;
        if (hasLeft(i)) {
            ectLeft = ect[left(i)];
            sigmaPLeft = sigmaP[left(i)];
            ectLambdaLeft = ectLambda[left(i)];
            sigmaPLambdaLeft = sigmaPLambda[left(i)];
        }
        if (hasRight(i)) {
            ectRight = ect[right(i)];
            sigmaPRight = sigmaP[right(i)];
            ectLambdaRight = ectLambda[right(i)];
            sigmaPLambdaRight = sigmaPLambda[right(i)];
        }

        sigmaP[i] = sigmaPLeft + p + sigmaPRight;
        ect[i] = max(ectLeft + p + sigmaPRight, e + p + sigmaPRight, ectRight);

        if (inSet[i] == THETA) {
            sigmaPLambda[i] = max(
                    sigmaPLambdaLeft + proc[i] + sigmaPRight,
                    sigmaPLeft + proc[i] + sigmaPLambdaRight
            );
            if (!hasLeft(i) && !hasRight(i)) {
                responsibleSigmaPLambda[i] = at[i];
            } else if (sigmaPLambda[i] == sigmaPLambdaLeft + sigmaPRight || !hasRight(i)) {
                responsibleSigmaPLambda[i] = responsibleSigmaPLambda[left(i)];
            } else {
                responsibleSigmaPLambda[i] = responsibleSigmaPLambda[right(i)];
            }
            ectLambda[i] = max(
                    ectLambdaRight,
                    est[i] + proc[i] + sigmaPLambdaRight,
                    ectLeft + proc[i] + sigmaPLambdaRight,
                    ectLambdaLeft + proc[i] + sigmaPRight
            );
            if (!hasLeft(i) && !hasRight(i)) {
                responsibleEctLambda[i] = at[i];
            } else if (ectLambda[i] == ectLambdaLeft + proc[i] + sigmaPRight || !hasRight(i)) {
                responsibleEctLambda[i] = responsibleEctLambda[left(i)];
            } else if (ectLambda[i] == ectLeft + proc[i] + sigmaPLambdaRight) {
                responsibleEctLambda[i] = responsibleSigmaPLambda[right(i)];
            } else { // ectLambdaRight or est[i] + proc[i] + sigmaPLambdaRight
                responsibleEctLambda[i] = responsibleEctLambda[right(i)];
            }
        } else if (inSet[i] == LAMBDA) {
            sigmaPLambda[i] = max(
                    sigmaPLambdaLeft + sigmaPRight,
                    sigmaPLeft + proc[i] + sigmaPRight,
                    sigmaPLeft + sigmaPLambdaRight
            );
            if (!hasLeft(i) && !hasRight(i) || sigmaPLambda[i] == sigmaPLeft + proc[i] + sigmaPRight) {
                responsibleSigmaPLambda[i] = at[i];
            } else if (sigmaPLambda[i] == sigmaPLambdaLeft + sigmaPRight || !hasRight(i)) {
                responsibleSigmaPLambda[i] = responsibleSigmaPLambda[left(i)];
            } else {
                responsibleSigmaPLambda[i] = responsibleSigmaPLambda[right(i)];
            }
            ectLambda[i] = max(
                    ectLambdaRight,
                    est[i] + proc[i] + sigmaPRight,
                    ectLambdaLeft + sigmaPRight,
                    ectLeft + proc[i] + sigmaPRight,
                    ectLeft + sigmaPLambdaRight
            );
            if (!hasLeft(i) && !hasRight(i) || ectLambda[i] == est[i] + proc[i] + sigmaPRight || ectLambda[i] == ectLeft + proc[i] + sigmaPRight) {
                responsibleEctLambda[i] = at[i];
            } else if (ectLambda[i] == ectLambdaLeft + sigmaPRight || !hasRight(i)) {
                responsibleEctLambda[i] = responsibleEctLambda[left(i)];
            } else if (ectLambda[i] == ectLeft + sigmaPLambdaRight) {
                responsibleEctLambda[i] = responsibleSigmaPLambda[right(i)];
            } else { // ectLambdaRight
                responsibleEctLambda[i] = responsibleEctLambda[right(i)];
            }
        } else {
            sigmaPLambda[i] = max(
                    sigmaPLambdaLeft + sigmaPRight,
                    sigmaPLeft + sigmaPLambdaRight
            );
            if (!hasLeft(i) && !hasRight(i)) {
                responsibleSigmaPLambda[i] = at[i];
            } else if (sigmaPLambda[i] == sigmaPLambdaLeft + sigmaPRight || !hasRight(i)) {
                responsibleSigmaPLambda[i] = responsibleSigmaPLambda[left(i)];
            } else {
                responsibleSigmaPLambda[i] = responsibleSigmaPLambda[right(i)];
            }
            ectLambda[i] = max(
                    ectLambdaRight,
                    ectLambdaLeft + sigmaPRight,
                    ectLeft + sigmaPLambdaRight
            );
            if (!hasLeft(i) && !hasRight(i)) {
                responsibleEctLambda[i] = at[i];
            } else if (ectLambda[i] == ectLambdaLeft + sigmaPRight || !hasRight(i)) {
                responsibleEctLambda[i] = responsibleEctLambda[left(i)];
            } else if (ectLambda[i] == ectLeft + sigmaPLambdaRight) {
                responsibleEctLambda[i] = responsibleSigmaPLambda[right(i)];
            } else { // ectLambdaRight
                responsibleEctLambda[i] = responsibleEctLambda[right(i)];
            }
        }
    }

    @Override
    public void add(int id) {
        int i = pos[id];
        present[i] = true;
        inSet[i] = THETA;
        updateUpToRoot(i);
    }

    @Override
    public void remove(int id) {
        removeFromLambda(id);
    }

    public void addToTheta(int id) {
        add(id);
    }

    public void addToLambda(int id) {
        removeFromThetaAndAddToLambda(id);
    }

    public void removeFromThetaAndAddToLambda(int id) {
        int i = pos[id];
        present[i] = false;
        inSet[i] = LAMBDA;
        updateUpToRoot(i);
    }

    public void removeFromLambda(int id) {
        int i = pos[id];
        present[i] = false;
        inSet[i] = NONE;
        updateUpToRoot(i);
    }

    public int getEctLambda() {
        return ectLambda[root];
    }

    public int getResponsibleEctLambda() {
        return responsibleEctLambda[root];
    }
}
