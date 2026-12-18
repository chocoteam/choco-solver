/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.search.restart;

import org.chocosolver.solver.Solver;
import org.chocosolver.util.criteria.LongCriterion;

import java.util.function.IntSupplier;

/**
 * This enables restarting a search on certain conditions
 * (most of the time based on a counter).
 * <p>
 * Created by cprudhom on 03/09/15.
 * Project: choco.
 *
 * @author Charles Prud'homme
 * @since 03/09/2015
 */
public final class Restarter extends AbstractRestart {

    /**
     * How often the restart should occur
     */
    private final ICutoff restartStrategy;
    /**
     * How to trigger a restart
     */
    private final LongCriterion criterion;
    /**
     * Count the number of restarts
     */
    private int restartFromStrategyCount;
    /**
     * restrict the total number of restart
     */
    private final int restartLimit;
    /**
     * When the next restart should be triggered
     */
    private long limit;
    /**
     * Number of solutions found so far
     */
    private long solutions;

    private final boolean resetCutoffOnSolution;


    /**
     * @param restartStrategy       defines when restarts happen
     * @param criterion             defines how to trigger a restart
     * @param restartLimit          restrict the total number of restart
     * @param resetCutoffOnSolution reset cutoff sequence on solutions
     */
    public Restarter(ICutoff restartStrategy,
                     LongCriterion criterion,
                     int restartLimit,
                     boolean resetCutoffOnSolution) {
        this.restartStrategy = restartStrategy;
        this.criterion = criterion;
        this.restartLimit = restartLimit;
        this.resetCutoffOnSolution = resetCutoffOnSolution;
    }

    /**
     * Called at the beginning of each resolution, including a resolution after {@link Solver#reset()}:
     * the sequence of cutoffs starts again from its first value, and the count of solutions from 0
     * (as the one of the solver), so that the sequence is reset again on the next solution.
     */
    @Override
    public void init() {
        restartFromStrategyCount = 0;
        solutions = 0;
        restartStrategy.reset();
        limit = restartStrategy.getNextCutoff();
        this.next.init();
    }

    /**
     * Check conditions for restarting
     *
     * @param solver the caller
     * @return true if restarting is required
     */
    @Override
    public boolean mustRestart(Solver solver) {
        if (resetCutoffOnSolution && solutions < solver.getSolutionCount()) {
            solutions = solver.getSolutionCount();
            restartStrategy.reset();
        }
        if (criterion.isMet(limit)) {
            // update parameters for restarts
            restartFromStrategyCount++;
            if (restartFromStrategyCount >= restartLimit) {
                limit = Long.MAX_VALUE;
            } else {
                limit += restartStrategy.getNextCutoff();
            }
            return true;
        }
        return next.mustRestart(solver);
    }

    @Override
    public void setGrower(IntSupplier grower) {
        this.restartStrategy.setGrower(grower);
        this.next.setGrower(grower);
    }
}
