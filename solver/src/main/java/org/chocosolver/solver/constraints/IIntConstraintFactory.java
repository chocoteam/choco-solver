/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.constraints;

import gnu.trove.list.array.TIntArrayList;
import gnu.trove.set.TIntSet;
import gnu.trove.set.hash.TIntHashSet;
import org.chocosolver.solver.ISelf;
import org.chocosolver.solver.Model;
import org.chocosolver.solver.constraints.binary.*;
import org.chocosolver.solver.constraints.binary.element.ElementFactory;
import org.chocosolver.solver.constraints.extension.Tuples;
import org.chocosolver.solver.constraints.extension.TuplesFactory;
import org.chocosolver.solver.constraints.extension.binary.*;
import org.chocosolver.solver.constraints.extension.hybrid.HybridTuples;
import org.chocosolver.solver.constraints.extension.hybrid.PropHybridTable;
import org.chocosolver.solver.constraints.extension.nary.*;
import org.chocosolver.solver.constraints.nary.PropDiffN;
import org.chocosolver.solver.constraints.nary.PropIntValuePrecedeChain;
import org.chocosolver.solver.constraints.nary.PropKLoops;
import org.chocosolver.solver.constraints.nary.PropSweepBasedDiffN;
import org.chocosolver.solver.constraints.nary.alldifferent.AllDifferent;
import org.chocosolver.solver.constraints.nary.alldifferent.conditions.CondAllDifferent;
import org.chocosolver.solver.constraints.nary.alldifferent.conditions.Condition;
import org.chocosolver.solver.constraints.nary.alldifferentprec.PropAllDiffPrec;
import org.chocosolver.solver.constraints.nary.among.PropAmongGAC;
import org.chocosolver.solver.constraints.nary.automata.CostRegular;
import org.chocosolver.solver.constraints.nary.automata.FA.IAutomaton;
import org.chocosolver.solver.constraints.nary.automata.FA.ICostAutomaton;
import org.chocosolver.solver.constraints.nary.automata.PropMultiCostRegular;
import org.chocosolver.solver.constraints.nary.automata.PropRegular;
import org.chocosolver.solver.constraints.nary.binPacking.PropBinPacking;
import org.chocosolver.solver.constraints.nary.channeling.PropClauseChanneling;
import org.chocosolver.solver.constraints.nary.channeling.PropEnumDomainChanneling;
import org.chocosolver.solver.constraints.nary.channeling.PropInverseChannelAC;
import org.chocosolver.solver.constraints.nary.channeling.PropInverseChannelBC;
import org.chocosolver.solver.constraints.nary.circuit.*;
import org.chocosolver.solver.constraints.nary.count.PropCountVar;
import org.chocosolver.solver.constraints.nary.count.PropCount_AC;
import org.chocosolver.solver.constraints.nary.element.PropElementV_fast;
import org.chocosolver.solver.constraints.nary.globalcardinality.GlobalCardinality;
import org.chocosolver.solver.constraints.nary.knapsack.PropKnapsack;
import org.chocosolver.solver.constraints.nary.knapsack.PropKnapsackKatriel01;
import org.chocosolver.solver.constraints.nary.lex.PropIncreasing;
import org.chocosolver.solver.constraints.nary.lex.PropLex;
import org.chocosolver.solver.constraints.nary.lex.PropLexChain;
import org.chocosolver.solver.constraints.nary.min_max.*;
import org.chocosolver.solver.constraints.presolve.MinMaxPresolve;
import org.chocosolver.solver.constraints.nary.nvalue.*;
import org.chocosolver.solver.constraints.nary.nvalue.amnv.graph.Gci;
import org.chocosolver.solver.constraints.nary.nvalue.amnv.mis.MDRk;
import org.chocosolver.solver.constraints.nary.nvalue.amnv.rules.R;
import org.chocosolver.solver.constraints.nary.nvalue.amnv.rules.R1;
import org.chocosolver.solver.constraints.nary.nvalue.amnv.rules.R3;
import org.chocosolver.solver.constraints.nary.sort.PropKeysorting;
import org.chocosolver.solver.constraints.nary.sum.IntLinCombFactory;
import org.chocosolver.solver.constraints.nary.tree.PropAntiArborescences;
import org.chocosolver.solver.constraints.ternary.*;
import org.chocosolver.solver.constraints.unary.BooleanConstraint;
import org.chocosolver.solver.constraints.unary.Member;
import org.chocosolver.solver.constraints.unary.NotMember;
import org.chocosolver.solver.exception.SolverException;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.solver.variables.Task;
import org.chocosolver.solver.variables.Variable;
import org.chocosolver.solver.variables.view.integer.IntAffineView;
import org.chocosolver.util.iterators.DisposableRangeIterator;
import org.chocosolver.util.objects.graphs.MultivaluedDecisionDiagram;
import org.chocosolver.util.objects.setDataStructures.iterable.IntIterableRangeSet;
import org.chocosolver.util.tools.ArrayUtils;
import org.chocosolver.util.tools.MathUtils;
import org.chocosolver.util.tools.VariableUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;

import static java.lang.Math.abs;

/**
 * Interface to make constraints over BoolVar and IntVar
 * <p>
 * A kind of factory relying on interface default implementation to allow (multiple) inheritance
 *
 * @author Jean-Guillaume FAGES
 * @author Charles Prud'homme
 * @since 4.0.0
 */
public interface IIntConstraintFactory extends ISelf<Model> {

    //##################################################################################################################
    // UNARIES #########################################################################################################
    //##################################################################################################################

    /**
     * Creates an arithmetic constraint : x op cste,
     * where op in {"=", "!=", ">","<",">=","<="}
     *
     * @param x  a variable
     * @param op   an operator
     * @param cste a constant
     */
    default Constraint arithm(IntVar x, String op, int cste) {
        // this preprocessing is no longer permitted within a dynamical context
        if (!ref().getSolver().isSolving()) {
            switch (op) {
                case "=": {
                    if (x.isInstantiatedTo(cste)) return ref().trueConstraint();
                    if (!x.contains(cste)) return ref().falseConstraint();
                    break;
                }
                case "!=": {
                    if (x.isInstantiatedTo(cste)) return ref().falseConstraint();
                    if (!x.contains(cste)) return ref().trueConstraint();
                    break;
                }
                case ">": {
                    if (x.getLB() > cste) return ref().trueConstraint();
                    if (x.getUB() <= cste) return ref().falseConstraint();
                    break;
                }
                case ">=": {
                    if (x.getLB() >= cste) return ref().trueConstraint();
                    if (x.getUB() < cste) return ref().falseConstraint();
                    break;
                }
                case "<": {
                    if (x.getUB() < cste) return ref().trueConstraint();
                    if (x.getLB() >= cste) return ref().falseConstraint();
                    break;
                }
                case "<=": {
                    if (x.getUB() <= cste) return ref().trueConstraint();
                    if (x.getLB() > cste) return ref().falseConstraint();
                    break;
                }
                default:
                    throw new SolverException("Unknown operator " + op + ". Should be within : {\"=\", \"!=\", \">\",\"<\",\">=\",\"<=\"}");
            }
        }
        return new Arithmetic(x, Operator.get(op), cste);
    }

    /**
     * Creates a member constraint.
     * Ensures var takes its values in table
     *
     * @param var   an integer variable
     * @param table an array of values
     */
    default Constraint member(IntVar var, int[] table) {
        return new Member(var, new IntIterableRangeSet(table));
    }

    /**
     * Creates a member constraint.
     * Ensures var takes its values in [LB, UB]
     *
     * @param var an integer variable
     * @param lb  the lower bound of the interval
     * @param ub  the upper bound of the interval
     */
    default Constraint member(IntVar var, int lb, int ub) {
        return new Member(var, lb, ub);
    }

    /**
     * Creates a modulo constraint.
     * Ensures X % a = b
     *
     * @param X   an integer variable
     * @param mod the value of the modulo operand
     * @param res the result of the modulo operation
     */
    default Constraint mod(IntVar X, int mod, int res) {
        if (mod == 0) {
            throw new SolverException("a should not be 0 for " + X.getName() + " MOD a = b");
        }
        TIntArrayList list = new TIntArrayList();
        for (int v = X.getLB(); v <= X.getUB(); v = X.nextValue(v)) {
            if (v % mod == res) {
                list.add(v);
            }
        }
        return member(X, list.toArray());
    }

    /**
     * Gets the opposite of a given constraint
     * Works for any constraint, including globals, but the associated performances might be weak
     *
     * @param cstr a constraint
     * @return the opposite constraint of <i>cstr</i>
     */
    default Constraint not(Constraint cstr) {
        return cstr.getOpposite();
    }

    /**
     * Creates a notMember constraint.
     * Ensures var does not take its values in table
     *
     * @param var   an integer variable
     * @param table an array of values
     */
    default Constraint notMember(IntVar var, int[] table) {
        return new NotMember(var, new IntIterableRangeSet(table));
    }

    /**
     * Creates a member constraint.
     * Ensures var takes its values in set
     *
     * @param var an integer variable
     * @param set a set of values
     */
    default Constraint member(IntVar var, IntIterableRangeSet set) {
        return new Member(var, set);
    }

    /**
     * Creates a notMember constraint.
     * Ensures var does not take its values in [lb, UB]
     *
     * @param var an integer variable
     * @param lb  the lower bound of the interval
     * @param ub  the upper bound of the interval
     */
    default Constraint notMember(IntVar var, int lb, int ub) {
        return new NotMember(var, lb, ub);
    }

    /**
     * Creates a notMember constraint.
     * Ensures var does not take its values in set
     *
     * @param var an integer variable
     * @param set a set of values
     */
    default Constraint notMember(IntVar var, IntIterableRangeSet set) {
        return new NotMember(var, set);
    }

    //##################################################################################################################
    //BINARIES #########################################################################################################
    //##################################################################################################################

    /**
     * Creates an absolute value constraint: var1 = |var2|
     * <p>
     * When LCG (Lazy Clause Generation) is enabled, this uses {@link PropAbsoluteLight} which
     * performs bounds-based filtering only and does not propagate holes from var2 to var1.
     * For example, if <code>var1 = [0,3]</code> and <code>var2 = [-3, -2, 2, 3]</code>,
     * the hole <code>-1</code> in <code>var2</code> (which would imply <code>1</code> is missing in <code>var1</code>)
     * is not propagated when using {@link PropAbsoluteLight}.
     */
    default Constraint absolute(IntVar var1, IntVar var2) {
        assert var1.getModel() == var2.getModel();
        if (var2.isInstantiated()) {
            if (var2.getValue() < 0) {
                return arithm(var1, "=", -var2.getValue());
            } else {
                return arithm(var1, "=", var2.getValue());
            }
        } else if (var1.isInstantiated()) {
            if (var1.getValue() == 0) {
                return arithm(var2, "=", 0);
            } else if (var1.getValue() > 0) {
                return member(var2, new int[]{-var1.getValue(), var1.getValue()});
            } else {
                return ref().falseConstraint();
            }
        }
        return new Constraint(ConstraintsName.ABSOLUTE,
                              ref().getSolver().isLCG() ? new PropAbsoluteLight(var1, var2)
                                                        : new PropAbsolute(var1, var2)
        );
    }

    /**
     * Creates an arithmetic constraint: var1 op var2,
     * where op in {"=", "!=", ">","<",">=","<="}
     *
     * @param var1 first variable
     * @param op   an operator
     * @param var2 second variable
     */
    default Constraint arithm(IntVar var1, String op, IntVar var2) {
        // this preprocessing is no longer permitted within a dynamical context
        if (!ref().getSolver().isSolving()) {
            if (var2.isInstantiated()) {
                return arithm(var1, op, var2.getValue());
            }
            if (var1.isInstantiated()) {
                return arithm(var2, Operator.getFlip(op), var1.getValue());
            }
            switch (op) {
                case "=": {
                    if (var2.isInstantiated() && var1.isInstantiatedTo(var2.getValue())) return ref().trueConstraint();
                    if (var1.getLB() > var2.getUB() || var2.getLB() > var1.getUB()) return ref().falseConstraint();
                    break;
                }
                case "!=": {
                    if (var2.isInstantiated() && var1.isInstantiatedTo(var2.getValue())) return ref().falseConstraint();
                    if (var1.getLB() > var2.getUB() || var2.getLB() > var1.getUB()) return ref().trueConstraint();
                    break;
                }
                case ">": {
                    if (var1.getLB() > var2.getUB()) return ref().trueConstraint();
                    if (var1.getUB() <= var2.getLB()) return ref().falseConstraint();
                    break;
                }
                case ">=": {
                    if (var1.getLB() >= var2.getUB()) return ref().trueConstraint();
                    if (var1.getUB() < var2.getLB()) return ref().falseConstraint();
                    break;
                }
                case "<": {
                    if (var1.getUB() < var2.getLB()) return ref().trueConstraint();
                    if (var1.getLB() >= var2.getUB()) return ref().falseConstraint();
                    break;
                }
                case "<=": {
                    if (var1.getUB() <= var2.getLB()) return ref().trueConstraint();
                    if (var1.getLB() > var2.getUB()) return ref().falseConstraint();
                    break;
                }
                default:
                    throw new SolverException("Unknown operator " + op + ". Should be within : {\"=\", \"!=\", \">\",\"<\",\">=\",\"<=\"}");
            }
        }
        return new Arithmetic(var1, Operator.get(op), var2);
    }

    /**
     * Adjusts the given bounds {@code [lb, ub]} to absorb a relational operator against a constant.
     * <p>
     * For inequality operators (LT, LE, GT, GE), the operator is encoded directly
     * into the bounds of the result variable, eliminating the need for an additional
     * arithmetic constraint. For other operators (EQ, NQ), returns {@code null}
     * to indicate that the operator cannot be absorbed into the bounds.
     * </p>
     *
     * @param lb   lower bound of the result variable
     * @param ub   upper bound of the result variable
     * @param op   the relational operator to absorb
     * @param cste the constant on the right-hand side of the operator
     * @return adjusted bounds as {@code {newLb, newUb}}, or {@code null} if the operator
     *         cannot be absorbed (EQ, NQ)
     */
    private static int[] adjustBoundsForOperator(int lb, int ub, Operator op, int cste) {
        return switch (op) {
            case LT -> new int[]{lb, Math.min(ub, cste - 1)};
            case LE -> new int[]{lb, Math.min(ub, cste)};
            case GT -> new int[]{Math.max(lb, cste + 1), ub};
            case GE -> new int[]{Math.max(lb, cste), ub};
            default -> null;
        };
    }

    /**
     * Creates an arithmetic constraint : var1 op1 var2 op2 cste,
     * where op1 in {"+", "-", "*", "/"} and op2 in {"=", "!=", ">","<",">=","<="}
     * or op1 in {"=", "!=", ">","<",">=","<="} and op2 in {"+", "-", "*", "/"}
     * <p>
     * For {@code var1 op1 var2 op2 cste} with op1 in {"*", "/"} and op2 in {"<", "<=", ">", ">="},
     * the relational operator is absorbed into the domain of an intermediate variable,
     * avoiding an additional arithmetic constraint.
     * </p>
     *
     * @param var1 first variable
     * @param op1  an operator
     * @param var2 second variable
     * @param op2  another operator
     * @param cste a constant
     */
    default Constraint arithm(IntVar var1, String op1, IntVar var2, String op2, int cste) {
        Constraint c = buildArithm(var1, op1, var2, op2, cste);
        if (!(op1.equals("*") || op1.equals("/") || op2.equals("*") || op2.equals("/"))
                || c instanceof BooleanConstraint) {
            return c;
        }
        // The default opposite lets the intermediate variable of c take a value that violates its definition
        // (see rule 1.2 of docs/dev/best-practices.md): the opposite is the constraint of the negated relation.
        c.ignore();
        return new Constraint(c.getName(), c.getPropagators()) {
            @Override
            protected Constraint makeOpposite() {
                return oppositeOfTimesOrDiv(var1, op1, var2, op2, cste);
            }
        };
    }

    /**
     * Creates the opposite of the constraint {@code var1 op1 var2 op2 cste} when op1 or op2 is "*" or "/".
     * A division by zero makes the relation false, so the opposite of {@code var1 / var2 op cste}
     * holds when {@code var2 = 0}.
     */
    private Constraint oppositeOfTimesOrDiv(IntVar var1, String op1, IntVar var2, String op2, int cste) {
        if (op1.equals("*") || op1.equals("/")) {
            String nop2 = Operator.getOpposite(Operator.get(op2)).toString();
            if (op1.equals("/") && var2.contains(0)) {
                return divisorIsZeroOr(var1, var2, quotient -> arithm(quotient, nop2, cste));
            }
            return arithm(var1, op1, var2, nop2, cste);
        } else {
            return arithm(var1, Operator.getOpposite(Operator.get(op1)).toString(), var2, op2, cste);
        }
    }

    /**
     * Creates the constraint {@code divisor = 0 or relation(dividend / divisor)}, the opposite of a relation
     * on {@code dividend / divisor}, which is false when the divisor is 0.
     * The quotient is computed with a divisor that is never 0 (1 when {@code divisor = 0}).
     * The posted definitions are functional and total, so they do not restrict
     * {@code dividend} and {@code divisor} (rule 1.2 of docs/dev/best-practices.md).
     *
     * @param dividend the dividend
     * @param divisor  the divisor, which may be 0
     * @param relation the relation stated on the quotient
     * @return the constraint {@code divisor = 0 or relation(dividend / divisor)}
     */
    private Constraint divisorIsZeroOr(IntVar dividend, IntVar divisor, Function<IntVar, Constraint> relation) {
        BoolVar zero = arithm(divisor, "=", 0).reify();
        IntVar nonZero = ref().intVar(Math.min(divisor.getLB(), 1), Math.max(divisor.getUB(), 1));
        arithm(divisor, "+", zero, "=", nonZero).post();
        int[] bounds = VariableUtils.boundsForDivision(dividend, nonZero);
        IntVar quotient = ref().intVar(bounds[0], bounds[1]);
        div(dividend, nonZero, quotient).post();
        BoolVar holds = relation.apply(quotient).reify();
        return arithm(zero, "+", holds, ">=", 1);
    }

    /**
     * Creates the constraint {@code var1 op1 var2 op2 cste}, with the default opposite
     * (see {@link #arithm(IntVar, String, IntVar, String, int)}).
     */
    @SuppressWarnings("Duplicates")
    private Constraint buildArithm(IntVar var1, String op1, IntVar var2, String op2, int cste) {
        if (op1.equals("*") || op1.equals("/") || op2.equals("*") || op2.equals("/")) {
            switch (op1) {
                case "*": // v1 * v2 OP cste
                    if (Operator.EQ.name().equals(op2)) {
                        return times(var1, var2, cste);
                    } else {
                        int[] bounds = VariableUtils.boundsForMultiplication(var1, var2);
                        int[] adjusted = adjustBoundsForOperator(bounds[0], bounds[1], Operator.get(op2), cste);
                        if (adjusted != null) {
                            if (adjusted[0] > adjusted[1]) {
                                return ref().falseConstraint();
                            }
                            return times(var1, var2, ref().intVar(adjusted[0], adjusted[1]));
                        } else {
                            IntVar var4 = ref().intVar(bounds[0], bounds[1]);
                            return Constraint.merge(
                                ConstraintsName.ARITHM,
                                ref().times(var1, var2, var4),
                                arithm(var4, op2, cste)
                            );
                        }
                    }
                case "/":
                    // v1 / v2 OP cste
                    if (Operator.EQ.name().equals(op2)) {
                        return div(var1, var2, ref().intVar(cste));
                    } else {
                        int[] bounds = VariableUtils.boundsForDivision(var1, var2);
                        int[] adjusted = adjustBoundsForOperator(bounds[0], bounds[1], Operator.get(op2), cste);
                        if (adjusted != null) {
                            if (adjusted[0] > adjusted[1]) return ref().falseConstraint();
                            return div(var1, var2, ref().intVar(adjusted[0], adjusted[1]));
                        } else {
                            IntVar var4 = ref().intVar(bounds[0], bounds[1]);
                            return Constraint.merge(
                                ConstraintsName.ARITHM,
                                ref().div(var1, var2, var4),
                                arithm(var4, op2, cste)
                            );
                        }
                    }
                default:
                    switch (op2) {
                        case "*": // v1 OP v2 * cste
                            if (Operator.EQ.name().equals(op1)) {
                                return times(var2, cste, var1);
                            } else {
                                return arithm(var1, op1, ref().intView(cste, var2, 0));
                            }
                        case "/":
                            // v1 OP v2 / cste
                            if (cste == 0) {
                                // a division by zero makes the relation false
                                return ref().falseConstraint();
                            }
                            if (Operator.EQ.name().equals(op1)) {
                                return div(var2, ref().intVar(cste), var1);
                            } else {
                                // v1 OP v2 / v3
                                int[] bounds = VariableUtils.boundsForDivision(var2, ref().intVar(cste));
                                IntVar var4 = ref().intVar(bounds[0], bounds[1]);
                                return Constraint.merge(
                                    ConstraintsName.ARITHM,
                                    ref().div(var2, ref().intVar(cste), var4),
                                    arithm(var1, op1, var4)
                                );
                            }
                        default:
                            throw new SolverException("Unknown operators for arithm constraint");
                    }
            }
        } else {
            if (var2.isInstantiated()) {
                if ("+".equals(op1)) {
                    return arithm(var1, op2, cste - var2.getValue());
                } else if ("-".equals(op1)) {
                    return arithm(var1, op2, cste + var2.getValue());
                }
            }
            if (var1.isInstantiated()) {
                if ("+".equals(op1)) {
                    return arithm(var2, op2, cste - var1.getValue());
                } else if ("-".equals(op1)) {
                    return arithm(var2, Operator.getFlip(op2), var1.getValue() - cste);
                }
            }
            return new Arithmetic(var1, Operator.get(op1), var2, Operator.get(op2), cste);
        }
    }

    /**
     * Creates a distance constraint : |var1-var2| op cste
     * <br/>
     * where op can take its value among {"=", ">", "<", "!="}
     */
    default Constraint distance(IntVar var1, IntVar var2, String op, int cste) {
        assert var1.getModel() == var2.getModel();
        if (ref().getSolver().isLCG()) {
            throw new SolverException("Distance constraint is not supported in LCG mode");
        }
        Operator operator = Operator.get(op);
        if (operator != Operator.EQ && operator != Operator.GT && operator != Operator.LT && operator != Operator.NQ) {
            throw new SolverException("Unexpected operator for distance");
        }
        return new Constraint(ConstraintsName.DISTANCE, new PropDistanceXYC(ArrayUtils.toArray(var1, var2), operator, cste));
    }

    /**
     * Creates an element constraint: value = table[index-offset]
     *
     * @param value  an integer variable taking its value in table
     * @param table  an array of integer values
     * @param index  an integer variable representing the value of value in table
     * @param offset offset matching index.lb and table[0] (Generally 0)
     */
    default Constraint element(IntVar value, int[] table, IntVar index, int offset) {
        if (ref().getSolver().isLCG()) {
            if (ref().getSettings().warnUser()) {
                ref().getSolver().log().white().println(
                        "Warning: element constraint is turned into clauses (due to LCG).");
            }
            if (index.isInstantiated()) {
                return ref().arithm(value, "=", table[index.getValue() - offset]);
            }
            if (!value.hasEnumeratedDomain()) {
                IntVar v = ref().intVar(table);
                v.eq(value).post();
                value = v;
            }

            ref().addElement(value, table, index, offset);
            return ref().voidConstraint();
        }
        return ElementFactory.detect(value, table, index, offset);
    }

    /**
     * Creates an element constraint: value = table[index]
     *
     * @param value an integer variable taking its value in table
     * @param table an array of integer values
     * @param index an integer variable representing the value of value in table
     */
    default Constraint element(IntVar value, int[] table, IntVar index) {
        return element(value, table, index, 0);
    }

    /**
     * Creates a modulo constraint: X % a = Z
     *
     * @param X first integer variable
     * @param y the value of the modulo operand
     * @param Z second integer variable (result of the modulo operation)
     */
    default Constraint mod(IntVar X, int y, IntVar Z) {
        if (y == 0) {
            throw new SolverException("a should not be 0 for " + X.getName() + " MOD a = " + Z.getName());
        }

        if (Z.isInstantiated()) {
            return mod(X, y, Z.getValue());
        } else if (TuplesFactory.canBeTupledWithResult(Z, X)) {
            return table(Z, X, TuplesFactory.modulo(Z, X, y));
        } else {
            if (ref().getSolver().isLCG()) {
                int xl = abs(X.getLB());
                int xu = abs(X.getUB());
                int b = Math.max(xl, xu);
                IntVar t1 = ref().intVar(ref().generateName("T1_"), -b, b, true);
                IntVar t2 = ref().intVar(ref().generateName("T2_"), -b, b, true);
                div(X, ref().intVar(y), t1).post();
                times(t1, y, t2).post();
                return sum(new IntVar[]{Z, t2}, "=", X);
            }
            return new Constraint(X.getName() + " MOD " + y + " = " + Z.getName(), new PropModXY(X, y, Z));
        }
    }

    /**
     * Creates a square constraint: var1 = var2^2
     *
     * @param var1 a variable
     * @param var2 a variable
     * @return a square constraint
     */
    default Constraint square(IntVar var1, IntVar var2) {
        assert var2.getModel() == var1.getModel();
        return pow(var2, 2, var1);
    }

    /**
     * Create a table constraint over a couple of variables var1 and var2
     * <p>
     * Uses AC3rm algorithm by default, except if one variable has a bounded domain.
     * In that case, "CT+" is chosen.
     *
     * @param var1 first variable
     * @param var2 second variable
     */
    default Constraint table(IntVar var1, IntVar var2, Tuples tuples) {
        return table(var1, var2, tuples, defaultTableAlgorithm(new IntVar[]{var1, var2}, tuples));
    }

    /**
     * Creates a table constraint over a couple of variables var1 and var2:<br/>
     * <p>
     * - <b>CT</b>: table constraint which applies the Compact-Table algorithm,<br/>
     * - <b>CT+</b>: table constraint which applies the Compact-Table algorithm on allowed tuples,<br/>
     * - <b>STR2+</b>: table constraint which applies the STR2 algorithm on allowed tuples,<br/>
     * - <b>AC2001</b>: table constraint which applies the AC2001 algorithm,<br/>
     * - <b>AC3</b>: table constraint which applies the AC3 algorithm,<br/>
     * - <b>AC3rm</b>: table constraint which applies the AC3 rm algorithm,<br/>
     * - <b>AC3bit+rm</b> (default): table constraint which applies the AC3 bit+rm algorithm,<br/>
     * - <b>FC</b>: table constraint which applies forward checking algorithm.<br/>
     *
     * @param var1   first variable
     * @param var2   second variable
     * @param tuples the relation between the two variables, among {"AC3", "AC3rm", "AC3bit+rm", "AC2001", "CT+", "CT", "STR2+","FC"}
     */
    default Constraint table(IntVar var1, IntVar var2, Tuples tuples, String algo) {
        Object[] args = variableUniqueness(new IntVar[]{var1, var2});
        var1 = ((IntVar[]) args[0])[0];
        var2 = ((IntVar[]) args[0])[1];
        if (ref().getSolver().isLCG()) {
            if (ref().getSettings().warnUser()) {
                ref().getSolver().log().white().println(
                        "Warning: table constraint is turned into clauses (due to LCG).");
            }
            ref().addTable(new IntVar[]{var1, var2}, tuples);
            return ref().voidConstraint();
        }
        if (algo.endsWith("+") && !tuples.isFeasible()) {
            throw new SolverException(algo + " table algorithm cannot be used with forbidden tuples.");
        }
        if (tuples.allowUniversalValue() && !(algo.contains("CT+") || algo.contains("STR2+"))) {
            throw new SolverException(algo + " table algorithm cannot be used with short tuples.");
        }

        Propagator<IntVar> p;
        if (tuples.allowUniversalValue()) {
            p = new PropCompactTableStar(new IntVar[]{var1, var2}, tuples);
        } else {
            switch (algo) {
                case "CT":
                case "CT+":
                    if (tuples.allowUniversalValue()) {
                        p = new PropCompactTableStar(new IntVar[]{var1, var2}, tuples);
                    } else if (tuples.isFeasible()) {
                        p = new PropCompactTable(new IntVar[]{var1, var2}, tuples);
                    } else {
                        p = new PropCompactTableNeg(new IntVar[]{var1, var2}, tuples);
                    }
                    break;
                case "STR2+":
                    p = new PropTableStr2(new IntVar[]{var1, var2}, tuples);
                    break;
                case "AC2001":
                    p = new PropBinAC2001(var1, var2, tuples);
                    break;
                case "FC":
                    p = new PropBinFC(var1, var2, tuples);
                    break;
                case "AC3":
                    p = new PropBinAC3(var1, var2, tuples);
                    break;
                case "AC3rm":
                    p = new PropBinAC3rm(var1, var2, tuples);
                    break;
                case "AC3bit+rm":
                    p = new PropBinAC3bitrm(var1, var2, tuples);
                    break;
                default:
                    throw new SolverException("Table algorithm " + algo + " is unkown");
            }
        }
        return new Constraint(ConstraintsName.TABLE, p);
    }

    /**
     * Creates a multiplication constraint: X * Y = Z
     *
     * @param X first variable
     * @param Y a constant
     * @param Z result variable
     */
    default Constraint times(IntVar X, int Y, IntVar Z) {
        if (Y == 0) {
            return arithm(Z, "=", 0);
        } else if (Y == 1) {
            return arithm(X, "=", Z);
        } else if (Y < 0) {
            return times(X.getModel().neg(X), -Y, Z);
        } else {
            return new Constraint(ConstraintsName.TIMES, new PropScale(X, Y, Z));
        }
    }

    /**
     * Creates a multiplication constraint: X * Y = Z
     *
     * @param X first variable
     * @param Y second variable
     * @param Z a constant (result)
     */
    default Constraint times(IntVar X, IntVar Y, int Z) {
        return times(X, Y, X.getModel().intVar(Z));
    }

    /**
     * <p>Creates a power constraint: X^C = Z.</p>
     *
     * @param base     first variable
     * @param exponent an integer, should be positive
     * @param result   result variable
     */
    default Constraint pow(IntVar base, int exponent, IntVar result) {
        if (exponent <= 0) {
            throw new SolverException("The power parameter should be strictly greater than 0.");
        }
        if (exponent == 1) {
            return arithm(result, "=", base);
        }
        if (ref().getSolver().isLCG()) {
            if (TuplesFactory.canBeTupledWithResult(result, base)) {
                return table(new IntVar[]{result, base}, TuplesFactory.generateTuplesWithResult(result,
                        values -> MathUtils.pow(values[0], exponent), base));
            } else {
                throw new SolverException("Power constraint is not supported in LCG mode");
            }
        }
        if ((exponent % 2) == 0) {
            return new Constraint(ConstraintsName.POWER, new PropPowEven(result, base, exponent));
        } else {
            return new Constraint(ConstraintsName.POWER, new PropPowOdd(result, base, exponent));
        }
    }

    /**
     * <p>Creates a power constraint: X^Y = Z.</p>
     *
     * @param base     first variable
     * @param exponent second variable
     * @param result   result variable
     * @implSpec The 'power' propagator does not exist. The general case is handled by a table decomposition.
     */
    default Constraint pow(IntVar base, IntVar exponent, IntVar result) {
        if (exponent.isInstantiated()) {
            return pow(base, exponent.getValue(), result);
        }
        // table decomposition todo as intension constraint
        Tuples tuples = new Tuples(true);
        int baseUB = base.getUB();
        for (int val1 = base.getLB(); val1 <= baseUB; val1 = base.nextValue(val1)) {
            int exponentUB = exponent.getUB();
            for (int val2 = exponent.getLB(); val2 <= exponentUB; val2 = exponent.nextValue(val2)) {
                int res = (int) Math.pow(val1, val2);
                if (result.contains(res)) {
                    tuples.add(val1, val2, res);
                }
            }
        }
        return ref().table(new IntVar[]{base, exponent, result}, tuples);
    }

    //##################################################################################################################
    //TERNARIES ########################################################################################################
    //##################################################################################################################

    /**
     * Creates an arithmetic constraint: var1 op1 var2 op2 var3,
     * where op1 and op2 in {"=", "!=", ">","<",">=","<="} or {"+", "-", "*", "/"}
     *
     * @param var1 first variable
     * @param op1  an operator
     * @param var2 second variable
     * @param op2  another operator
     * @param var3 third variable
     */
    @SuppressWarnings("Duplicates")
    default Constraint arithm(IntVar var1, String op1, IntVar var2, String op2, IntVar var3) {
        Constraint c = buildArithm(var1, op1, var2, op2, var3);
        if (!(op1.equals("/") || op2.equals("/"))) {
            return c;
        }
        // The default opposite lets the intermediate variable of c take a value that violates its definition
        // (see rule 1.2 of docs/dev/best-practices.md): the opposite is the constraint of the negated relation.
        c.ignore();
        return new Constraint(c.getName(), c.getPropagators()) {
            @Override
            protected Constraint makeOpposite() {
                return oppositeOfDiv(var1, op1, var2, op2, var3);
            }
        };
    }

    /**
     * Creates the opposite of the constraint {@code var1 op1 var2 op2 var3} when op1 or op2 is "/".
     * A division by zero makes the relation false, so the opposite holds when the divisor is 0.
     */
    private Constraint oppositeOfDiv(IntVar var1, String op1, IntVar var2, String op2, IntVar var3) {
        if (op1.equals("/")) {
            String nop2 = Operator.getOpposite(Operator.get(op2)).toString();
            if (var2.contains(0)) {
                return divisorIsZeroOr(var1, var2, quotient -> arithm(quotient, nop2, var3));
            }
            return arithm(var1, op1, var2, nop2, var3);
        } else {
            String nop1 = Operator.getOpposite(Operator.get(op1)).toString();
            if (var3.contains(0)) {
                return divisorIsZeroOr(var2, var3, quotient -> arithm(var1, nop1, quotient));
            }
            return arithm(var1, nop1, var2, op2, var3);
        }
    }

    /**
     * Creates the constraint {@code var1 op1 var2 op2 var3}, with the default opposite
     * (see {@link #arithm(IntVar, String, IntVar, String, IntVar)}).
     */
    private Constraint buildArithm(IntVar var1, String op1, IntVar var2, String op2, IntVar var3) {
        switch (op1) {
            case "+":
                return scalar(new IntVar[]{var1, var2}, new int[]{1, 1}, op2, var3);
            case "-":
                return scalar(new IntVar[]{var1, var2}, new int[]{1, -1}, op2, var3);
            case "*":
                // v1 * v2 = v3
                if (Operator.EQ.name().equals(op2)) {
                    return times(var1, var2, var3);
                } else {
                    // v1 * v2 OP v3
                    int[] bounds = VariableUtils.boundsForMultiplication(var1, var2);
                    IntVar var4 = ref().intVar(bounds[0], bounds[1]);
                    ref().times(var1, var2, var4).post();
                    return arithm(var4, op2, var3);
                }
            case "/":
                // v1 / v2 = v3
                if (Operator.EQ.name().equals(op2)) {
                    return div(var1, var2, var3);
                } else {
                    // v1 / v2 OP v3
                    int[] bounds = VariableUtils.boundsForDivision(var1, var2);
                    IntVar var4 = ref().intVar(bounds[0], bounds[1]);
                    return Constraint.merge(
                        ConstraintsName.ARITHM,
                        ref().div(var1, var2, var4),
                        arithm(var4, op2, var3)
                    );
                }
            default:
                switch (op2) {
                    case "*":
                        // v1 = v2 * v3
                        if (Operator.EQ.name().equals(op1)) {
                            return times(var2, var3, var1);
                        } else {
                            // v1 OP v2 * v3
                            int[] bounds = VariableUtils.boundsForMultiplication(var2, var3);
                            IntVar var4 = ref().intVar(bounds[0], bounds[1]);
                            ref().times(var2, var3, var4).post();
                            return arithm(var1, op1, var4);
                        }
                    case "/":
                        // v1 = v2 / v3
                        if (Operator.EQ.name().equals(op1)) {
                            return div(var2, var3, var1);
                        } else {
                            // v1 OP v2 / v3
                            int[] bounds = VariableUtils.boundsForDivision(var2, var3);
                            IntVar var4 = ref().intVar(bounds[0], bounds[1]);
                            return Constraint.merge(
                                ConstraintsName.ARITHM,
                                ref().div(var2, var3, var4),
                                arithm(var1, op1, var4)
                            );
                        }
                    case "+":
                        return scalar(new IntVar[]{var1, var3}, new int[]{1, -1}, op1, var2);
                    case "-":
                        return scalar(new IntVar[]{var1, var3}, new int[]{1, 1}, op1, var2);
                    default:
                        throw new SolverException("Unknown operators for arithm constraint");
                }
        }
    }

    /**
     * Creates a distance constraint: |var1-var2| op var3
     * <br/>
     * where op can take its value among {"=", ">", "<"}
     *
     * @param var1 first variable
     * @param var2 second variable
     * @param op   an operator
     * @param var3 resulting variable
     */
    default Constraint distance(IntVar var1, IntVar var2, String op, IntVar var3) {
        if (ref().getSolver().isLCG()) {
            throw new SolverException("Distance constraint is not supported in LCG mode");
        }
        switch (Operator.get(op)) {
            case EQ:
                return new Constraint(ConstraintsName.DISTANCE, new PropEQDistanceXYZ(ArrayUtils.toArray(var1, var2, var3)));
            case LE:
                return new Constraint(ConstraintsName.DISTANCE, new PropLEDistanceXYZ(ArrayUtils.toArray(var1, var2, var3)));
            case GE:
                return new Constraint(ConstraintsName.DISTANCE, new PropGEDistanceXYZ(ArrayUtils.toArray(var1, var2, var3)));
            case LT:
                return new Constraint(ConstraintsName.DISTANCE, new PropLTDistanceXYZ(ArrayUtils.toArray(var1, var2, var3)));
            case GT:
                return new Constraint(ConstraintsName.DISTANCE, new PropGTDistanceXYZ(ArrayUtils.toArray(var1, var2, var3)));
            default:
                throw new SolverException("Unexpected operator for distance: " + op);
        }
    }

    /**
     * Creates a Euclidean division constraint.
     * Ensures dividend / divisor = result, rounding towards 0
     * Also ensures divisor != 0
     *
     * @param dividend dividend
     * @param divisor  divisor
     * @param result   result
     */
    default Constraint div(IntVar dividend, IntVar divisor, IntVar result) {
        if (ref().getSolver().isLCG()) {
            if (PropDivXYZLight.getSign(dividend) != 0
                    && PropDivXYZLight.getSign(divisor) != 0
                    && PropDivXYZLight.getSign(result) != 0) {
                try {
                    return new Constraint(ConstraintsName.DIVISION, new PropDivXYZLight(dividend, divisor, result));
                } catch (SolverException e) {
                    // If the light propagator fails, we fall back to the full one
                }
            }
        }
        return new Constraint(ConstraintsName.DIVISION, new PropDivXYZ(dividend, divisor, result));
    }

    /**
     * Creates a maximum constraint : max = max(var1, var2)
     * (Bound Consistency)
     *
     * <p>
     * Same as {@link #max(IntVar, IntVar[])} with two variables.
     * </p>
     *
     * @param max  a variable
     * @param var1 a variable
     * @param var2 a variable
     */
    default Constraint max(IntVar max, IntVar var1, IntVar var2) {
        return max(max, new IntVar[]{var1, var2});
    }

    /**
     * Creates a minimum constraint:  min = min(var1, var2)
     * (Bound Consistency)
     *
     * <p>
     * Same as {@link #min(IntVar, IntVar[])} with two variables.
     * </p>
     *
     * @param min  a variable
     * @param var1 a variable
     * @param var2 a variable
     */
    default Constraint min(IntVar min, IntVar var1, IntVar var2) {
        return min(min, new IntVar[]{var1, var2});
    }

    /**
     * <p>
     * Ensures X % Y = Z.
     * </p>
     * <p>
     * Creates a modulo constraint, that uses truncated division:
     * the quotient is defined by truncation q = trunc(a/n)
     * and the remainder would have same sign as the dividend.
     * The quotient is rounded towards zero: equal to the first integer
     * in the direction of zero from the exact rational quotient.
     * </p>
     * <p>
     * <b>Note:</b> the value 0 is not allowed for {@code Y}. When the constraint is decomposed
     * (with LCG, or when the domains are too large for a table or {@code PropModXYZ}),
     * a part of the decomposition (the division, which forbids {@code Y = 0}) is posted when the constraint is created,
     * even if the constraint itself is never posted.
     * The value 0 is then removed from the domain of {@code Y}, whether the constraint is posted, reified or ignored.
     * </p>
     *
     * @param X first variable
     * @param Y second variable
     * @param Z result
     */
    default Constraint mod(IntVar X, IntVar Y, IntVar Z) {
        if (Y.isInstantiated() && Y.getValue() == 0) {
            throw new SolverException("Y variable should not be instantiated to 0 for constraint "
                    + X.getName() + " MOD " + Y.getName() + " = " + Z.getName());
        }

        if (Y.isInstantiated()) {
            return mod(X, Y.getValue(), Z);
        } else if (TuplesFactory.canBeTupledWithResult(Z, X, Y)) {
            Tuples tuples = TuplesFactory.modulo(Z, X, Y);
            return table(new IntVar[]{Z, X, Y}, tuples);
        } else if (ref().getSolver().isLCG()
                || (long) X.getDomainSize() * Y.getDomainSize() > PropModXYZ.THRESHOLD) {
            int xl = abs(X.getLB());
            int xu = abs(X.getUB());
            int b = Math.max(xl, xu);
            Model model = X.getModel();
            IntVar t1 = model.intVar(model.generateName("T1_"), -b, b, true);
            IntVar t2 = model.intVar(model.generateName("T2_"), -b, b, true);
            div(X, Y, t1).post();
            times(t1, Y, t2).post();
            // compute real modulo
            int maxMod = Math.max(abs(Y.getLB()), abs(Y.getUB())) - 1;
            IntVar modulo = model.intVar(model.generateName("mod_"), -maxMod, maxMod);
            arithm(X, "-", t2, "=", modulo).post();
            // The modulo has the same sign as X (except when modulo = 0)
            ref().ifThen(arithm(X, ">=", 0), arithm(modulo, ">=", 0));
            ref().ifThen(arithm(X, "<", 0), arithm(modulo, "<=", 0));
            // returns equality constraint
            return arithm(Z, "=", modulo);
        } else {
            return new Constraint(X.getName() + " MOD " + Y.getName() + " = " + Z.getName(), new PropModXYZ(X, Y, Z));
        }
    }

    /**
     * Creates a multiplication constraint: X * Y = Z
     *
     * @param X first variable
     * @param Y second variable
     * @param Z result variable
     */
    @SuppressWarnings("SuspiciousNameCombination")
    default Constraint times(IntVar X, IntVar Y, IntVar Z) {
        if (X == Y) {
            return square(Z, X);
        } else if (Y.isInstantiated()) {
            return times(X, Y.getValue(), Z);
        } else if (X.isInstantiated()) {
            return times(Y, X.getValue(), Z);
        } else if (TuplesFactory.canBeTupledWithResult(Z, X, Y)) {
            return table(new IntVar[]{Z, X, Y}, TuplesFactory.times(Z, X, Y));
        } else {
            long a = X.getLB(), b = X.getUB(), c = Y.getLB(), d = Y.getUB();
            long min = Math.min(Math.min(a * c, a * d), Math.min(b * c, b * d));
            long max = Math.max(Math.max(a * c, a * d), Math.max(b * c, b * d));
            if ((int) min != min || (int) max != max) {
                if (ref().getSolver().isLCG()) {
                    throw new SolverException("Multiplication constraint is not supported in LCG mode");
                }
                return new Constraint(ConstraintsName.TIMES, new PropTimesNaiveWithLong(X, Y, Z));
            } else {
                return new Constraint(ConstraintsName.TIMES, new PropTimesNaive(X, Y, Z));
            }
        }
    }

    //##################################################################################################################
    //GLOBALS ##########################################################################################################
    //##################################################################################################################

    /**
     * Creates an allDifferent constraint.
     * Ensures that all variables from vars take a different value.
     * Uses BC plus a probabilistic AC propagator to get a compromise between BC and AC
     *
     * @param vars list of variables
     */
    default Constraint allDifferent(IntVar... vars) {
        return allDifferent(vars, "DEFAULT");
    }

    /**
     * Creates an allDifferent constraint.
     * Ensures that all variables from vars take a different value.
     * The consistency level should be chosen among "BC", "AC" and "DEFAULT".
     *
     * @param vars        list of variables
     * @param CONSISTENCY consistency level, among {"BC", "AC_REGIN", "AC", "AC_ZHANG", "DEFAULT"}
     *                    <p>
     *                    <b>BC</b>:
     *                    Based on: "A Fast and Simple Algorithm for Bounds Consistency of the AllDifferent Constraint"</br>
     *                    A. Lopez-Ortiz, CG. Quimper, J. Tromp, P.van Beek
     *                    <br/>
     *                    <b>AC_REGIN</b>:
     *                    Uses Regin algorithm
     *                    Runs in O(m.n) worst case time for the initial propagation and then in O(n+m) on average.
     *                    <p>
     *                    <b>AC, AC_ZHANG</b>:
     *                    Uses Zhang improvement of Regin algorithm
     *                    <p>
     *                    <b>DEFAULT</b>:
     *                    <br/>
     *                    Uses BC plus a probabilistic AC_ZHANG propagator to get a compromise between BC and AC_ZHANG
     * @throws IllegalArgumentException when the array of variables is either null or empty.
     */
    default Constraint allDifferent(IntVar[] vars, String CONSISTENCY) {
        if (vars == null || vars.length == 0) {
            throw new IllegalArgumentException("The array of variables cannot be null or empty");
        }
        if (vars.length == 1) return ref().trueConstraint();
        return new AllDifferent(vars, CONSISTENCY);
    }

    /**
     * Creates an allDifferent constraint subject to the given condition. More precisely:
     * <p>
     * IF <code>singleCondition</code>
     * for all X,Y in vars, condition(X) => X != Y
     * ELSE
     * for all X,Y in vars, condition(X) AND condition(Y) => X != Y
     *
     * @param vars            collection of variables
     * @param condition       condition defining which variables should be constrained
     * @param singleCondition specifies how to apply filtering
     * @param consistency     consistency level, among {"BC", "AC_REGIN", "AC", "AC_ZHANG", "DEFAULT"}
     *                        <p>
     *                        <b>BC</b>:
     *                        Based on: "A Fast and Simple Algorithm for Bounds Consistency of the AllDifferent Constraint"</br>
     *                        A. Lopez-Ortiz, CG. Quimper, J. Tromp, P.van Beek
     *                        <br/>
     *                        <b>AC_REGIN</b>:
     *                        Uses Regin algorithm
     *                        Runs in O(m.n) worst case time for the initial propagation and then in O(n+m) on average.
     *                        <p>
     *                        <b>AC, AC_ZHANG</b>:
     *                        Uses Zhang improvement of Regin algorithm
     *                        <p>
     *                        <b>DEFAULT</b>:
     *                        <br/>
     *                        Uses BC plus a probabilistic AC_ZHANG propagator to get a compromise between BC and AC_ZHANG
     */
    default Constraint allDifferentUnderCondition(IntVar[] vars, Condition condition, boolean singleCondition, String consistency) {
        if (ref().getSolver().isLCG()) {
            throw new SolverException("Conditional AllDifferent constraint is not supported in LCG mode");
        }
        return new CondAllDifferent(vars, condition, consistency, singleCondition);
    }

    /**
     * Creates an allDifferent constraint subject to the given condition. More precisely:
     * <p>
     * IF <code>singleCondition</code>
     * for all X,Y in vars, condition(X) => X != Y
     * ELSE
     * for all X,Y in vars, condition(X) AND condition(Y) => X != Y
     *
     * @param vars            collection of variables
     * @param condition       condition defining which variables should be constrained
     * @param singleCondition specifies how to apply filtering
     */
    default Constraint allDifferentUnderCondition(IntVar[] vars, Condition condition, boolean singleCondition) {
        return allDifferentUnderCondition(vars, condition, singleCondition, CondAllDifferent.DEFAULT);
    }

    /**
     * Creates an allDifferent constraint for variables that are not equal to 0.
     * There can be multiple variables equal to 0.
     *
     * @param vars collection of variables
     */
    default Constraint allDifferentExcept0(IntVar[] vars) {
        if (ref().getSolver().isLCG()) {
            return allDifferentExceptValues(vars, 0);
        }
        return allDifferentUnderCondition(vars, Condition.EXCEPT_0, true);
    }

    /**
     * Creates an allDifferent constraint for variables that are not equal to any of the specified values.
     * There can be multiple variables equal to 0.
     *
     * @param vars collection of variables
     */
    default Constraint allDifferentExceptValues(IntVar[] vars, int... values) {
        if (ref().getSolver().isLCG()) {
            if (ref().getSettings().warnUser()) {
                ref().getSolver().log().white().println(
                        "Warning: allDifferentExceptValues constraint is decomposed (due to LCG).");
            }
            ref().allDifferentExceptDec(vars, values);
            return ref().voidConstraint();
        }
        final IntIterableRangeSet svalues = new IntIterableRangeSet(values);
        if (svalues.size() == 1) {
            return allDifferentUnderCondition(vars, v -> !v.contains(svalues.min()), true);
        }
        return allDifferentUnderCondition(vars, v -> !svalues.intersect(v), true);
    }

    /**
     * Creates an AllDiffPrec constraint. The predecessors and successors matrix are built as following:
     * with n = |variables|, for all i in [0,n-1], if there is k such that predecessors[i][k] = j then variables[j] is a predecessor of variables[i].
     * Similarly, with n = |variables|, for all i in [0,n-1], if there is k such that successors[i][k] = j then variables[j] is a successor of variables[i].
     * The matrix should be built such that, if variables[i] is a predecessor of variables[j], then i is in successors[j] and vice versa.
     * <p>
     * filter should be one of the following (depending on the wanted filtering algorithm): BESSIERE, GREEDY, GREEDY_RC, GODET_RC, GODET_BC or DEFAULT (which is GODET_BC).
     *
     * @param variables    the variables
     * @param predecessors the predecessors matrix
     * @param successors   the successors matrix
     * @param filter       the name of the filtering scheme
     */
    default Constraint allDiffPrec(IntVar[] variables, int[][] predecessors, int[][] successors, String filter) {
        if (ref().getSolver().isLCG()) {
            throw new SolverException("AllDiffPrec constraint is not supported in LCG mode");
        }
        return new Constraint(
                ConstraintsName.ALLDIFFPREC,
                new PropAllDiffPrec(variables, predecessors, successors, filter)
        );
    }

    /**
     * Creates an AllDiffPrec constraint. The predecessors and successors matrix are built as following:
     * with n = |variables|, for all i in [0,n-1], if there is k such that predecessors[i][k] = j then variables[j] is a predecessor of variables[i].
     * Similarly, with n = |variables|, for all i in [0,n-1], if there is k such that successors[i][k] = j then variables[j] is a successor of variables[i].
     * The matrix should be built such that, if variables[i] is a predecessor of variables[j], then i is in successors[j] and vice versa.
     *
     * @param variables    the variables
     * @param predecessors the predecessors matrix
     * @param successors   the successors matrix
     */
    default Constraint allDiffPrec(IntVar[] variables, int[][] predecessors, int[][] successors) {
        return allDiffPrec(variables, predecessors, successors, "GODET_BC");
    }

    /**
     * Creates an AllDiffPrec constraint. The precedence matrix is built as following:
     * with n = |variables|, for all i,j in [0,n-1], precedence[i][j] = true iff precedence[j][i] = false iff variables[i] precedes variables[j].
     * <p>
     * filter should be one of the following (depending on the wanted filtering algorithm): BESSIERE, GREEDY, GREEDY_RC, GODET_RC, GODET_BC or DEFAULT (which is GODET_BC).
     *
     * @param variables  the variables
     * @param precedence the precedence matrix
     * @param filter     the name of the filtering scheme
     */
    default Constraint allDiffPrec(IntVar[] variables, boolean[][] precedence, String filter) {
        if (ref().getSolver().isLCG()) {
            throw new SolverException("AllDiffPrec constraint is not supported in LCG mode");
        }
        return new Constraint(
                ConstraintsName.ALLDIFFPREC,
                new PropAllDiffPrec(variables, precedence, filter)
        );
    }

    /**
     * Creates an AllDiffPrec constraint. The precedence matrix is built as following:
     * with n = |variables|, for all i,j in [0,n-1], precedence[i][j] = true iff precedence[j][i] = false iff variables[i] precedes variables[j].
     *
     * @param variables  the variables
     * @param precedence the precedence matrix
     */
    default Constraint allDiffPrec(IntVar[] variables, boolean[][] precedence) {
        return allDiffPrec(variables, precedence, "GODET_BC");
    }

    /**
     * Creates an allEqual constraint.
     * Ensures that all variables from vars take the same value.
     *
     * @param vars list of variables
     * @throws IllegalArgumentException when the array of variables is either null or empty.
     * @implNote This constraint is reformulated as an atMostNValues constraint, with bound consistency.
     */
    default Constraint allEqual(IntVar... vars) {
        if (vars == null || vars.length == 0) {
            throw new IllegalArgumentException("The array of variables cannot be null or empty");
        }
        if (vars.length == 1) return ref().trueConstraint();
        if (ref().getSolver().isLCG()) {
            return atMostNValues(vars, ref().intVar(1), false);
        }
        return new Constraint(ConstraintsName.ATMOSTNVALUES,
                new PropAtMostNValues_BC(vars, ref().intVar(1)));
    }

    /**
     * Creates a notAllEqual constraint.
     * Ensures that all variables from vars take more than a single value.
     *
     * @param vars list of variables
     * @throws IllegalArgumentException when the array of variables is either null or empty.
     */
    default Constraint notAllEqual(IntVar... vars) {
        if (vars == null || vars.length == 0) {
            throw new IllegalArgumentException("The array of variables cannot be null or empty");
        }
        if (vars.length == 1) return ref().trueConstraint();
        return atLeastNValues(vars, ref().intVar(2), false);
    }

    /**
     * Creates an among constraint.
     * nbVar is the number of variables of the collection vars that take their value in values.
     * <br/><a href="http://www.emn.fr/x-info/sdemasse/gccat/Camong.html">gccat among</a>
     * <br/>
     * Propagator :
     * C. Bessiere, E. Hebrard, B. Hnich, Z. Kiziltan, T. Walsh,
     * Among, common and disjoint Constraints
     * CP-2005
     *
     * @param nbVar  a variable
     * @param vars   vector of variables
     * @param values set of values
     */
    default Constraint among(IntVar nbVar, IntVar[] vars, int[] values) {
        int[] vls = new TIntHashSet(values).toArray(); // remove double occurrences
        Arrays.sort(vls);
        if (ref().getSolver().isLCG()) {
            if (ref().getSettings().warnUser()) {
                ref().getSolver().log().white().println("Warning: among constraint is decomposed (due to LCG).");
            }
            IntVar[] cs = ref().intVarArray(vls.length, 0, vars.length);
            for (int i = 0; i < vls.length; i++) {
                ref().count(vls[i], vars, cs[i]).post();
            }
            return ref().sum(cs, "=", nbVar);
        }
        // sort
        return new Constraint(ConstraintsName.AMONG, new PropAmongGAC(ArrayUtils.concat(vars, nbVar), vls));
    }

    /**
     * Creates an and constraint that is satisfied if all boolean variables in <i>bools</i> are true
     *
     * @param bools an array of boolean variable
     * @return a constraint and ensuring that variables in <i>bools</i> are all set to true
     * @throws IllegalArgumentException when the array of variables is either null or empty.
     */
    default Constraint and(BoolVar... bools) {
        if (bools == null || bools.length == 0) {
            throw new IllegalArgumentException("The array of variables cannot be null or empty");
        }
        if (bools.length == 1) {
            return ref().arithm(bools[0], "=", 1);
        }
        Model s = bools[0].getModel();
        IntVar sum = s.intVar(0, bools.length, true);
        s.sum(bools, "=", sum).post();
        return s.arithm(sum, "=", bools.length);
    }

    /**
     * Creates an and constraint that is satisfied if all constraints in <i>cstrs</i> are satisfied
     * BEWARE: this should not be used to post several constraints at once but in a reification context
     *
     * @param cstrs an array of constraints
     * @return a constraint and ensuring that all constraints in <i>cstrs</i> are satisfied
     */
    default Constraint and(Constraint... cstrs) {
        BoolVar[] bools = new BoolVar[cstrs.length];
        for (int i = 0; i < cstrs.length; i++) {
            bools[i] = cstrs[i].reify();
        }
        return and(bools);
    }

    /**
     * Creates an atLeastNValue constraint.
     * Let N be the number of distinct values assigned to the variables of the vars collection.
     * Enforce condition N >= nValues to hold.
     * <p>
     * This embeds a light propagator by default.
     * Additional filtering algorithms can be added.
     *
     * @param vars    collection of variables
     * @param nValues limit variable
     * @param AC      additional filtering algorithm, domain filtering algorithm derivated from (Soft)AllDifferent
     */
    default Constraint atLeastNValues(IntVar[] vars, IntVar nValues, boolean AC) {
        if (ref().getSolver().isLCG()) {
            if (ref().getSettings().warnUser()) {
                ref().getSolver().log().white().println("Warning: atMostNValues constraint is decomposed (due to LCG).");
            }
            int[] vals = getDomainUnion(vars);
            BoolVar[] vs = ref().boolVarArray(vals.length);
            int k = 0;
            for (int v : vals) {
                BoolVar[] bs = new BoolVar[vars.length];
                for (int i = 0; i < vars.length; i++) {
                    bs[i] = ref().isEq(vars[i], v);
                }
                ref().addClausesBoolOrArrayEqVar(bs, vs[k++]);
            }
            return ref().sum(vs, ">=", nValues);
        }
        if (AC) {
            return new Constraint(ConstraintsName.ATLEASTNVALUES, new PropAtLeastNValues(vars, nValues),
                    new PropAtLeastNValues_AC(vars, nValues));
        } else {
            return new Constraint(ConstraintsName.ATLEASTNVALUES, new PropAtLeastNValues(vars, nValues));
        }
    }

    /**
     * Creates an atMostNValue constraint.
     * Let N be the number of distinct values assigned to the variables of the vars collection.
     * Enforce condition N <= nValues to hold.
     * <p>
     * This embeds a light propagator by default.
     * Additional filtering algorithms can be added.
     *
     * @param vars    collection of variables
     * @param nValues limit variable
     * @param STRONG  "AMNV<Gci|MDRk|R13>" Filters the conjunction of AtMostNValue and disequalities
     *                (see Fages and Lap&egrave;gue Artificial Intelligence 2014)
     *                automatically detects disequalities and allDifferent constraints.
     *                Presumably useful when nValues must be minimized.
     */
    default Constraint atMostNValues(IntVar[] vars, IntVar nValues, boolean STRONG) {
        int[] vals = getDomainUnion(vars);
        if (ref().getSolver().isLCG()) {
            if (ref().getSettings().warnUser()) {
                ref().getSolver().log().white().println("Warning: atMostNValues constraint is decomposed (due to LCG).");
            }
            BoolVar[] vs = ref().boolVarArray(vals.length);
            int k = 0;
            for (int v : vals) {
                BoolVar[] bs = new BoolVar[vars.length];
                for (int i = 0; i < vars.length; i++) {
                    bs[i] = ref().isEq(vars[i], v);
                }
                ref().addClausesBoolOrArrayEqVar(bs, vs[k++]);
            }
            return ref().sum(vs, "<=", nValues);
        }
        if (STRONG) {
            Gci gci = new Gci(vars);
            R[] rules = new R[]{new R1(), new R3(vars.length, nValues.getModel())};
            return new Constraint(ConstraintsName.ATMOSTNVALUES, new PropAtMostNValues(vars, vals, nValues),
                    new PropAMNV(vars, nValues, gci, new MDRk(gci), rules));
        } else {
            return new Constraint(ConstraintsName.ATMOSTNVALUES, new PropAtMostNValues(vars, vals, nValues));
        }
    }

    /**
     * Creates a BinPacking constraint.
     * Bin Packing formulation:
     * forall b in [0,binLoad.length-1],
     * binLoad[b]=sum(itemSize[i] | i in [0,itemSize.length-1], itemBin[i] = b+offset
     * forall i in [0,itemSize.length-1], itemBin is in [offset,binLoad.length-1+offset],
     *
     * @param itemBin  IntVar representing the bin of each item
     * @param itemSize int representing the size of each item
     * @param binLoad  IntVar representing the load of each bin (i.e. the sum of the size of the items in it)
     * @param offset   0 by default but typically 1 if used within MiniZinc
     *                 (which counts from 1 to n instead of from 0 to n-1)
     */
    default Constraint binPacking(IntVar[] itemBin, int[] itemSize, IntVar[] binLoad, int offset) {
        if (itemBin.length != itemSize.length) {
            throw new SolverException("itemBin and itemSize arrays should have same size");
        }
        // redundant filtering
        int sum = 0;
        for (int i = 0; i < itemSize.length; i++) {
            sum += itemSize[i];
        }

        int maxCapa = binLoad[0].getUB();
        for (int j = 1; j < binLoad.length; j++) {
            maxCapa = Math.max(maxCapa, binLoad[j].getUB());
        }
        int thresholdCapa = (int) Math.ceil(1.0 * maxCapa / 2);
        List<IntVar> list = new ArrayList<>(itemBin.length);
        for (int i = 0; i < itemBin.length; i++) {
            if (itemSize[i] > thresholdCapa) {
                list.add(itemBin[i]);
            }
        }
        if (ref().getSolver().isLCG()) {
            if (ref().getSettings().warnUser()) {
                ref().getSolver().log().white().println("Warning: binPacking constraint is decomposed (due to LCG).");
            }
            for (int i = 0; i < itemBin.length; i++) {
                ref().member(itemBin[i], offset, binLoad.length - 1 + offset).post();
            }
            for (int i = 0; i < binLoad.length; i++) {
                IntVar[] loads = new IntVar[itemSize.length];
                for (int j = 0; j < itemSize.length; j++) {
                    loads[j] = ref().intView(itemSize[j], ref().isEq(itemBin[j], i + offset), 0);
                }
                ref().sum(loads, "=", binLoad[i]).post();
            }
            ref().sum(binLoad, "=", sum).post();
            if (!list.isEmpty()) {
                ref().allDifferent(list.toArray(new IntVar[0])).post();
            }
            return ref().voidConstraint();
        }
        return Constraint.merge(
                ConstraintsName.BINPACKING,
                new Constraint(ConstraintsName.BINPACKING, new PropBinPacking(itemBin, itemSize, binLoad, offset)),
                ref().sum(binLoad, "=", sum),
                !list.isEmpty() ? ref().allDifferent(list.toArray(new IntVar[0])) : null
        );
    }

    /**
     * Creates a channeling constraint between an integer variable and a set of boolean variables.
     * Maps the boolean assignments variables bVars with the standard assignment variable var. <br>
     * var = i <-> bVars[i-offset] = 1
     * <p>
     * Supports both enumerated domains (arc consistency) and bounded domains
     * (bound consistency via bound-tightening in {@link PropEnumDomainChanneling}).
     * With LCG, explanations require equality literals, which bounded domains do not provide:
     * an enumerated copy of {@code var} is then channeled instead.
     * </p>
     *
     * @param bVars  array of boolean variables
     * @param var    observed variable
     * @param offset 0 by default but typically 1 if used within MiniZinc
     *               (which counts from 1 to n instead of from 0 to n-1)
     */
    default Constraint boolsIntChanneling(BoolVar[] bVars, IntVar var, int offset) {
        if (ref().getSolver().isLCG() && !var.hasEnumeratedDomain()) {
            IntVar enumV = ref().intVar(ref().generateName("CHANNELING_"), var.getLB(), var.getUB(), false);
            // Posting the copy is safe: its definition is functional and total (same bounds as var),
            // so it does not restrict var when the returned constraint is reified.
            ref().arithm(enumV, "=", var).post();
            return new Constraint(ConstraintsName.BOOLCHANNELING, new PropEnumDomainChanneling(bVars, enumV, offset));
        }
        return new Constraint(ConstraintsName.BOOLCHANNELING, new PropEnumDomainChanneling(bVars, var, offset));
    }

    /**
     * Creates a channeling constraint between an integer variable and a set of bit variables.
     * Ensures that var = 2<sup>0</sup>*BIT_1 + 2<sup>1</sup>*BIT_2 + ... 2<sup>n-1</sup>*BIT_n.
     * <br/>
     * BIT_1 is related to the first bit of OCTET (2^0),
     * BIT_2 is related to the first bit of OCTET (2^1), etc.
     * <br/>
     * The upper bound of var is given by 2<sup>n</sup>, where n is the size of the array bits.
     *
     * @param bits the array of bits
     * @param var  the numeric value
     * @implNote This constraint is transformed into a table constraint
     * @see #table(IntVar[], Tuples)
     */
    default Constraint bitsIntChanneling(BoolVar[] bits, IntVar var) {
        int s = bits.length;
        int max = (int) Math.pow(2, s) - 1;
        Tuples tuples = new Tuples(true);
        for (int v = 0; v <= max; v++) {
            if (var.contains(v)) {
                int[] t = new int[s + 1];
                for (int b = 0; b < s; b++) {
                    t[b] = ((v >>> b) & 1) != 0 ? 1 : 0;
                }
                t[s] = v;
                tuples.add(t);
            }
        }
        return table(ArrayUtils.append(bits, new IntVar[]{var}), tuples);
    }

    /**
     * Creates an channeling constraint between an integer variable and a set of clauses.
     * Link each value from the domain of var to two boolean variable:
     * one reifies the equality to the i^th value of the variable domain,
     * the other reifies the less-or-equality to the i^th value of the variable domain.
     * Contract: eVars.lenght == lVars.length == var.getUB() - var.getLB() + 1
     * Contract: var is not a boolean variable
     *
     * @param var   an Integer variable
     * @param eVars array of EQ boolean variables
     * @param lVars array of LQ boolean variables
     */
    default Constraint clausesIntChanneling(IntVar var, BoolVar[] eVars, BoolVar[] lVars) {
        if (ref().getSolver().isLCG()) {
            throw new SolverException("ClausesIntChanneling constraint is not supported in LCG mode");
        }
        return new Constraint(ConstraintsName.CLAUSESINTCHANNELING, new PropClauseChanneling(var, eVars, lVars));
    }

    /**
     * Creates a circuit constraint which ensures that
     * <p/> the elements of vars define a covering circuit
     * <p/> where vars[i] = offset+j means that j is the successor of i.
     * <p>
     * Filtering algorithms:
     * <p/> subtour elimination : Caseau & Laburthe (ICLP'97)
     * <p/> allDifferent GAC algorithm: R&eacute;gin (AAAI'94)
     * <p/> dominator-based filtering: Fages & Lorca (CP'11)
     * <p/> Strongly Connected Components based filtering (Cambazar & Bourreau JFPC'06 and Fages and Lorca TechReport'12)
     *
     * @param vars vector of variables which take their value in [offset,offset+|vars|-1]
     * @return a circuit constraint
     */
    default Constraint circuit(IntVar[] vars) {
        return circuit(vars, 0);
    }

    /**
     * Creates a circuit constraint which ensures that
     * <p/> the elements of vars define a covering circuit
     * <p/> where vars[i] = offset+j means that j is the successor of i.
     * <p>
     * Filtering algorithms:
     * <p/> subtour elimination : Caseau & Laburthe (ICLP'97)
     * <p/> allDifferent GAC algorithm: R&eacute;gin (AAAI'94)
     * <p/> dominator-based filtering: Fages & Lorca (CP'11)
     * <p/> Strongly Connected Components based filtering (Cambazar & Bourreau JFPC'06 and Fages and Lorca TechReport'12)
     *
     * @param vars   vector of variables which take their value in [offset,offset+|vars|-1]
     * @param offset 0 by default but typically 1 if used within MiniZinc
     *               (which counts from 1 to n instead of from 0 to n-1)
     * @return a circuit constraint
     */
    default Constraint circuit(IntVar[] vars, int offset) {
        return circuit(vars, offset, CircuitConf.RD);
    }

    /**
     * Creates a circuit constraint which ensures that
     * <p/> the elements of vars define a covering circuit
     * <p/> where vars[i] = offset+j means that j is the successor of i.
     * <p>
     * Filtering algorithms:
     * <p/> subtour elimination : Caseau & Laburthe (ICLP'97)
     * <p/> allDifferent GAC algorithm: R&eacute;gin (AAAI'94)
     * <p/> dominator-based filtering: Fages & Lorca (CP'11)
     * <p/> Strongly Connected Components based filtering (Cambazard & Bourreau JFPC'06 and Fages and Lorca TechReport'12)
     * <p/> See Fages PhD Thesis (2014) for more information
     *
     * @param vars   vector of variables which take their value in [offset,offset+|vars|-1]
     * @param offset 0 by default but typically 1 if used within MiniZinc
     *               (which counts from 1 to n instead of from 0 to n-1)
     * @param conf   filtering options
     * @return a circuit constraint
     */
    default Constraint circuit(IntVar[] vars, int offset, CircuitConf conf) {
        if (ref().getSolver().isLCG()) {
            if (ref().getSettings().warnUser()) {
                ref().getSolver().log().white().println(
                        "Warning: circuit constraint restricted to LIGHT filtering options.");
            }
            conf = CircuitConf.LIGHT;
        }
        Propagator<?>[] props;
        if (conf == CircuitConf.LIGHT) {
            props = new Propagator[]{new PropNoSubtour(vars, offset)};
        } else {
            props = new Propagator[]{
                    new PropNoSubtour(vars, offset),
                    new PropCircuit_ArboFiltering(vars, offset, conf),
                    new PropCircuit_AntiArboFiltering(vars, offset, conf),
                    new PropCircuitSCC(vars, offset, conf)
            };
        }
        Constraint alldiff = allDifferent(vars, "AC");
        alldiff.ignore();
        return new Constraint(ConstraintsName.CIRCUIT, ArrayUtils.append(alldiff.propagators, props));
    }

    /**
     * Creates a regular constraint that supports a cost function.
     * Ensures that the assignment of a sequence of variables is recognized by costAutomaton, a deterministic finite automaton,
     * and that the sum of the costs associated to each assignment is bounded by the cost variable.
     * This version allows to specify different costs according to the automaton state at which the assignment occurs
     * (i.e. the transition starts)
     *
     * @param vars          sequence of variables
     * @param cost          cost variable
     * @param costAutomaton a deterministic finite automaton defining the regular language and the costs
     *                      Can be built with method CostAutomaton.makeSingleResource(...)
     */
    default Constraint costRegular(IntVar[] vars, IntVar cost, ICostAutomaton costAutomaton) {
        if (ref().getSolver().isLCG()) {
            throw new SolverException("costRegular constraint is not supported in LCG mode");
        }
        return new CostRegular(vars, cost, costAutomaton);
    }

    /**
     * Creates a count constraint.
     * Let N be the number of variables of the vars collection assigned to the value <i>value</i>;
     * Enforce condition N = limit to hold.
     * <p>
     *
     * @param value an int
     * @param vars  a vector of variables
     * @param limit a variable
     */
    default Constraint count(int value, IntVar[] vars, IntVar limit) {
        if (ref().getSolver().isLCG()) {
            if (ref().getSettings().warnUser()) {
                ref().getSolver().log().white().println("Warning: count constraint is decomposed (due to LCG).");
            }
            BoolVar[] bs = new BoolVar[vars.length];
            for (int i = 0; i < vars.length; i++) {
                bs[i] = ref().isEq(vars[i], value);
            }
            return ref().sum(bs, "=", limit);
        }
        return new Constraint(ConstraintsName.COUNT, new PropCount_AC(vars, value, limit));
    }

    /**
     * Creates a count constraint.
     * Let N be the number of variables of the vars collection assigned to the value {@code value};
     * Enforce condition N = limit to hold.
     * <p>
     * Every value of {@code value} is supported when its domain is enumerated (arc consistency);
     * only its bounds are guaranteed to be supported when its domain is bounded (bound consistency),
     * since interior values of a bounded domain cannot be removed.
     * </p>
     *
     * @param value a variable
     * @param vars  a vector of variables
     * @param limit a variable
     */
    default Constraint count(IntVar value, IntVar[] vars, IntVar limit) {
        if (value.isInstantiated()) {
            return count(value.getValue(), vars, limit);
        }
        if (ref().getSolver().isLCG()) {
            if (ref().getSettings().warnUser()) {
                ref().getSolver().log().white().println("Warning: count constraint is decomposed (due to LCG).");
            }
            BoolVar[] bs = ref().boolVarArray(vars.length);
            for (int i = 0; i < vars.length; i++) {
                ref().reifXrelYC(vars[i], "=", value, 0, bs[i]);
            }
            return ref().sum(bs, "=", limit);
        }
        return new Constraint(ConstraintsName.COUNT, new PropCountVar(vars, value, limit));
    }

    /**
     * <p>
     * Create a decreasing constraint which ensures that the variables in {@code vars} are decreasing.
     * The {@code delta} parameter allows to adjust the bounds.
     * </p>
     * <p>That is: (X_0 &ge; X_1 + delta) &and; (X_1 &ge; X_2 + delta) &and; ...</p>
     *
     * @param vars  variables to maintain in decreasing order
     * @param delta set to 0 for &ge;, to 1 for &gt;, and so on
     * @return a decreasing constraint
     */
    default Constraint decreasing(IntVar[] vars, int delta) {
        IntVar[] rvars = vars.clone();
        ArrayUtils.reverse(rvars);
        return increasing(rvars, delta);
    }

    /**
     * Creates a diffN constraint. Constrains each rectangle<sub>i</sub>, given by their origins X<sub>i</sub>,Y<sub>i</sub>
     * and sizes width<sub>i</sub>,height<sub>i</sub>, to be non-overlapping.
     *
     * @param X                      collection of coordinates in first dimension
     * @param Y                      collection of coordinates in second dimension
     * @param width                  collection of width (each duration should be > 0)
     * @param height                 collection of height (each height should be >= 0)
     * @param addCumulativeReasoning indicates whether or not redundant cumulative constraints should be put on each dimension (advised)
     * @return a non-overlapping constraint
     */
    default Constraint diffN(IntVar[] X, IntVar[] Y, IntVar[] width, IntVar[] height, boolean addCumulativeReasoning) {
        Model model = X[0].getModel();
        Constraint diffNCons = new Constraint(
                ConstraintsName.DIFFN,
                new PropDiffN(X, Y, width, height)
        );
        if (ref().getSolver().isLCG()) {
            if (ref().getSettings().warnUser()) {
                ref().getSolver().log().white().println("Warning: diffN constraint is simplified (due to LCG).");
            }
            addCumulativeReasoning = false;
        }
        if (addCumulativeReasoning) {
            IntVar[] EX = new IntVar[X.length];
            IntVar[] EY = new IntVar[X.length];
            Task[] TX = new Task[X.length];
            Task[] TY = new Task[X.length];
            int minx = Integer.MAX_VALUE / 2;
            int maxx = Integer.MIN_VALUE / 2;
            int miny = Integer.MAX_VALUE / 2;
            int maxy = Integer.MIN_VALUE / 2;
            for (int i = 0; i < X.length; i++) {
                EX[i] = model.intVar(model.generateName("diffN_"), X[i].getLB() + width[i].getLB(), X[i].getUB() + width[i].getUB(), true);
                EY[i] = model.intVar(model.generateName("diffN_"), Y[i].getLB() + height[i].getLB(), Y[i].getUB() + height[i].getUB(), true);
                TX[i] = new Task(X[i], width[i], EX[i]);
                TY[i] = new Task(Y[i], height[i], EY[i]);
                minx = Math.min(minx, X[i].getLB());
                miny = Math.min(miny, Y[i].getLB());
                maxx = Math.max(maxx, X[i].getUB() + width[i].getUB());
                maxy = Math.max(maxy, Y[i].getUB() + height[i].getUB());
            }
            IntVar maxX = model.intVar(model.generateName("diffN_"), minx, maxx, true);
            IntVar minX = model.intVar(model.generateName("diffN_"), minx, maxx, true);
            IntVar diffX = model.intVar(model.generateName("diffN_"), 0, maxx - minx, true);
            IntVar maxY = model.intVar(model.generateName("diffN_"), miny, maxy, true);
            IntVar minY = model.intVar(model.generateName("diffN_"), miny, maxy, true);
            IntVar diffY = model.intVar(model.generateName("diffN_"), 0, maxy - miny, true);
            return Constraint.merge(ConstraintsName.DIFFNWITHCUMULATIVE,
                    diffNCons,
                    min(minX, X), max(maxX, EX), scalar(new IntVar[]{maxX, minX}, new int[]{1, -1}, "=", diffX),
                    model.cumulative(TX, height, diffY),
                    min(minY, Y), max(maxY, EY), scalar(new IntVar[]{maxY, minY}, new int[]{1, -1}, "=", diffY),
                    model.cumulative(TY, width, diffX)
            );
        } else {
            return diffNCons;
        }
    }

    /**
     * Creates a diffN constraint with <i>k</i> dimensions.
     * Each orthotope<sub>i</sub>, given by their origins X<sub>i,j</sub>
     * and sizes l<sub>i,j</sub> should be non-overlapping on at least one dimension <i>0 ≤ j < k</i>.
     *
     * @param X collection of orthotopes
     * @param l collection of lengths (each length should be > 0)
     * @return a non-overlapping constraint
     * @implNote This constraint is more general than {@link #diffN(IntVar[], IntVar[], IntVar[], IntVar[], boolean)}  that only considers 2 dimensions.
     * However, it is also more complex and less efficient.
     * @see #diffN(IntVar[][], int[][])
     */
    default Constraint diffN(IntVar[][] X,
                             int[][] l) {
        return new Constraint(
                ConstraintsName.DIFFN,
                new PropSweepBasedDiffN(X, l));
    }


    /**
     * Creates a element constraint: value = table[index-offset]
     * where table is an array of variables.
     *
     * @param value  value variable
     * @param table  array of variables
     * @param index  index variable in range [offset,offset+|table|-1]
     * @param offset int offset, generally 0
     */
    default Constraint element(IntVar value, IntVar[] table, IntVar index, int offset) {
        if (Stream.of(table).allMatch(Variable::isAConstant)) {
            return element(value, Stream.of(table).mapToInt(IntVar::getValue).toArray(), index, offset);
        } else {
            // with LCG, PropElementV_fast explains with equality literals of the index,
            // which bounded variables do not provide
            index = VariableUtils.enumeratedCopies(ref(), new IntVar[]{index})[0];
            // uses two propagator to perform a fix point
            return new Constraint(
                    ConstraintsName.ELEMENT,
                    new PropElementV_fast(value, table, ref().intView(1, index, -offset)));
        }
    }

    /**
     * Creates a global cardinality constraint (GCC):
     * Each value values[i] should be taken by exactly occurrences[i] variables of vars.
     * <br/>
     * Uses {@link GlobalCardinality#defaultConsistency()} (see
     * {@link #globalCardinality(IntVar[], int[], IntVar[], boolean, String)}) — {@code "BC"}
     * unless overridden via the {@value GlobalCardinality#CONSISTENCY_PROPERTY} system property.
     *
     * @param vars        collection of variables
     * @param values      collection of constrained values
     * @param occurrences collection of cardinality variables
     * @param closed      restricts domains of vars to values if set to true
     */
    default Constraint globalCardinality(IntVar[] vars, int[] values, IntVar[] occurrences, boolean closed) {
        return globalCardinality(vars, values, occurrences, closed,
                GlobalCardinality.defaultConsistency().name());
    }

    /**
     * Creates a global cardinality constraint (GCC):
     * Each value values[i] should be taken by exactly occurrences[i] variables of vars.
     *
     * @param vars        collection of variables
     * @param values      collection of constrained values
     * @param occurrences collection of cardinality variables
     * @param closed      restricts domains of vars to values if set to true
     * @param consistency consistency level, among {"DEFAULT", "BC", "AC"}
     *                    <p>
     *                    <b>DEFAULT</b>:
     *                    <br/>
     *                    Fast filtering, without any well-defined level of consistency.
     *                    <p>
     *                    <b>BC</b>:
     *                    <br/>
     *                    Bound-consistency, based on:
     *                    C.-G. Quimper, P. van Beek, A. Lopez-Ortiz, A. Golynski, and S.B. Sadjad.
     *                    "An efficient bounds consistency algorithm for the global cardinality
     *                    constraint." CP-2003.
     *                    Posted in addition to the {@code "DEFAULT"} filtering.
     *                    <p>
     *                    <b>AC</b>:
     *                    <br/>
     *                    Arc-consistency, based on:
     *                    J.-C. Regin. "Generalized Arc Consistency for Global Cardinality
     *                    Constraint." AAAI-96.
     *                    Posted in addition to the {@code "DEFAULT"} filtering.
     */
    default Constraint globalCardinality(IntVar[] vars, int[] values, IntVar[] occurrences,
                                          boolean closed, String consistency) {
        if (ref().getSolver().isLCG()) {
            if (ref().getSettings().warnUser()) {
                ref().getSolver().log().white().println("Warning: globalCardinality constraint is decomposed (due to LCG).");
            }
            for (int i = 0; i < values.length; i++) {
                ref().count(values[i], vars, occurrences[i]).post();
            }
            if (closed) {
                for (int i = 0; i < vars.length; i++) {
                    ref().member(vars[i], values).post();
                }
            }
            return ref().voidConstraint();
        }
        assert values.length == occurrences.length;
        if (closed) {
            TIntArrayList toAdd = new TIntArrayList();
            TIntSet givenValues = new TIntHashSet();
            for (int i : values) {
                assert !givenValues.contains(i);
                givenValues.add(i);
            }
            for (IntVar variable : vars) {
                int ub = variable.getUB();
                for (int k = variable.getLB(); k <= ub; k = variable.nextValue(k)) {
                    if (!givenValues.contains(k) && !toAdd.contains(k)) {
                        toAdd.add(k);
                    }
                }
            }
            if (!toAdd.isEmpty()) {
                int n2 = values.length + toAdd.size();
                int[] v2 = new int[n2];
                IntVar[] cards = new IntVar[n2];
                System.arraycopy(values, 0, v2, 0, values.length);
                System.arraycopy(occurrences, 0, cards, 0, values.length);
                for (int i = values.length; i < n2; i++) {
                    v2[i] = toAdd.get(i - values.length);
                    cards[i] = vars[0].getModel().intVar(0);
                }
                return new GlobalCardinality(vars, v2, cards, consistency);
            }
        }
        return new GlobalCardinality(vars, values, occurrences, consistency);
    }

    /**
     * <p>
     * Create an increasing constraint which ensures that the variables in {@code vars} are increasing.
     * The {@code delta} parameter allows to adjust the bounds.
     * </p>
     * <p>That is: (X_0 + delta &le; X_1) &and; (X_1 + delta &le; X_2) &and; ...</p>
     *
     * @param vars  variables to maintain in increasing order
     * @param delta set to 0 for &le;, to 1 for &lt;, and so on
     * @return an increasing constraint
     */
    default Constraint increasing(IntVar[] vars, int delta) {
        if (ref().getSolver().isLCG()) {
            if (ref().getSettings().warnUser()) {
                ref().getSolver().log().white().println("Warning: increasing constraint is decomposed (due to LCG).");
            }
            for (int i = 0; i < vars.length - 1; i++) {
                ref().arithm(vars[i], "<=", vars[i + 1], "-", delta).post();
            }
            return ref().voidConstraint();
        }
        return new Constraint(ConstraintsName.INCREASING, new PropIncreasing(vars, delta));
    }

    /**
     * Creates an inverse channeling between vars1 and vars2:
     * vars1[i] = j <=> vars2[j] = i
     * Performs AC if domains are enumerated.
     * If not, then it works on bounds without guaranteeing BC
     * (enumerated domains are strongly recommended)
     * <p>
     * Beware you should have |vars1| = |vars2|
     *
     * @param vars1 vector of variables which take their value in [0,|vars2|-1]
     * @param vars2 vector of variables which take their value in [0,|vars1|-1]
     */
    default Constraint inverseChanneling(IntVar[] vars1, IntVar[] vars2) {
        return inverseChanneling(vars1, vars2, 0, 0);
    }

    /**
     * Creates an inverse channeling between vars1 and vars2:
     * vars1[i-offset2] = j <=> vars2[j-offset1] = i
     * Performs AC if domains are enumerated.
     * If not, then it works on bounds without guaranteeing BC
     * (enumerated domains are strongly recommended)
     * <p>
     * Beware you should have |vars1| = |vars2|
     *
     * @param vars1   vector of variables which take their value in [offset1,offset1+|vars2|-1]
     * @param vars2   vector of variables which take their value in [offset2,offset2+|vars1|-1]
     * @param offset1 lowest value in vars1 (most often 0)
     * @param offset2 lowest value in vars2 (most often 0)
     */
    default Constraint inverseChanneling(IntVar[] vars1, IntVar[] vars2, int offset1, int offset2) {
        return inverseChanneling(vars1, vars2, offset1, offset2, false);
    }

    /**
     * Creates an inverse channeling between vars1 and vars2:
     * vars1[i-offset2] = j <=> vars2[j-offset1] = i
     * Performs AC if domains are enumerated.
     * If not, then it works on bounds without guaranteeing BC
     * (enumerated domains are strongly recommended)
     * <p>
     * Beware you should have |vars1| = |vars2|
     *
     * @param vars1   vector of variables which take their value in [offset1,offset1+|vars2|-1]
     * @param vars2   vector of variables which take their value in [offset2,offset2+|vars1|-1]
     * @param offset1 lowest value in vars1 (most often 0)
     * @param offset2 lowest value in vars2 (most often 0)
     * @param ac      use AC level for embedded alldifferent, if false, domains are scanned
     */
    default Constraint inverseChanneling(IntVar[] vars1, IntVar[] vars2, int offset1, int offset2, boolean ac) {
        if (vars1.length != vars2.length)
            throw new SolverException(Arrays.toString(vars1) + " and " + Arrays.toString(vars2) + " should have same size");
        // with LCG, PropInverseChannelBC explains with equality literals, which bounded variables do not provide
        vars1 = VariableUtils.enumeratedCopies(ref(), vars1);
        vars2 = VariableUtils.enumeratedCopies(ref(), vars2);
        boolean allEnum = true;
        for (int i = 0; i < vars1.length && allEnum; i++) {
            if (!(vars1[i].hasEnumeratedDomain() && vars2[i].hasEnumeratedDomain())) {
                allEnum = false;
            }
        }
        if (ac) {
            allEnum = true;
        }
        Propagator<IntVar> ip = allEnum ? new PropInverseChannelAC(vars1, vars2, offset1, offset2)
                : new PropInverseChannelBC(vars1, vars2, offset1, offset2);
        Constraint alldiff1 = allDifferent(vars1, ac ? "AC" : "BC");
        alldiff1.ignore();
        Constraint alldiff2 = allDifferent(vars2, ac ? "AC" : "BC");
        alldiff2.ignore();
        return new Constraint(ConstraintsName.INVERSECHANNELING, ArrayUtils.append(
                alldiff1.getPropagators(),
                alldiff2.getPropagators(),
                new Propagator[]{ip}
        ));
    }

    /**
     * Creates an intValuePrecedeChain constraint.
     * Ensure that if there exists <code>j</code> such that X[j] = T, then, there must exist <code>i</code> < <code>j</code> such that
     * X[i] = S.
     *
     * @param X an array of variables
     * @param S a value
     * @param T another value
     */
    default Constraint intValuePrecedeChain(IntVar[] X, int S, int T) {
        // with LCG, the propagator explains with equality literals, which bounded variables do not provide
        X = VariableUtils.enumeratedCopies(ref(), X);
        return new Constraint(ConstraintsName.INT_VALUE_PRECEDE, new PropIntValuePrecedeChain(X, S, T));
    }

    /**
     * Creates an intValuePrecedeChain constraint.
     * Ensure that, for each pair of V[k] and V[l] of values in V, such that k < l,
     * if there exists <code>j</code> such that X[j] = V[l], then, there must exist <code>i</code> < <code>j</code> such that
     * X[i] = V[k].
     *
     * @param X array of variables
     * @param V array of (distinct) values
     */
    default Constraint intValuePrecedeChain(IntVar[] X, int[] V) {
        if (V.length > 1) {
            // with LCG, the propagator explains with equality literals, which bounded variables do not provide
            X = VariableUtils.enumeratedCopies(ref(), X);
            TIntHashSet values = new TIntHashSet();
            PropIntValuePrecedeChain[] ps = new PropIntValuePrecedeChain[V.length - 1];
            values.add(V[0]);
            for (int i = 1; i < V.length; i++) {
                if (values.contains(V[i])) {
                    throw new SolverException("\"int_value_precede\" requires V to be made of distinct values");
                }
                values.add(V[i]);
                ps[i - 1] = new PropIntValuePrecedeChain(X, V[i - 1], V[i]);
            }
            return new Constraint(ConstraintsName.INT_VALUE_PRECEDE, ps);
        } else {
            return ref().trueConstraint();
        }
    }

    /**
     * Creates a knapsack constraint.
     * Ensures that :
     * <br/>- occurrences[i] * weight[i] = weightSum
     * <br/>- occurrences[i] * energy[i] = energySum
     * <br/>and maximizing the value of energySum.
     * <p>
     * <p>
     * A knapsack constraint
     * <a href="http://en.wikipedia.org/wiki/Knapsack_problem">wikipedia</a>:<br/>
     * "Given a set of items, each with a weight and an energy value,
     * determine the count of each item to include in a collection so that
     * the total weight is less than or equal to a given limit and the total value is as large as possible.
     * It derives its name from the problem faced by someone who is constrained by a fixed-size knapsack
     * and must fill it with the most useful items."
     * The limit over weightSum has to be specified either in its domain or with an additional constraint:
     * <pre>
     *     model.post(solver.arithm(weightSum, "<=", limit);
     * </pre>
     *
     * @param occurrences number of occurrences of every item
     * @param weightSum   load of the knapsack
     * @param energySum   profit of the knapsack
     * @param weight      weight of each item (must be >=0)
     * @param energy      energy of each item (must be >=0)
     */
    default Constraint knapsack(IntVar[] occurrences, IntVar weightSum, IntVar energySum,
                                int[] weight, int[] energy) {
        Constraint scalar1 = scalar(occurrences, weight, "=", weightSum);
        scalar1.ignore();
        Constraint scalar2 = scalar(occurrences, energy, "=", energySum);
        scalar2.ignore();

        List<BoolVar> bs = new ArrayList<>();
        List<Integer> es = new ArrayList<>();
        List<Integer> ws = new ArrayList<>();
        for (int i = 0; i < occurrences.length; i++) {
            if (occurrences[i].isBool()) {
                bs.add((BoolVar) occurrences[i]);
                es.add(energy[i]);
                ws.add(weight[i]);
            } else {
                assert occurrences[i].getLB() >= 0;
                int nb = occurrences[i].getUB();
                BoolVar[] doms = new BoolVar[nb];
                for (int k = 0; k < nb; k++) {
                    doms[k] = ref().isGeq(occurrences[i], k + 1);
                    bs.add(doms[k]);
                    es.add(energy[i]);
                    ws.add(weight[i]);
                }
            }
        }
        if (ref().getSolver().isLCG()) {
            if (ref().getSettings().warnUser()) {
                ref().getSolver().log().white().println("Warning: weaker version of knapsack constraint (due to LCG).");
            }
            return new Constraint(
                ConstraintsName.KNAPSACK,
                ArrayUtils.append(
                    scalar1.propagators,
                    scalar2.propagators,
                    new Propagator[]{new PropKnapsack(occurrences, weightSum, energySum, weight, energy)}
                )
            );
        }
        return new Constraint(
             ConstraintsName.KNAPSACK,
             ArrayUtils.append(
                 scalar1.propagators,
                 scalar2.propagators,
                 new Propagator[]{
                        new PropKnapsack(occurrences, weightSum, energySum, weight, energy),
                        new PropKnapsackKatriel01(bs.toArray(new BoolVar[0]), weightSum, energySum,
                                                  ws.stream().mapToInt(k -> k).toArray(), es.stream().mapToInt(k -> k).toArray())
                }
            )
        );
    }

    /**
     * Creates a keySort constraint which ensures that the variables of SORTEDvars correspond to the variables
     * of vars according to a permutation stored in PERMvars (optional, can be null).
     * The variables of SORTEDvars are also sorted in increasing order wrt to K-size tuples.
     * The sort is stable, that is, ties are broken using the position of the tuple in vars.
     * <p>
     * <p>
     * For example:<br/>
     * - vars= (<4,2,2>,<2,3,1>,<4,2,1>,<1,3,0>)<br/>
     * - SORTEDvars= (<1,3,0>,<2,3,1>,<4,2,2>,<4,2,1>)<br/>
     * - PERMvars= (4,2,1,3)<br/>
     * - K = 2<br/>
     *
     * @param vars       a tuple of array of variables
     * @param PERMvars   array of permutation variables, domains should be [1,vars.length]  -- Can be null
     * @param SORTEDvars a tuple of array of variables sorted in increasing order
     * @param K          key prefix size (0 &le; k &le; m, where m is the size of the array of variable)
     * @return a keySort constraint
     * @implNote an {@link #allDifferent(IntVar...)} constraint is declared on <i>PERMvars</i>
     */
    default Constraint keySort(IntVar[][] vars, IntVar[] PERMvars, IntVar[][] SORTEDvars, int K) {
        if (ref().getSolver().isLCG()) {
            throw new SolverException("keySort constraint is not supported in LCG mode");
        }
        if (PERMvars == null) {
            int n = vars.length;
            PERMvars = new IntVar[n];
            for (int p = 0; p < n; p++) {
                PERMvars[p] = vars[0][0].getModel().intVar("p_" + (p + 1), 1, n, true);
            }
        }
        Constraint allDiff = ref().allDifferent(PERMvars);
        allDiff.ignore();
        return new Constraint(
            ConstraintsName.KEYSORT,
            ArrayUtils.append(
                allDiff.propagators,
                new Propagator[]{new PropKeysorting(vars, SORTEDvars, PERMvars, K)}
            )
        );
    }

    /**
     * Creates a lexChainLess constraint.
     * For each pair of consecutive vectors vars<sub>i</sub> and vars<sub>i+1</sub> of the vars collection
     * vars<sub>i</sub> is lexicographically strictly less than vars<sub>i+1</sub>
     *
     * @param vars collection of vectors of variables
     * @throws IllegalArgumentException when the array of variables is either null or empty.
     */
    default Constraint lexChainLess(IntVar[]... vars) {
        if (vars == null || vars.length == 0) {
            throw new IllegalArgumentException("The array of variables cannot be null or empty");
        }
        if (vars.length == 1) {
            return ref().trueConstraint();
        }
        if (ref().getSolver().isLCG()) {
            if (ref().getSettings().warnUser()) {
                ref().getSolver().log().white().println(
                        "Warning: lexChainLess constraint is turned a conjunction of lexLess constraints.");
            }
            for (int i = 0; i < vars.length - 1; i++) {
                ref().lexLess(vars[i], vars[i + 1]).post();
            }
            return ref().voidConstraint();
        }
        if (vars[0].length == 1) {
            // if the vectors are of size 1, then lexChainLess is equivalent to increasing
            IntVar[] rvars = new IntVar[vars.length];
            for (int i = 0; i < vars.length; i++) {
                rvars[i] = vars[i][0];
            }
            return increasing(rvars, 1);
        }
        return new Constraint(ConstraintsName.LEXCHAIN, new PropLexChain(vars, true));
    }

    /**
     * Creates a lexChainLessEq constraint.
     * For each pair of consecutive vectors vars<sub>i</sub> and vars<sub>i+1</sub> of the vars collection
     * vars<sub>i</sub> is lexicographically less or equal than vars<sub>i+1</sub>
     *
     * @param vars collection of vectors of variables
     * @throws IllegalArgumentException when the array of variables is either null or empty.
     */
    default Constraint lexChainLessEq(IntVar[]... vars) {
        if (vars == null || vars.length == 0) {
            throw new IllegalArgumentException("The array of variables cannot be null or empty");
        }
        if (vars.length == 1) return ref().trueConstraint();
        if (ref().getSolver().isLCG()) {
            if (ref().getSettings().warnUser()) {
                ref().getSolver().log().white().println(
                        "Warning: lexChainLessEq constraint is turned a conjunction of lexLessEq constraints.");
            }
            for (int i = 0; i < vars.length - 1; i++) {
                ref().lexLessEq(vars[i], vars[i + 1]).post();
            }
            return ref().voidConstraint();
        }
        if (vars[0].length == 1) {
            // if the vectors are of size 1, then lexChainLessEq is equivalent to increasing
            IntVar[] rvars = new IntVar[vars.length];
            for (int i = 0; i < vars.length; i++) {
                rvars[i] = vars[i][0];
            }
            return increasing(rvars, 0);
        }
        return new Constraint(ConstraintsName.LEXCHAIN, new PropLexChain(vars, false));
    }

    /**
     * Creates a lexLess constraint.
     * Ensures that vars1 is lexicographically strictly less than vars2.
     *
     * @param vars1 vector of variables
     * @param vars2 vector of variables
     */
    default Constraint lexLess(IntVar[] vars1, IntVar[] vars2) {
        Object[] args = variableUniqueness(vars1, vars2);
        vars1 = (IntVar[]) args[0];
        vars2 = (IntVar[]) args[1];
        if (vars1.length != vars2.length) {
            throw new SolverException("vars1 and vars2 should have the same length for lexLess constraint");
        }
        return new Constraint(ConstraintsName.LEX, new PropLex(vars1, vars2, true));
    }

    /**
     * Creates a lexLessEq constraint.
     * Ensures that vars1 is lexicographically less or equal than vars2.
     *
     * @param vars1 vector of variables
     * @param vars2 vector of variables
     */
    default Constraint lexLessEq(IntVar[] vars1, IntVar[] vars2) {
        Object[] args = variableUniqueness(vars1, vars2);
        vars1 = (IntVar[]) args[0];
        vars2 = (IntVar[]) args[1];
        if (vars1.length != vars2.length) {
            throw new SolverException("vars1 and vars2 should have the same length for lexLess constraint");
        }
        return new Constraint(ConstraintsName.LEX, new PropLex(vars1, vars2, false));
    }

    /**
     * Creates an Argmax constraint.
     * z is the index of the maximum value of the collection of domain variables vars.
     *
     * @param z      a variable
     * @param offset offset wrt to 'z'
     * @param vars   a vector of variables, of size > 0
     */
    default Constraint argmax(IntVar z, int offset, IntVar[] vars) {
        Object[] args = variableUniqueness(vars, new IntVar[]{z});
        vars = (IntVar[]) args[0];
        z = ((IntVar[]) args[1])[0];
        return new Constraint(ConstraintsName.ARGMAX, new PropArgmax(z, offset, vars));
    }

    /**
     * Creates an Argmin constraint.
     * z is the index of the minimum value of the collection of domain variables vars.
     *
     * @param z      a variable
     * @param offset offset wrt to 'z'
     * @param vars   a vector of variables, of size > 0
     * @implNote This introduces {@link org.chocosolver.solver.variables.view.integer.IntAffineView}[]
     * and returns an {@link #argmax(IntVar, int, IntVar[])} constraint
     * on these views.
     */
    default Constraint argmin(IntVar z, int offset, IntVar[] vars) {
        Object[] args = variableUniqueness(Arrays.stream(vars).map(v -> ref().neg(v)).toArray(IntVar[]::new),
                new IntVar[]{z});
        vars = (IntVar[]) args[0];
        z = ((IntVar[]) args[1])[0];
        return new Constraint(ConstraintsName.ARGMAX, new PropArgmax(z, offset, vars));
    }

    /**
     * Creates a maximum constraint.
     * max is the maximum value of the collection of domain variables vars
     *
     * <p>
     * The variables of <i>vars</i> that cannot be the maximum are removed
     * (see {@link MinMaxPresolve#undominated(IntVar[], boolean)}).
     * With LCG, when <i>max</i> and the remaining variables have a domain included in {0, 1},
     * the relation is turned into clauses when the constraint is posted
     * (see {@link MinMaxPresolve#booleanConstraint(Model, IntVar, IntVar[], boolean)}).
     * </p>
     *
     * @param max  a variable
     * @param vars a vector of variables, of size > 0
     */
    default Constraint max(IntVar max, IntVar[] vars) {
        IntVar[] kept = MinMaxPresolve.undominated(vars, true);
        // addClausesBool*ArrayEqVar posts a min/max constraint without SAT solver:
        // this factory turns boolean min/max into clauses only with LCG (or enableSAT), never otherwise
        if (ref().getSolver().isLCG() && MinMaxPresolve.isBinary(max)
                && Arrays.stream(kept).allMatch(MinMaxPresolve::isBinary)) {
            return MinMaxPresolve.booleanConstraint(ref(), max, kept, true);
        }
        if (kept.length == 1) {
            return arithm(max, "=", kept[0]);
        } else if (kept.length == 2) {
            return new Constraint(ConstraintsName.MAX, new PropMaxBC(max, kept[0], kept[1]));
        } else {
            return new Constraint(ConstraintsName.MAX, new PropMax(kept, max));
        }
    }

    /**
     * Creates a maximum constraint.
     * max is the maximum value of the collection of boolean variables vars
     *
     * <p>
     * The variables of <i>vars</i> that cannot be the maximum are removed
     * (see {@link MinMaxPresolve#undominated(IntVar[], boolean)}).
     * With LCG, same as {@link #max(IntVar, IntVar[])}.
     * </p>
     *
     * @param max  a boolean variable
     * @param vars a vector of boolean variables, of size > 0
     */
    default Constraint max(BoolVar max, BoolVar[] vars) {
        if (ref().getSolver().isLCG()) {
            // the IntVar variant
            return max((IntVar) max, vars);
        }
        IntVar[] kept = MinMaxPresolve.undominated(vars, true);
        if (kept.length == 1) {
            return arithm(max, "=", kept[0]);
        } else if (kept.length == 2) {
            return max(max, new IntVar[]{kept[0], kept[1]});
        }
        BoolVar[] bools = Arrays.copyOf(kept, kept.length, BoolVar[].class);
        if (ref().getSettings().enableSAT()) {
            ref().addClausesBoolOrArrayEqVar(bools, max);
            return ref().voidConstraint();
        }
        return new Constraint(ConstraintsName.MAX, new PropBoolMax(bools, max));
    }

    /**
     * Create a constraint where solutions (tuples) are encoded by a multi-valued decision diagram.
     * The order of the variables in vars is important and must refer to the MDD.
     *
     * @param vars the array of variables
     * @param MDD  the multi-valued decision diagram encoding solutions
     */
    default Constraint mddc(IntVar[] vars, MultivaluedDecisionDiagram MDD) {
        if (ref().getSolver().isLCG()) {
            throw new SolverException("mddc constraint is not supported in LCG mode");
        }
        return new Constraint(ConstraintsName.MDDC, new PropLargeMDDC(MDD, vars));
    }

    /**
     * Creates a minimum constraint.
     * min is the minimum value of the collection of domain variables vars
     *
     * <p>
     * The variables of <i>vars</i> that cannot be the minimum are removed
     * (see {@link MinMaxPresolve#undominated(IntVar[], boolean)}).
     * With LCG, when <i>min</i> and the remaining variables have a domain included in {0, 1},
     * the relation is turned into clauses when the constraint is posted
     * (see {@link MinMaxPresolve#booleanConstraint(Model, IntVar, IntVar[], boolean)}).
     * </p>
     *
     * @param min  a variable
     * @param vars a vector of variables, of size > 0
     */
    default Constraint min(IntVar min, IntVar[] vars) {
        IntVar[] kept = MinMaxPresolve.undominated(vars, false);
        // addClausesBool*ArrayEqVar posts a min/max constraint without SAT solver:
        // this factory turns boolean min/max into clauses only with LCG (or enableSAT), never otherwise
        if (ref().getSolver().isLCG() && MinMaxPresolve.isBinary(min)
                && Arrays.stream(kept).allMatch(MinMaxPresolve::isBinary)) {
            return MinMaxPresolve.booleanConstraint(ref(), min, kept, false);
        }
        if (kept.length == 1) {
            return arithm(min, "=", kept[0]);
        } else if (kept.length == 2) {
            return new Constraint(ConstraintsName.MIN, new PropMinBC(min, kept[0], kept[1]));
        } else {
            return new Constraint(ConstraintsName.MIN, new PropMin(kept, min));
        }
    }

    /**
     * Creates a minimum constraint.
     * min is the minimum value of the collection of boolean variables vars
     *
     * <p>
     * The variables of <i>vars</i> that cannot be the minimum are removed
     * (see {@link MinMaxPresolve#undominated(IntVar[], boolean)}).
     * With LCG, same as {@link #min(IntVar, IntVar[])}.
     * </p>
     *
     * @param min  a boolean variable
     * @param vars a vector of boolean variables, of size > 0
     */
    default Constraint min(BoolVar min, BoolVar[] vars) {
        if (ref().getSolver().isLCG()) {
            // the IntVar variant
            return min((IntVar) min, vars);
        }
        IntVar[] kept = MinMaxPresolve.undominated(vars, false);
        if (kept.length == 1) {
            return arithm(min, "=", kept[0]);
        } else if (kept.length == 2) {
            return min(min, new IntVar[]{kept[0], kept[1]});
        }
        BoolVar[] bools = Arrays.copyOf(kept, kept.length, BoolVar[].class);
        if (ref().getSettings().enableSAT()) {
            ref().addClausesBoolAndArrayEqVar(bools, min);
            return ref().voidConstraint();
        }
        return new Constraint(ConstraintsName.MIN, new PropBoolMin(bools, min));
    }

    /**
     * Creates a regular constraint that supports a multiple cost function.
     * Ensures that the assignment of a sequence of vars is recognized by costAutomaton, a deterministic finite automaton,
     * and that the sum of the cost vector associated to each assignment is bounded by the variable vector costVars.
     * This version allows to specify different costs according to the automaton state at which the assignment occurs
     * (i.e. the transition starts).
     * The precision is set to {@code 1e-4d}.
     *
     * @param vars          sequence of variables
     * @param costVars      cost variables
     * @param costAutomaton a deterministic finite automaton defining the regular language and the costs
     *                      Can be built from method CostAutomaton.makeMultiResources(...)
     */
    default Constraint multiCostRegular(IntVar[] vars, IntVar[] costVars, ICostAutomaton costAutomaton) {
        return multiCostRegular(vars, costVars, costAutomaton, 1e-4d);
    }

    /**
     * Creates a regular constraint that supports a multiple cost function.
     * Ensures that the assignment of a sequence of vars is recognized by costAutomaton, a deterministic finite automaton,
     * and that the sum of the cost vector associated to each assignment is bounded by the variable vector costVars.
     * This version allows to specify different costs according to the automaton state at which the assignment occurs
     * (i.e. the transition starts)
     *
     * @param vars          sequence of variables
     * @param costVars      cost variables
     * @param costAutomaton a deterministic finite automaton defining the regular language and the costs
     *                      Can be built from method CostAutomaton.makeMultiResources(...)
     * @param precision     the smallest used double for MCR algorithm
     */
    default Constraint multiCostRegular(IntVar[] vars, IntVar[] costVars,
                                        ICostAutomaton costAutomaton, double precision) {
        if (ref().getSolver().isLCG()) {
            throw new SolverException("multiCostRegular constraint is not supported in LCG mode");
        }
        return new Constraint(ConstraintsName.MULTICOSTREGULAR,
                new PropMultiCostRegular(vars, costVars, costAutomaton, precision));
    }

    /**
     * Creates an nValue constraint.
     * Let N be the number of distinct values assigned to the variables of the vars collection.
     * Enforce condition N = nValues to hold.
     * <p>
     * This embeds a light propagator by default.
     * Additional filtering algorithms can be added.
     * <p>
     * see atleast_nvalue and atmost_nvalue
     *
     * @param vars    collection of variables
     * @param nValues limit variable
     * @return the conjunction of atleast_nvalue and atmost_nvalue
     */
    default Constraint nValues(IntVar[] vars, IntVar nValues) {
        Object[] args = variableUniqueness(vars, new IntVar[]{nValues});
        vars = (IntVar[]) args[0];
        nValues = ((IntVar[]) args[1])[0];
        if (ref().getSolver().isLCG()) {
            if (ref().getSettings().warnUser()) {
                ref().getSolver().log().white().println("Warning: nValues constraint is decomposed (due to LCG).");
            }
            /*return new Constraint(
                    ConstraintsName.NVALUES,
                    new PropNValue(vars, nValues)
            );*/
            IntIterableRangeSet set = VariableUtils.union(vars);
            BoolVar[] vs = ref().boolVarArray("vs", set.size());
            int k = 0;
            for (int v : set) {
                BoolVar[] bs = new BoolVar[vars.length];
                for (int i = 0; i < vars.length; i++) {
                    bs[i] = ref().isEq(vars[i], v);
                }
                ref().addClausesBoolOrArrayEqVar(bs, vs[k++]);
            }
            ref().sum(vs, "=", nValues).post();
            return ref().voidConstraint();
        }
        Gci gci = new Gci(vars);
        R[] rules = new R[]{new R1(), new R3(vars.length, nValues.getModel())};
        return new Constraint(
                ConstraintsName.NVALUES,
                new PropNValue(vars, nValues),
                // at least
//            new PropAtLeastNValues(vars, vals, nValues),
                // at most
//            new PropAtMostNValues(vars, vals, nValues),
                new PropAMNV(vars, nValues, gci, new MDRk(gci), rules)
        );
    }

    /**
     * Creates an or constraint that is satisfied if at least one boolean variables in <i>bools</i> is true
     *
     * @param bools an array of boolean variable
     * @return a constraint that is satisfied if at least one boolean variables in <i>bools</i> is true
     */
    default Constraint or(BoolVar... bools) {
        Model s = bools[0].getModel();
        IntVar sum = s.intVar(0, bools.length, true);
        s.sum(bools, "=", sum).post();
        return s.arithm(sum, ">=", 1);
    }

    /**
     * Creates an or constraint that is satisfied if at least one constraint in <i>cstrs</i> are satisfied
     *
     * @param cstrs an array of constraints
     * @return a constraint and ensuring that at least one constraint in <i>cstrs</i> are satisfied
     */
    default Constraint or(Constraint... cstrs) {
        BoolVar[] bools = new BoolVar[cstrs.length];
        for (int i = 0; i < cstrs.length; i++) {
            bools[i] = cstrs[i].reify();
        }
        return or(bools);
    }

    /**
     * Creates a path constraint which ensures that
     * <p/> the elements of vars define a covering path from start to end
     * <p/> where vars[i] = j means that j is the successor of i.
     * <p/> Moreover, vars[end] = |vars|
     * <p/> Requires : |vars|>0
     * <p>
     * Filtering algorithms: see circuit constraint
     *
     * @param vars  vector of variables which take their value in [0,|vars|]
     * @param start variable indicating the index of the first variable in the path
     * @param end   variable indicating the index of the last variable in the path
     * @return a path constraint
     */
    default Constraint path(IntVar[] vars, IntVar start, IntVar end) {
        return path(vars, start, end, 0);
    }

    /**
     * Creates a path constraint which ensures that
     * <p/> the elements of vars define a covering path from start to end
     * <p/> where vars[i] = offset+j means that j is the successor of i.
     * <p/> Moreover, vars[end-offset] = |vars|+offset
     * <p/> Requires : |vars|>0
     * <p>
     * Filtering algorithms: see circuit constraint
     *
     * @param vars   vector of variables which take their value in [offset,offset+|vars|]
     * @param start  variable indicating the index of the first variable in the path
     * @param end    variable indicating the index of the last variable in the path
     * @param offset 0 by default but typically 1 if used within MiniZinc
     *               (which counts from 1 to n instead of from 0 to n-1)
     * @return a path constraint
     */
    default Constraint path(IntVar[] vars, IntVar start, IntVar end, int offset) {
        assert start != null && end != null && vars != null;
        switch (vars.length) {
            case 0:
                throw new SolverException("|vars| Should be strictly greater than 0");
            case 1:
                return Constraint.merge(ConstraintsName.PATH,
                        arithm(start, "=", offset),
                        arithm(end, "=", offset),
                        arithm(vars[0], "=", 1 + offset)
                );
            default:
                if (start == end) {
                    return start.getModel().falseConstraint();
                } else {
                    return Constraint.merge(ConstraintsName.PATH,
                            arithm(start, "!=", end),
                            circuit(ArrayUtils.concat(vars, start), offset),
                            element(end.getModel().intVar(vars.length + offset), vars, end, offset)
                    );
                }
        }
    }

    /**
     * Creates a regular constraint.
     * Enforces the sequence of vars to be a word
     * recognized by the deterministic finite automaton.
     * For example regexp = "(1|2)(3*)(4|5)";
     * The same dfa can be used for different propagators.
     *
     * When <i>vars</i> is empty, the constraint is satisfied if and only if the automaton accepts the empty word.
     *
     * @param vars      sequence of variables
     * @param automaton a deterministic finite automaton defining the regular language
     */
    default Constraint regular(IntVar[] vars, IAutomaton automaton) {
        if (vars.length == 0) {
            return automaton.isFinal(automaton.getInitialState())
                    ? ref().trueConstraint()
                    : ref().falseConstraint();
        }
        if (ref().getSolver().isLCG()) {
            throw new SolverException("regular constraint is not supported in LCG mode");
        }
        return new Constraint(ConstraintsName.REGULAR, new PropRegular(vars, automaton));
    }

    /**
     * Creates a scalar constraint which ensures that Sum(vars[i]*coeffs[i]) operator scalar
     *
     * @param vars     a collection of IntVar
     * @param coeffs   a collection of int, for which |vars|=|coeffs|
     * @param operator an operator in {"=", "!=", ">","<",">=","<="}
     * @param scalar   an integer
     * @return a scalar constraint
     */
    default Constraint scalar(IntVar[] vars, int[] coeffs, String operator, int scalar) {
        return scalar(vars, coeffs, operator, scalar, ref().getSettings().getMinCardForSumDecomposition());
    }

    /**
     * Creates a scalar constraint which ensures that Sum(vars[i]*coeffs[i]) operator scalar
     *
     * @param vars             a collection of IntVar
     * @param coeffs           a collection of int, for which |vars|=|coeffs|
     * @param operator         an operator in {"=", "!=", ">","<",">=","<="}
     * @param scalar           an integer
     * @param minCardForDecomp minimum number of cardinality threshold to a sum constraint to be decomposed
     * @return a scalar constraint
     */
    default Constraint scalar(IntVar[] vars, int[] coeffs, String operator, int scalar, int minCardForDecomp) {
        assert vars.length > 0;
        if (vars.length != coeffs.length) {
            throw new SolverException("vars and coeffs arrays should have same size");
        }
        return IntLinCombFactory.reduce(vars, coeffs, Operator.get(operator), scalar, minCardForDecomp);
    }

    /**
     * Creates a scalar constraint which ensures that Sum(vars[i]*coeffs[i]) operator scalar
     *
     * @param vars     a collection of IntVar
     * @param coeffs   a collection of int, for which |vars|=|coeffs|
     * @param operator an operator in {"=", "!=", ">","<",">=","<="}
     * @param scalar   an IntVar
     * @return a scalar constraint
     */
    default Constraint scalar(IntVar[] vars, int[] coeffs, String operator, IntVar scalar) {
        return scalar(vars, coeffs, operator, scalar,
                ref().getSettings().getMinCardForSumDecomposition());
    }

    /**
     * Creates a scalar constraint which ensures that Sum(vars[i]*coeffs[i]) operator scalar
     *
     * @param vars             a collection of IntVar
     * @param coeffs           a collection of int, for which |vars|=|coeffs|
     * @param operator         an operator in {"=", "!=", ">","<",">=","<="}
     * @param scalar           an IntVar
     * @param minCardForDecomp minimum number of cardinality threshold to a sum constraint to be decomposed
     * @return a scalar constraint
     */
    default Constraint scalar(IntVar[] vars, int[] coeffs, String operator, IntVar scalar,
                              int minCardForDecomp) {
        if (vars.length != coeffs.length) {
            throw new SolverException("vars and coeffs arrays should have same size");
        }
        return IntLinCombFactory.reduce(vars, coeffs, Operator.get(operator), scalar, minCardForDecomp);
    }

    /**
     * Creates a sort constraint which ensures that the variables of sortedVars correspond to the variables
     * of vars according to a permutation. The variables of sortedVars are also sorted in increasing order.
     * <p>
     * <p>
     * For example:<br/>
     * - X= (4,2,1,3)<br/>
     * - Y= (1,2,3,4)
     *
     * @param vars       an array of variables
     * @param sortedVars an array of variables sorted in increasing order
     * @return a sort constraint
     */
    default Constraint sort(IntVar[] vars, IntVar[] sortedVars) {
        if (vars.length != sortedVars.length) {
            throw new SolverException("vars and sortedVars arrays should have same size");
        }
        //        return new Constraint("Sort", new PropSort(vars, sortedVars));
        IntVar[][] X = new IntVar[vars.length][1];
        IntVar[][] Y = new IntVar[sortedVars.length][1];
        for (int i = 0; i < vars.length; i++) {
            X[i][0] = vars[i];
            Y[i][0] = sortedVars[i];
        }
        return keySort(X, null, Y, 1);
    }

    /**
     * Creates a subCircuit constraint which ensures that
     * <p/> the elements of vars define a single circuit of subcircuitSize nodes where
     * <p/> vars[i] = offset+j means that j is the successor of i.
     * <p/> and vars[i] = offset+i means that i is not part of the circuit
     * <p/> the constraint ensures that |{vars[i] =/= offset+i}| = subCircuitLength
     * <p>
     * <p/> Filtering algorithms:
     * <p/> subtour elimination : Caseau & Laburthe (ICLP'97)
     * <p/> allDifferent GAC algorithm: R&eacute;gin (AAAI'94)
     * <p/> dominator-based filtering: Fages & Lorca (CP'11) (adaptive scheme by default, see implementation)
     *
     * @param vars             a vector of variables
     * @param offset           0 by default but 1 if used within MiniZinc
     *                         (which counts from 1 to n instead of from 0 to n-1)
     * @param subCircuitLength expected number of nodes in the circuit
     * @return a subCircuit constraint
     */
    default Constraint subCircuit(IntVar[] vars, int offset, IntVar subCircuitLength) {
        final List<Constraint> constraints = new ArrayList<>();
        constraints.add(allDifferent(vars, "AC"));
        int n = vars.length;
        Model model = vars[0].getModel();
        IntVar nbLoops = model.intVar("nLoops", 0, n, true);
        constraints.add(nbLoops.add(subCircuitLength).eq(n).decompose());
        if (ref().getSolver().isLCG()) {
            if (ref().getSettings().warnUser()) {
                ref().getSolver().log().white().println(
                        "Warning: subCircuit constraint restricted to lighter filtering options due to LCG.");
            }
            constraints.add(new Constraint(
                ConstraintsName.SUBCIRCUIT,
                new PropKLoops(vars, offset, nbLoops),
                new PropSubcircuit(vars, offset, subCircuitLength)
            ));
        } else {
            constraints.add(new Constraint(
                ConstraintsName.SUBCIRCUIT,
                new PropKLoops(vars, offset, nbLoops),
                new PropSubcircuit(vars, offset, subCircuitLength),
                new PropSubcircuitDominatorFilter(vars, offset, true)
            ));
        }
        return Constraint.merge(ConstraintsName.SUBCIRCUIT, constraints.toArray(Constraint[]::new));
    }

    /**
     * Creates a subPath constraint which ensures that
     * <p/> the elements of vars define a path of SIZE vertices, leading from start to end
     * <p/> where vars[i] = offset+j means that j is the successor of i.
     * <p/> where vars[i] = offset+i means that vertex i is excluded from the path.
     * <p/> Moreover, vars[end-offset] = |vars|+offset
     * <p/> Requires : |vars|>0
     * <p>
     * Filtering algorithms: see subCircuit constraint
     *
     * @param vars   vector of variables which take their value in [offset,offset+|vars|]
     * @param start  variable indicating the index of the first variable in the path
     * @param end    variable indicating the index of the last variable in the path
     * @param offset 0 by default but typically 1 if used within MiniZinc
     *               (which counts from 1 to n instead of from 0 to n-1)
     * @param SIZE   variable indicating the number of variables to belong to the path
     * @return a subPath constraint
     */
    default Constraint subPath(IntVar[] vars, IntVar start, IntVar end, int offset, IntVar SIZE) {
        assert start != null && end != null && vars != null;
        switch (vars.length) {
            case 0:
                throw new SolverException("|vars| Should be strictly greater than 0");
            case 1:
                return Constraint.merge(ConstraintsName.SUBPATH,
                        arithm(start, "=", offset),
                        arithm(end, "=", offset),
                        arithm(vars[0], "=", 1 + offset),
                        arithm(SIZE, "=", 1)
                );
            default:
                return Constraint.merge(ConstraintsName.SUBPATH,
                        arithm(start, "<", vars.length + offset),
                        subCircuit(ArrayUtils.concat(vars, start), offset, end.getModel().offset(SIZE, 1)),
                        element(end.getModel().intVar(vars.length + offset), vars, end, offset)
                );
        }
    }

    /**
     * Creates a sum constraint.
     * Enforces that &#8721;<sub>i in |vars|</sub>vars<sub>i</sub> operator sum.
     *
     * @param vars     a collection of IntVar
     * @param operator operator in {"=", "!=", ">","<",">=","<="}
     * @param sum      an integer
     * @return a sum constraint
     */
    default Constraint sum(IntVar[] vars, String operator, int sum) {
        return sum(vars, operator, sum, ref().getSettings().getMinCardForSumDecomposition());
    }

    /**
     * Creates a sum constraint.
     * Enforces that &#8721;<sub>x in vars1</sub>x operator &#8721;<sub>y in vars2</sub>y.
     *
     * @param vars1    a collection of IntVar
     * @param operator operator in {"=", "!=", ">","<",">=","<="}
     * @param vars2    a collection of IntVar
     * @return a sum constraint
     */
    default Constraint sum(IntVar[] vars1, String operator, IntVar[] vars2) {
        int[] coeffs = new int[vars1.length + vars2.length];
        Arrays.fill(coeffs, 0, vars1.length, 1);
        Arrays.fill(coeffs, vars1.length, vars1.length + vars2.length, -1);
        return scalar(ArrayUtils.append(vars1, vars2), coeffs, operator, 0, ref().getSettings().getMinCardForSumDecomposition());
    }

    /**
     * Creates a sum constraint.
     * Enforces that &#8721;<sub>i in |vars|</sub>vars<sub>i</sub> operator sum.
     *
     * @param vars             a collection of IntVar
     * @param operator         operator in {"=", "!=", ">","<",">=","<="}
     * @param sum              an integer
     * @param minCardForDecomp minimum number of cardinality threshold to a sum constraint to be decomposed
     * @return a sum constraint
     */
    default Constraint sum(IntVar[] vars, String operator, int sum, int minCardForDecomp) {
        assert vars.length > 0;
        return IntLinCombFactory.reduce(vars, Operator.get(operator), sum, minCardForDecomp);
    }

    /**
     * Creates a sum constraint.
     * Enforces that &#8721;<sub>i in |vars|</sub>vars<sub>i</sub> operator sum.
     *
     * @param vars     a collection of IntVar
     * @param operator operator in {"=", "!=", ">","<",">=","<="}
     * @param sum      an IntVar
     * @return a sum constraint
     */
    default Constraint sum(IntVar[] vars, String operator, IntVar sum) {
        return sum(vars, operator, sum, ref().getSettings().getMinCardForSumDecomposition());
    }

    /**
     * Creates a sum constraint.
     * Enforces that &#8721;<sub>i in |vars|</sub>vars<sub>i</sub> operator sum.
     *
     * @param vars             a collection of IntVar
     * @param operator         operator in {"=", "!=", ">","<",">=","<="}
     * @param sum              an IntVar
     * @param minCardForDecomp minimum number of cardinality threshold to a sum constraint to be decomposed
     * @return a sum constraint
     */
    default Constraint sum(IntVar[] vars, String operator, IntVar sum, int minCardForDecomp) {
        return IntLinCombFactory.reduce(vars, Operator.get(operator), sum, minCardForDecomp);
    }

    /**
     * Creates a sum constraint.
     * Enforces that &#8721;<sub>i in |vars|</sub>vars<sub>i</sub> operator sum.
     * This constraint is much faster than the one over integer variables
     *
     * @param vars a vector of boolean variables
     * @param sum  an integer
     */
    default Constraint sum(BoolVar[] vars, String operator, int sum) {
        assert vars.length > 0;
        Model s = vars[0].getModel();
        IntVar sumVar = s.intVar(sum);
        return sum(vars, operator, sumVar);
    }

    /**
     * Creates a sum constraint.
     * Enforces that &#8721;<sub>i in |vars|</sub>vars<sub>i</sub> operator sum.
     * This constraint is much faster than the one over integer variables
     *
     * @param vars a vector of boolean variables
     * @param sum  a variable
     */
    default Constraint sum(BoolVar[] vars, String operator, IntVar sum) {
        return sum(vars, operator, sum, ref().getSettings().getMinCardForSumDecomposition());
    }

    /**
     * Creates a sum constraint.
     * Enforces that &#8721;<sub>i in |vars|</sub>vars<sub>i</sub> operator sum.
     * This constraint is much faster than the one over integer variables
     *
     * @param vars             a vector of boolean variables
     * @param sum              a variable
     * @param minCardForDecomp minimum number of cardinality threshold to a sum constraint to be decomposed
     */
    default Constraint sum(BoolVar[] vars, String operator, IntVar sum, int minCardForDecomp) {
        if (sum.getModel().getSettings().enableDecompositionOfBooleanSum()) {
            int[] bounds = VariableUtils.boundsForAddition(vars);
            IntVar p = sum.getModel().intVar(sum.getModel().generateName("RSLT_"), bounds[0], bounds[1], true);
            return Constraint.merge(
                ConstraintsName.SUM,
                IntLinCombFactory.reduce(vars, Operator.EQ, p, minCardForDecomp),
                arithm(p, operator, sum)
            );
        } else {
            return IntLinCombFactory.reduce(vars, Operator.get(operator), sum, minCardForDecomp);
        }
    }

    /**
     * Creates a table constraint specifying that the sequence of variables 'vars'
     * must belong to the list of tuples (or must NOT belong in case of infeasible tuples)
     * <p>
     * Default configuration is "CT" as long as the compact tables of the model fit in the memory budget,
     * "STR2+" otherwise.
     *
     * @param vars   variables forming the tuples
     * @param tuples the relation between the variables (list of allowed/forbidden tuples)
     * @see org.chocosolver.solver.SettingsBuilder#getMaxSizeInMBToUseCompactTable()
     * @see org.chocosolver.solver.SettingsBuilder#setMaxSizeInMBToUseCompactTable(int)
     */
    default Constraint table(IntVar[] vars, Tuples tuples) {
        return table(vars, tuples, defaultTableAlgorithm(vars, tuples));
    }

    /**
     * Selects "CT" while the estimated memory of all the compact tables created so far in the model,
     * this one included, fits in {@link org.chocosolver.solver.Settings#getMaxSizeInMBToUseCompactTable()},
     * "STR2+" otherwise.
     * Tables with forbidden tuples always use "CT" but their memory is accounted.
     *
     * @param vars   variables forming the tuples
     * @param tuples the relation between the variables
     * @return the name of the algorithm to use
     */
    private String defaultTableAlgorithm(IntVar[] vars, Tuples tuples) {
        long[] used = (long[]) ref().getHook(PropCompactTable.MEMORY_HOOK);
        if (used == null) {
            used = new long[1];
            ref().addHook(PropCompactTable.MEMORY_HOOK, used);
        }
        long budget = ref().getSettings().getMaxSizeInMBToUseCompactTable() * 1024L * 1024L;
        long estimated = PropCompactTable.estimateMemory(vars, tuples);
        if (tuples.isFeasible() && (budget < 0 || estimated > budget - used[0])) {
            return "STR2+";
        }
        used[0] += Math.min(estimated, Long.MAX_VALUE - used[0]);
        return "CT";
    }

    /**
     * Creates a table constraint, with the specified algorithm defined algo
     * <p>
     * - <b>CT</b>: Compact-Table algorithm (AC),
     * <br/>
     * <p>
     * - <b>CT+</b>: Compact-Table algorithm for allowed tuples only (AC),
     * <br/>
     * - <b>GAC2001</b>: Arc Consistency version 2001 for tuples,
     * <br/>
     * - <b>GAC2001+</b>: Arc Consistency version 2001 for allowed tuples,
     * <br/>
     * - <b>GAC3rm</b>: Arc Consistency version AC3 rm for tuples,
     * <br/>
     * - <b>GAC3rm+</b> (default): Arc Consistency version 3rm for allowed tuples,
     * <br/>
     * - <b>GACSTR+</b>: Arc Consistency version STR for allowed tuples,
     * <br/>
     * - <b>STR2+</b>: Arc Consistency version STR2 for allowed tuples,
     * <br/>
     * - <b>FC</b>: Forward Checking.
     * <br/>
     * - <b>MDD+</b>: uses a multivalued decision diagram for allowed tuples (see mddc constraint),
     *
     * @param vars   variables forming the tuples
     * @param tuples the relation between the variables (list of allowed/forbidden tuples). Should not be modified once passed to the constraint.
     * @param algo   to choose among {"CT", "CT+", "AC3rm", "GAC3rm", "AC2001", "GAC2001", "GACSTR", "GAC2001+", "GAC3rm+", "FC", "STR2+"}
     */
    default Constraint table(IntVar[] vars, Tuples tuples, String algo) {
        // if some variables appears more than one time, the filtering algorithm can be not correct
        vars = (IntVar[]) variableUniqueness(vars)[0];
        // check views too

        if (ref().getSolver().isLCG()) {
            if (ref().getSettings().warnUser()) {
                ref().getSolver().log().white().println(
                        "Warning: table constraint is turned into clauses.");
            }
            ref().addTable(vars, tuples);
            return ref().voidConstraint();
        }
        if (!tuples.allowUniversalValue() && vars.length == 2) {
            switch (algo) {
                case "FC":
                case "CT+":
                case "STR2+":
                    return table(vars[0], vars[1], tuples, algo);
                case "AC2001":
                case "GAC2001":
                    return table(vars[0], vars[1], tuples, "AC2001");
                case "GAC3rm":
                    return table(vars[0], vars[1], tuples, "AC3rm");
                default:
                    return table(vars[0], vars[1], tuples, "CT");
            }
        }
        if (algo.endsWith("+") && !tuples.isFeasible()) {
            throw new SolverException(algo + " table algorithm cannot be used with forbidden tuples.");
        }
        if (tuples.allowUniversalValue() && !(algo.startsWith("CT") || algo.contains("STR2+"))) {
            throw new SolverException(algo + " table algorithm cannot be used with short tuples.");
        }
        Propagator<IntVar> p;
        switch (algo) {
            case "CT":
            case "CT+": {
                if (tuples.allowUniversalValue()) {
                    p = new PropCompactTableStar(vars, tuples);
                } else if (tuples.isFeasible()) {
                    p = new PropCompactTable(vars, tuples);
                } else {
                    p = new PropCompactTableNeg(vars, tuples);
                }
            }
            break;
            case "MDD+":
                p = new PropLargeMDDC(new MultivaluedDecisionDiagram(vars, tuples), vars);
                break;
            case "FC":
                p = new PropLargeFC(vars, tuples);
                break;
            case "AC3rm":
            case "GAC3rm":
                p = new PropLargeGAC3rm(vars, tuples);
                break;
            case "AC2001":
            case "GAC2001":
                p = new PropLargeGAC2001(vars, tuples);
                break;
            case "GACSTR+":
                p = new PropLargeGACSTRPos(vars, tuples);
                break;
            case "GAC2001+":
                p = new PropLargeGAC2001Positive(vars, tuples);
                break;
            case "GAC3rm+":
                p = new PropLargeGAC3rmPositive(vars, tuples);
                break;
            case "STR2+":
                p = new PropTableStr2(vars, tuples);
                break;
            default:
                throw new SolverException("Table algorithm " + algo + " is unkown");
        }
        return new Constraint(ConstraintsName.TABLE, p);
    }

    /**
     * Create a table constraint based on hybrid tuples.
     * Such tuples make possible to declare expressions as restriction on values a variable can take.
     * <p>
     * <pre>
     *         {@code
     *         HybridTuples tuples = new HybridTuples();
     *         tuples.add(ne(a), any(), eq(c));
     *         tuples.add(eq(c), le(b), ne(a));
     *         tuples.add(lt(c), eq(b), ne(b));
     *         tuples.add(gt(b), ge(b), any());
     *         model.table(new IntVar[]{x, y, z}, tuples).post();
     *         }
     *     </pre>
     * </p>
     *
     * @param vars    scope of the constraint
     * @param htuples hybrid tuples
     * @return a hybrid table constraint
     * @implNote The filtering algorithm is an adaptation of STR2 to expressions.
     */
    default Constraint table(IntVar[] vars, HybridTuples htuples) {
        assert vars.length == htuples.arity();
        if (ref().getSolver().isLCG()) {
            if (ref().getSettings().warnUser()) {
                ref().getSolver().log().white().println(
                        "Warning: table constraint is turned into clauses.");
            }
            ref().addTable(vars, htuples);
            return ref().voidConstraint();
        }
        return new Constraint(ConstraintsName.TABLE, new PropHybridTable(vars, htuples));
    }

    /**
     * Creates a tree constraint.
     * Partition succs variables into nbTrees (anti) arborescences
     * <p/> succs[i] = j means that j is the successor of i.
     * <p/> and succs[i] = i means that i is a root
     * <p>
     * <p/> dominator-based filtering: Fages & Lorca (CP'11)
     * <p/> However, the filtering over nbTrees is quite light here
     *
     * @param succs   successors variables, taking their domain in [0,|succs|-1]
     * @param nbTrees number of arborescences (=number of loops)
     * @return a tree constraint
     */
    default Constraint tree(IntVar[] succs, IntVar nbTrees) {
        return tree(succs, nbTrees, 0);
    }

    /**
     * Creates a tree constraint.
     * Partition succs variables into nbTrees (anti) arborescences
     * <p/> succs[i] = offset+j means that j is the successor of i.
     * <p/> and succs[i] = offset+i means that i is a root
     * <p>
     * <p/> dominator-based filtering: Fages & Lorca (CP'11)
     * <p/> However, the filtering over nbTrees is quite light here
     *
     * @param succs   successors variables, taking their domain in [offset,|succs|-1+offset]
     * @param nbTrees number of arborescences (=number of loops)
     * @param offset  0 by default but 1 if used within MiniZinc
     *                (which counts from 1 to n instead of from 0 to n-1)
     * @return a tree constraint
     */
    default Constraint tree(IntVar[] succs, IntVar nbTrees, int offset) {
        if (ref().getSolver().isLCG()) {
            throw new SolverException("tree constraint is not supported in LCG mode");
        }
        return new Constraint(ConstraintsName.TREE,
                new PropAntiArborescences(succs, offset, false),
                new PropKLoops(succs, offset, nbTrees)
        );
    }

    /**
     * Get the list of values in the domains of vars
     *
     * @param vars an array of integer variables
     * @return the array of values in the domains of vars
     */
    default int[] getDomainUnion(IntVar... vars) {
        int m = vars[0].getLB(), M = vars[0].getUB(), j, k;
        for (int i = 1; i < vars.length; i++) {
            if (m > (k = vars[i].getLB())) {
                m = k;
            }
            if (M < (j = vars[i].getUB())) {
                M = j;
            }
        }
        BitSet values = new BitSet(M - m + 1);
        DisposableRangeIterator rit;
        for (IntVar v : vars) {
            rit = v.getRangeIterator(true);
            while (rit.hasNext()) {
                int from = rit.min();
                int to = rit.max();
                // operate on range [from,to] here
                values.set(from - m, to - m + 1);
                rit.next();
            }
            rit.dispose();
        }

        int[] vs = new int[values.cardinality()];
        k = 0;
        for (int i = values.nextSetBit(0); i >= 0; i = values.nextSetBit(i + 1)) {
            vs[k++] = i + m;
        }
        return vs;
    }

    /**
     * This method ensures that no variable occurs more than once in the list of variables.
     * If this is the case, it replaces the duplicate variables by views.
     * <p>
     * Example of usage:
     * <pre>
     *         {@code
     *         Object[] args = variableUniqueness(vars1, vars2);
     *         vars1 = (IntVar[]) args[0];
     *         vars2 = (IntVar[]) args[1];
     *         }
     *     </pre>
     * The arguments, namely <tt>vars1</tt> and <tt>vars2</tt>, are turned into <i>unique-safe</i> arguments.
     */
    static Object[] variableUniqueness(Object[]... vars) {
        List<IntVar> allvars = new ArrayList<>();
        List<Integer> ids = new ArrayList<>();
        for (Object o : vars) {
            allvars.addAll(Arrays.asList((IntVar[]) o));
            ids.add(((IntVar[]) o).length);
        }
        for (int i = 0; i < allvars.size(); i++) {
            for (int j = i + 1; j < allvars.size(); j++) {
                if (allvars.get(i).equals(allvars.get(j))) {
                    // force the view to be created, no call to ref().intView() here !
                    allvars.set(j, new IntAffineView<>(allvars.get(i), 1, 0));
                }
            }
        }
        Object[] nvars = new Object[vars.length];
        int cnt = 0;
        int idx = 0;
        for (int c : ids) {
            nvars[cnt++] = allvars.subList(idx, idx + c).toArray(new IntVar[c]);
            idx += c;
        }
        return nvars;
    }
}
