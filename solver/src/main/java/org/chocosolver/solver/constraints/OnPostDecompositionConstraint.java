/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.constraints;

import org.chocosolver.solver.Model;

/**
 * A constraint that is replaced by an equivalent decomposition (clauses, other constraints...)
 * when it is posted permanently before the resolution starts.
 * <p>
 * Nothing is done when the constraint is created: it can be posted or reified as any other constraint.
 * <ul>
 *     <li>Posted permanently before the resolution starts: the decomposition is applied, once, and the propagators
 *     of this constraint are neither linked to their variables nor propagated
 *     (they still serve {@link #isSatisfied()}).</li>
 *     <li>Otherwise (reified, posted temporarily or during the resolution): the decomposition is not applied,
 *     since it would hold unconditionally and permanently, and the propagators filter.</li>
 * </ul>
 * The decomposition must state the same relation as the propagators.
 * A decomposed constraint cannot be unposted.
 * </p>
 *
 * @author Jean-Guillaume Fages
 * @since 14/12/2026
 */
public class OnPostDecompositionConstraint extends Constraint {

    /**
     * States the relation of a {@link OnPostDecompositionConstraint} in another way (clauses, other constraints...).
     */
    @FunctionalInterface
    public interface Decomposition {
        /**
         * States the relation in <i>model</i>, unconditionally and permanently.
         * Called once, when the constraint is posted permanently before the resolution starts.
         * It must state exactly the relation of the propagators of the constraint, and may add clauses
         * or post constraints, but must not depend on the state of the search.
         * Clauses are added with the {@code model.addClauses*} methods, which select the SAT solver
         * (the one of LCG, or MiniSat with enableSAT), not with {@link Model#getMinisat()}, which fails with LCG.
         *
         * @param model the model of the constraint
         */
        void decompose(Model model);
    }

    private final Decomposition decomposition;
    private boolean decomposed;

    /**
     * @param name          name of the constraint
     * @param decomposition states the relation, when the constraint is posted permanently before the resolution
     * @param propagators   propagators of the relation, used otherwise; at least one
     */
    public OnPostDecompositionConstraint(String name, Decomposition decomposition, Propagator<?>... propagators) {
        super(name, propagators);
        this.decomposition = decomposition;
    }

    /**
     * Applies the decomposition. Called by the model when this constraint is posted permanently
     * before the resolution starts, instead of linking its propagators to their variables.
     */
    public final void decompose() {
        assert !decomposed : "the decomposition is applied once";
        decomposition.decompose(getPropagator(0).getModel());
        decomposed = true;
    }

    @Override
    public boolean isDecomposed() {
        return decomposed;
    }
}
