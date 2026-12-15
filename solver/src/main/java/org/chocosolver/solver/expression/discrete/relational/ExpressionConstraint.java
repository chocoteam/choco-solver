/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.expression.discrete.relational;

import org.chocosolver.solver.constraints.Constraint;
import org.chocosolver.solver.constraints.ConstraintsName;

/**
 * A relational expression posted with a single propagator ({@link PropExpression}), without intermediary variable.
 * Its negation is the same expression whose root is required to be false.
 *
 * @author Charles Prud'homme
 */
final class ExpressionConstraint extends Constraint {

    private final PropExpression.Tree tree;
    private final int required;

    /**
     * @param tree     the compiled expression
     * @param required 1 to enforce the expression, 0 to enforce its negation
     */
    ExpressionConstraint(PropExpression.Tree tree, int required) {
        super(ConstraintsName.EXPRESSION, new PropExpression(tree, required));
        this.tree = tree;
        this.required = required;
    }

    @Override
    protected Constraint makeOpposite() {
        return new ExpressionConstraint(tree, 1 - required);
    }
}
