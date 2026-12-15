/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.expression.discrete.relational;

import org.chocosolver.solver.Model;
import org.chocosolver.solver.constraints.Constraint;
import org.chocosolver.solver.constraints.extension.Tuples;
import org.chocosolver.solver.constraints.extension.TuplesFactory;
import org.chocosolver.solver.expression.discrete.arithmetic.ArExpression;
import org.chocosolver.solver.expression.discrete.arithmetic.IfArExpression;
import org.chocosolver.solver.expression.discrete.logical.BiLoExpression;
import org.chocosolver.solver.expression.discrete.logical.CNF;
import org.chocosolver.solver.expression.discrete.logical.LoExpression;
import org.chocosolver.solver.expression.discrete.logical.NaLoExpression;
import org.chocosolver.solver.expression.discrete.logical.UnLoExpression;
import org.chocosolver.solver.variables.BoolVar;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.util.tools.VariableUtils;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * relational expression
 * <p>
 * Project: choco-solver.
 *
 * @author Charles Prud'homme
 * @since 28/04/2016.
 */
public interface ReExpression extends ArExpression {
    int MAX_SAMPLING_SIZE = 1000;
    double FEASIBILITY_THRESHOLD = 0.9;
    /**
     * Maximum domain size of the variable of an expression to compute its {@link #unaryBoolVar()}
     */
    int MAX_UNARY_DOMAIN_SIZE = 1 << 16;

    /**
     * List of available operator for relational expression
     */
    enum Operator {
        /**
         * less than
         */
        LT {
            @Override
            boolean eval(int i1, int i2) {
                return i1 < i2;
            }
        },
        /**
         * less than or equal to
         */
        LE {
            @Override
            boolean eval(int i1, int i2) {
                return i1 <= i2;
            }
        },
        /**
         * greater than
         */
        GE {
            @Override
            boolean eval(int i1, int i2) {
                return i1 >= i2;
            }
        },
        /**
         * greater than or equal to
         */
        GT {
            @Override
            boolean eval(int i1, int i2) {
                return i1 > i2;
            }
        },
        /**
         * not equal to
         */
        NE {
            @Override
            boolean eval(int i1, int i2) {
                return i1 != i2;
            }
        },
        /**
         * equal to
         */
        EQ {
            @Override
            boolean eval(int i1, int i2) {
                return i1 == i2;
            }
        },
        IN {
            @Override
            boolean eval(int i1, int i2) {
                return i1 == i2;
            }
        },
        NIN {
            @Override
            boolean eval(int i1, int i2) {
                return i1 != i2;
            }
        };

        abstract boolean eval(int i1, int i2);
    }

    /**
     * Return the associated model
     *
     * @return a Model object
     */
    Model getModel();

    /**
     * @return the relational expression as an {@link BoolVar}.
     * If necessary, it creates intermediary variable and posts intermediary constraints
     */
    BoolVar boolVar();

    /**
     * @return <i>true</i> if this expression compares two linear expressions, and so can be decomposed
     * into a single scalar constraint, without intermediary variable
     */
    default boolean isLinear() {
        return false;
    }

    /**
     * @param op a relational operator
     * @return the corresponding operator of a scalar constraint
     */
    static org.chocosolver.solver.constraints.Operator scalarOperator(Operator op) {
        return op == Operator.NE ? org.chocosolver.solver.constraints.Operator.NQ
                : org.chocosolver.solver.constraints.Operator.valueOf(op.name());
    }

    /**
     * When this expression depends on a single variable <i>x</i>, whose domain size is at most
     * {@link #MAX_UNARY_DOMAIN_SIZE}, returns a BoolVar <i>b</i> such that <i>b = 1</i> iff <i>x</i> takes
     * one of the values satisfying the expression, without any intermediary variable:
     * a constant, a view (when the values form a prefix or a suffix of the domain, or all but one value of it)
     * or a reified membership constraint, shared by the expressions of the model with the same variable and values.
     *
     * @return such a BoolVar, or <i>null</i> if this expression does not depend on a single variable
     * or if its domain is too large
     */
    default BoolVar unaryBoolVar() {
        HashSet<IntVar> avars = new LinkedHashSet<>();
        extractVar(avars);
        if (avars.size() != 1) {
            return null;
        }
        IntVar x = avars.iterator().next();
        if (x.getDomainSize() > MAX_UNARY_DOMAIN_SIZE) {
            return null;
        }
        Map<IntVar, Integer> map = Map.of(x, 0);
        int[] values = new int[1];
        int[] sat = new int[x.getDomainSize()];
        int nsat = 0, unsat = 0, changes = 0;
        boolean prev = false, first = true;
        for (int v = x.getLB(); v <= x.getUB(); v = x.nextValue(v)) {
            values[0] = v;
            boolean b = beval(values, map);
            if (b) {
                sat[nsat++] = v;
            } else {
                unsat = v;
            }
            if (!first && b != prev) {
                changes++;
            }
            prev = b;
            first = false;
        }
        Model model = x.getModel();
        int size = x.getDomainSize();
        if (nsat == 0) {
            return model.boolVar(false);
        } else if (nsat == size) {
            return model.boolVar(true);
        } else if (nsat == 1) {
            return model.isEq(x, sat[0]);
        } else if (nsat == size - 1) {
            return model.isNeq(x, unsat);
        } else if (changes == 1) {
            // the satisfying values form either a prefix or a suffix of the domain
            return sat[0] == x.getLB() ? model.isLeq(x, sat[nsat - 1]) : model.isGeq(x, sat[0]);
        }
        // the same membership may appear in many expressions: it is shared
        int[] in = java.util.Arrays.copyOf(sat, nsat);
        @SuppressWarnings("unchecked")
        Map<UnaryKey, BoolVar> cache = (Map<UnaryKey, BoolVar>) model.getHook(UnaryKey.HOOK);
        if (cache == null) {
            cache = new java.util.HashMap<>();
            model.addHook(UnaryKey.HOOK, cache);
        }
        return cache.computeIfAbsent(new UnaryKey(x.getId(), in), k -> {
            BoolVar b = model.boolVar(model.generateName("IN_exp_"));
            model.member(x, in).reifyWith(b);
            return b;
        });
    }

    @Override
    default IntVar intVar() {
        return boolVar();
    }

    /**
     * Post the decomposition of this expression in the solver
     */
    default void post() {
        decompose().post();
    }

    /**
     * @return the topmost constraint representing the expression. If needed, a call to this method
     * creates additional variables and posts additional constraints.
     */
    default Constraint decompose() {
        throw new UnsupportedOperationException();
    }

    /**
     * Represents the relational expression as an extension constraint (aka, table).
     * <p>
     * If the provided <code>algo</code> is empty, the default algorithm is used for the table constraint.
     * <p>
     * If the provided <code>algo</code> ends with a plus sign ('+'), it indicates that the table should only contain feasible tuples.
     * In this case, the <code>feasible</code> parameter is ignored and set to true.
     * If the provided <code>algo</code> does not end with a plus sign, the <code>feasible</code> parameter determines whether
     * the table should contain feasible or infeasible tuples.
     * <p>
     *
     * @param algo                 an indication for the algorithm to use for the table constraint
     * @param positiveCombinations if true, only feasible tuples are kept in the table, otherwise only infeasible tuples are kept.
     * @return a TABLE constraint that captures the expression
     * @see Model#table(IntVar[], Tuples, String)
     * @see Model#table(IntVar, IntVar, Tuples, String)
     */
    default Constraint extension(String algo, boolean positiveCombinations) {
        // override the feasibility
        boolean feasible = algo.endsWith("+") || positiveCombinations;
        // Extract variables from the expression, map individual variables to their positions
        HashSet<IntVar> avars = new LinkedHashSet<>();
        extractVar(avars);
        IntVar[] uvars = avars.stream().sorted().toArray(IntVar[]::new);
        Map<IntVar, Integer> map = IntStream.range(0, uvars.length).boxed().collect(Collectors.toMap(i -> uvars[i], i -> i));
        // Generate tuples based on the relational expression
        Tuples tuples = TuplesFactory.generateTuples(values -> beval(values, map) == feasible, feasible, uvars);
        if (algo.isEmpty()) {
            return getModel().table(uvars, tuples);
        } else {
            return getModel().table(uvars, tuples, algo);
        }
    }

    /**
     * Represents the relational expression as an extension constraint (aka, table).
     * This method is a shortcut for {@link #extension(String, boolean)} with
     * <code>algo</code> set to an empty string and <code>feasible</code> set to true.
     * This means that the table will only contain feasible tuples.
     * <p>
     *
     * @param algo an indication for the algorithm to use for the table constraint
     * @return a TABLE constraint that captures the expression
     * @see Model#table(IntVar[], Tuples, String)
     * @see Model#table(IntVar, IntVar, Tuples, String)
     */
    default Constraint extension(String algo) {
        return extension(algo, true);
    }

    /**
     * Represents the relational expression as an extension constraint (aka, table).
     * This method is a shortcut for {@link #extension(String, boolean)} with
     * <code>algo</code> set to an empty string and <code>feasible</code> set to true.
     * This means that the table will only contain feasible tuples.
     * <p>
     *
     * @return a TABLE constraint that captures the expression
     * @see Model#table(IntVar[], Tuples, String)
     * @see Model#table(IntVar, IntVar, Tuples, String)
     */
    default Constraint extension() {
        return extension("");
    }

    /**
     * Embodies the relational expression as a constraint, in this order of preference:
     * <ol>
     *     <li>a logical expression over literals is turned into clauses, if there are not too many
     *     (at most 64, or at most linear in the number of literals); the equality (resp. difference)
     *     of two relational expressions is considered as their equivalence (resp. exclusive or),
     *     turned into clauses if they are binary or if the expression is too large for a table;</li>
     *     <li>a comparison of two linear expressions is posted as a single scalar constraint;</li>
     *     <li>if the cardinality of the domain is small enough and the number of variables is limited,
     *     an extension constraint (table) is used;</li>
     *     <li>otherwise, a single propagator filters the expression without intermediary variable
     *     (except with Lazy Clause Generation, or for an unsupported operator such as POW,
     *     where the expression is decomposed, see {@link #decompose()}).</li>
     * </ol>
     * <p>
     *
     * @return a Constraint that captures the relational expression.
     */
    default Constraint embody() {
        HashSet<IntVar> avars = new LinkedHashSet<>();
        extractVar(avars);
        IntVar[] uvars = avars.stream().sorted().toArray(IntVar[]::new);
        ReExpression logical = this instanceof LoExpression ? this
                : this instanceof BiReExpression ? ((BiReExpression) this).asLogical() : null;
        if (logical != null) {
            // a logical expression over literals is turned into clauses, if there are not too many:
            // at most linear in the number of literals (e.g., b <-> (l1 or ... or ln) needs n + 1 clauses).
            // An equivalence small enough to be a table is a table, unless its clauses are binary:
            // a longer clause is a sum, slower than a table (e.g., b <-> (x = 1 and y = 2))
            boolean fitsTable = logical != this && uvars.length <= 4
                    && VariableUtils.domainCardinality(uvars) <= Math.pow(2, 19);
            Constraint cnf = CNF.toConstraint(logical, Math.max(CNF.MAX_CLAUSES, nbLiterals(logical) + 1),
                    fitsTable ? 2 : Integer.MAX_VALUE);
            if (cnf != null) {
                return cnf;
            }
        }
        if (this instanceof LoExpression) {
            LoExpression exp = (LoExpression) this;
            if (exp.getOperator() == LoExpression.Operator.OR
                    && this.maxDepth() == 3) {
                // if the expression is a hidden clause, we decompose it
                int n = exp.getExpressionChild().length;
                int un = 0;
                int bi = 0;
                for (ArExpression e : exp.getExpressionChild()) {
                    if (e instanceof UnCReExpression  || e instanceof IntVar) {
                        un++;
                    } else if (e instanceof BiReExpression) {
                        bi++;
                    }
                }
                if(un == n){
                    // hidden clause composed of unary expressions only
                    return exp.decompose();
                }else if(bi > 0 && un > bi && bi + un == n) {
                    // hidden clause composed of unary and binary expressions only
                    return exp.decompose();
                }
            }
        }
        if (isLinear()) {
            // a single scalar constraint, without intermediary variable
            return decompose();
        }
        int card = (int) VariableUtils.domainCardinality(uvars);
        Map<IntVar, Integer> map = IntStream.range(0, uvars.length).boxed().collect(Collectors.toMap(i -> uvars[i], i -> i));
        double s = TuplesFactory.sample(Math.min(card, MAX_SAMPLING_SIZE), new Random(uvars[0].getModel().getSeed()), values -> beval(values, map), uvars);

        // the table stores either the allowed or the forbidden tuples
        boolean feasible = s <= FEASIBILITY_THRESHOLD;
        double nbTuples = (feasible ? s : 1 - s) * card;
        if (card <= Math.pow(2, 19) && uvars.length <= 4 && nbTuples <= Math.pow(2, 16)) {
            return extension("", feasible);
        }
        if (!getModel().getSolver().isLCG()) {
            // a single propagator, without intermediary variable (it does not explain its filtering)
            PropExpression.Tree tree = PropExpression.compile(this);
            if (tree != null) {
                return new ExpressionConstraint(tree, 1);
            }
        }
        return decompose();
    }

    /**
     * @param e a relational expression
     * @return the number of leaves of the logical part of <i>e</i>, that is, of the sub-expressions
     * that are not logical expressions
     */
    private static int nbLiterals(ReExpression e) {
        if (!(e instanceof LoExpression)) {
            return 1;
        }
        int n = 0;
        for (ArExpression c : e.getExpressionChild()) {
            n += c instanceof ReExpression ? nbLiterals((ReExpression) c) : 1;
        }
        return n;
    }

    /**
     * @param values int values to evaluate
     * @param map    mapping between variables of the topmost expression and position in <i>values</i>
     * @return an evaluation of this relational expression based on a tuple
     */
    default boolean beval(int[] values, Map<IntVar, Integer> map) {
        assert this instanceof BoolVar;
        return values[map.get(this)] == 1;
    }

    @Override
    default int ieval(int[] values, Map<IntVar, Integer> map) {
        return beval(values, map) ? 1 : 0;
    }

    /**
     * @param y some relational expressions
     * @return return the expression "x &and; y_1 &and; y_2 &and; ..." where this is "x"
     */
    default ReExpression and(ReExpression... y) {
        return new NaLoExpression(LoExpression.Operator.AND, this, y);
    }

    /**
     * @param y some relational expressions
     * @return return the expression "x &or; y_1 &or; y_2 &or; ..." where this is "x"
     */
    default ReExpression or(ReExpression... y) {
        return new NaLoExpression(LoExpression.Operator.OR, this, y);
    }

    /**
     * @param y a relational expression
     * @return return the expression "x &oplus; y_1 &oplus; y_2 &oplus; ..." where this is "x"
     */
    default ReExpression xor(ReExpression... y) {
        if (y.length == 1) {
            return new BiLoExpression(LoExpression.Operator.XOR, this, y[0]);
        } else {
            return new NaLoExpression(LoExpression.Operator.XOR, this, y);
        }
    }

    /**
     * @param y a relational expression
     * @return return the expression "x &rArr; y" where this is "x"
     */
    default ReExpression imp(ReExpression y) {
        return new BiLoExpression(LoExpression.Operator.IMP, this, y);
    }

    /**
     * With more than one argument, the equivalence is not evaluated as a chain of binary equivalences:
     * the expression is true if and only if all the expressions are equal, i.e. all true or all false.
     *
     * @param y some relational expressions
     * @return return the expression "x &hArr; y_1 &hArr; y_2 &hArr; ..." where this is "x"
     */
    default ReExpression iff(ReExpression... y) {
        if (y.length == 1) {
            return new BiLoExpression(LoExpression.Operator.IFF, this, y[0]);
        } else {
            return new NaLoExpression(LoExpression.Operator.IFF, this, y);
        }
    }

    /**
     * @return return the expression "&not;x" where this is "x"
     */
    default ReExpression not() {
        return new UnLoExpression(LoExpression.Operator.NOT, this);
    }

    /**
     * @param y1 an arithmetic expression
     * @param y2 an arithmetic expression
     * @return return "if(b,y1,y2)" where this is "b"
     */
    default ArExpression ift(ArExpression y1, ArExpression y2) {
        return new IfArExpression(this, y1, y2);
    }

    /**
     * @param y1 an arithmetic expression
     * @param y2 an int
     * @return return a arithmetic expression that is equal to y1 if b is true, y2 otherwise.
     */
    default ArExpression ift(ArExpression y1, int y2) {
        return new IfArExpression(this, y1, this.getModel().intVar(y2));
    }

    /**
     * @param y1 an int
     * @param y2 an arithmetic expression
     * @return return a arithmetic expression that is equal to y1 if b is true, y2 otherwise.
     */
    default ArExpression ift(int y1, ArExpression y2) {
        return new IfArExpression(this, this.getModel().intVar(y1), y2);
    }


    /**
     * @param y1 an int
     * @param y2 an int
     * @return return a arithmetic expression that is equal to y1 if b is true, y2 otherwise.
     */
    default ArExpression ift(int y1, int y2) {
        return new IfArExpression(this, this.getModel().intVar(y1), this.getModel().intVar(y2));
    }
}
