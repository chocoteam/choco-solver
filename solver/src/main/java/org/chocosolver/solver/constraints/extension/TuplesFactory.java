/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.constraints.extension;

import org.chocosolver.solver.Settings;
import org.chocosolver.solver.constraints.Operator;
import org.chocosolver.solver.exception.SolverException;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.util.tools.ArrayUtils;

import java.util.Random;

import static org.chocosolver.util.tools.ArrayUtils.concat;

/**
 * A Factory to ease generation of tuples.
 * One may keep in mind that tuples generation directly depends on the product of domain cardinality, but also on the algorithm defines in the filter.
 * and thus may be time consuming!
 * <br/>
 *
 * @author Charles Prud'homme
 * @since 24/04/2014
 */
public class TuplesFactory {

    TuplesFactory() {
    }


    /**
     * A method that generates all tuples from a set of variables and stores (and returns) the valid tuples wrt to the <code>filter</code>.
     * One may keep in mind that tuples generation directly depends on the product of domain cardinality, but also on the algorithm defines in the filter.
     *
     * @param filter   tuple validator
     * @param feasible are tuples feasible (or infeasible)
     * @param doms     domains
     * @return the valid tuples wrt to <code>filter</code>
     * @see <a href="http://stackoverflow.com/questions/8804852/generate-all-tuples-with-c-better-way-than-nested-loops">source</a>
     */
    public static Tuples generateTuples(TupleValidator filter, boolean feasible, int[]... doms) {
        Tuples tuples = new Tuples(feasible);
        int n = doms.length;
        int[] t = new int[n];
        int[] i = new int[n];
        for (int j = 0; j < n; j++) {
            t[j] = doms[j][0];
        }
        while (true) {
            if (filter.valid(t)) tuples.add(t.clone());
            int j;
            for (j = 0; j < n; j++) {
                i[j]++;
                if (i[j] < doms[j].length) {
                    t[j] = doms[j][i[j]];
                    break;
                }
                i[j] = 0;
                t[j] = doms[j][0];
            }
            if (j == n) break;
        }
        return tuples;

    }

    /**
     * A method that generates all tuples from a set of variables and stores (and returns) the valid tuples wrt to the <code>evaluator</code>.
     * One may keep in mind that tuples generation directly depends on the product of domain cardinality (without considering the result variable), but also on the algorithm defines in the filter.
     * Note that result variable should be in first position
     *
     * @param result a variable
     * @param evaluator tuple evaluator
     * @param vars concerned variables without the result
     * @return the valid tuples
     */
    public static Tuples generateTuplesWithResult(IntVar result, TupleEvaluator evaluator, IntVar... vars) {
        return generateTuplesWithResult(result, TupleValidator.TRUE, evaluator, vars);
    }

    /**
     * A method that generates all tuples from a set of variables and stores (and returns) the valid tuples wrt to the <code>evaluator</code>.
     * Includes a filter to prevent some forbidden operations (e.g. dividing by 0)
     * One may keep in mind that tuples generation directly depends on the product of domain cardinality (without considering the result variable), but also on the algorithm defines in the filter.
     * Note that result variable should be in first position
     *
     * @param result a variable
     * @param filter validator called before the tuple evaluator
     * @param evaluator tuple evaluator
     * @param vars concerned variables without the result
     * @return the valid tuples
     */
    public static Tuples generateTuplesWithResult(IntVar result, TupleValidator filter, TupleEvaluator evaluator, IntVar... vars) {
        Tuples tuples = new Tuples(true);
        int n = vars.length;
        int[] cvalue = new int[n];
        int[] tuple = new int[n];
        for (int j = 0; j < n; j++) {
            tuple[j] = cvalue[j] = vars[j].getLB();
        }
        while (true) {
            if (filter.valid(tuple)) {
                int value = evaluator.compute(tuple);
                if (result.contains(value)) {
                    int[] tupleWithResult = new int[n + 1];
                    System.arraycopy(tuple, 0, tupleWithResult, 1, n);
                    tupleWithResult[0] = value;
                    tuples.add(tupleWithResult);
                }
            }
            int j;
            for (j = 0; j < n; j++) {
                int v = tuple[j] = cvalue[j] = vars[j].nextValue(cvalue[j]);
                if (v < Integer.MAX_VALUE) {
                    break;
                }
                tuple[j] = cvalue[j] = vars[j].getLB();
            }
            if (j == n) break;
        }
        return tuples;
    }

    /**
     * A method that generates all tuples from a set of variables and stores (and returns) the valid tuples wrt to the <code>filter</code>.
     * One may keep in mind that tuples generation directly depends on the product of domain cardinality, but also on the algorithm defines in the filter.
     *
     * @param filter   tuple validator
     * @param feasible are tuples feasible (or infeasible)
     * @param vars     concerned variables
     * @return the valid tuples wrt to <code>filter</code>
     */
    public static Tuples generateTuples(TupleValidator filter, boolean feasible, IntVar... vars) {
        Tuples tuples = new Tuples(feasible);
        int n = vars.length;
        int[] cvalue = new int[n];
        int[] t = new int[n];
        for (int j = 0; j < n; j++) {
            t[j] = cvalue[j] = vars[j].getLB();
        }
        while (true) {
            if (filter.valid(t)) tuples.add(t.clone());
            int j;
            for (j = 0; j < n; j++) {
                int v = t[j] = cvalue[j] = vars[j].nextValue(cvalue[j]);
                if (v < Integer.MAX_VALUE) {
                    break;
                }
                t[j] = cvalue[j] = vars[j].getLB();
            }
            if (j == n) break;
        }
        return tuples;

    }

    /**
     * A method that generates all tuples from a set of variables and stores (and returns) the valid tuples wrt to the <code>filter</code>.
     * One may keep in mind that tuples generation directly depends on the product of domain cardinality, but also on the algorithm defines in the filter.
     *
     * @param filter   tuple validator
     * @param vars     concerned variables
     * @return two Tuples objects, the first one contains the valid tuples and the second one contains the invalid tuples
     */
    public static Tuples[] generateTuples(TupleValidator filter, IntVar... vars) {
        Tuples[] tuples = new Tuples[2];
        tuples[0] = new Tuples(true);
        tuples[1] = new Tuples(false);
        int n = vars.length;
        int[] cvalue = new int[n];
        int[] t = new int[n];
        for (int j = 0; j < n; j++) {
            t[j] = cvalue[j] = vars[j].getLB();
        }
        while (true) {
            if (filter.valid(t)) {
                tuples[0].add(t.clone());
            } else {
                tuples[1].add(t.clone());
            }
            int j;
            for (j = 0; j < n; j++) {
                int v = t[j] = cvalue[j] = vars[j].nextValue(cvalue[j]);
                if (v < Integer.MAX_VALUE) {
                    break;
                }
                t[j] = cvalue[j] = vars[j].getLB();
            }
            if (j == n) break;
        }
        return tuples;

    }

    /**
     * Randomly generate <i>n</i> tuples from <i>vars</i> and return the number of tuples that are valid according to <i>filter</i>
     * as the ratio of valid tuples over the total number of tuples.
     * @param n number of tuples to generate
     * @param filter tuple validator
     * @param vars concerned variables
     * @return the ratio of valid tuples over the total number of tuples
     */
    public static double sample(int n, Random rnd, TupleValidator filter, IntVar... vars){
        int valid = 0;
        for (int i = 0; i < n; i++) {
            int[] t = new int[vars.length];
            for (int j = 0; j < vars.length; j++) {
                int v = vars[j].getLB() + rnd.nextInt(vars[j].getUB() - vars[j].getLB() + 1);
                while(!vars[j].contains(v)){
                    v = vars[j].getLB() + rnd.nextInt(vars[j].getUB() - vars[j].getLB() + 1);
                }
                t[j] = v;
            }
            if (filter.valid(t)) {
                valid++;
            }
        }
        return ((double) valid) / n;
    }

    /**
     * A method that randomly generates tuples from a set of variables.
     *
     * @param proba  probability to keep a tuple in Tuples (0 < proba < 1)
     * @param random an instance of pseudorandom numbers streamer
     * @param vars   concerned variables
     * @return the set of retain tuples, which can be empty
     * @implNote <p>
     * If <i>proba</i> <= 0, then the tuple list will be empty
     * </p>
     * <p>
     * If <i>proba</i> > 1, then all combination will be retained
     * </p>
     * <p>All combinations of instantiations of <i>vars</i> are generated
     * and for each of them, an instantiation is kept with probability <i>p</i>.
     * </p>
     */
    public static Tuples randomTuples(final double proba, final Random random, IntVar... vars) {
        return generateTuples(vs -> random.nextDouble() < proba, true, vars);
    }

    // BEWARE: PLEASE, keep signatures sorted by increasing arity and alphabetical order!!

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
    // BINARIES
    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    /**
     * Generate valid tuples for absolute constraint: VAR1 = |VAR2|
     *
     * @return a Tuples object, reserved for a table constraint
     */
    public static Tuples absolute(IntVar VAR1, IntVar VAR2) {
        return generateTuples(values -> values[0] == Math.abs(values[1]), true, VAR1, VAR2);
    }

    /**
     * Generate valid tuples for VAR1 OP VAR2, where OP in {"=", "!=", ">","<",">=","<="}
     *
     * @return a Tuples object, reserved for a table constraint
     */
    public static Tuples arithm(IntVar VAR1, String OP, IntVar VAR2) {
        final Operator op = Operator.get(OP);
        return generateTuples(values -> {
            switch (op) {
                case LT:
                    return values[0] < values[1];
                case GT:
                    return values[0] > values[1];
                case LE:
                    return values[0] <= values[1];
                case GE:
                    return values[0] >= values[1];
                case NQ:
                    return values[0] != values[1];
                case EQ:
                    return values[0] == values[1];
                default:
                    throw new SolverException("Unexpected Tuple operator " + op
                            + " (should be in {\"=\", \"!=\", \">\",\"<\",\">=\",\"<=\"})");
            }
        }, true, VAR1, VAR2);
    }

    /**
     * Generate valid tuples for an element constraint : TABLE[INDEX-OFFSET] = VALUE
     *
     * @param VALUE  an integer variable taking its value in TABLE
     * @param TABLE  an array of integer values
     * @param INDEX  an integer variable representing the value of VALUE in TABLE
     * @param OFFSET offset matching INDEX.LB and TABLE[0] (Generally 0)
     * @return a Tuples object, reserved for a table constraint
     */
    public static Tuples element(IntVar VALUE, int[] TABLE, IntVar INDEX, int OFFSET) {
        Tuples t = new Tuples(true);
        for (int v = INDEX.getLB(); v <= INDEX.getUB(); v = INDEX.nextValue(v)) {
            if (v - OFFSET >= 0 && v - OFFSET < TABLE.length && VALUE.contains(TABLE[v - OFFSET])) {
                t.add(TABLE[v - OFFSET], v);
            }
        }
        return t;
    }

    /**
     * Generate valid tuples for an element constraint : MATRIX[ROWINDEX-ROWOFFSET][COLINDEX-COLOFFSET] = VALUE
     *
     * @param VALUE     an integer variable taking its value in MATRIX
     * @param MATRIX    an array of integer values
     * @param ROWINDEX  an integer variable representing the row of value of VALUE in MATRIX
     * @param ROWOFFSET offset matching ROWINDEX.LB and MATRIX[0] (Generally 0)
     * @param COLINDEX  an integer variable representing the column of value of VALUE in MATRIX
     * @param COLOFFSET offset matching COLINDEX.LB and MATRIX[][0] (Generally 0)
     * @return a Tuples object, reserved for a table constraint
     */
    public static Tuples element(IntVar VALUE, int[][] MATRIX,
                                 IntVar ROWINDEX, int ROWOFFSET,
                                 IntVar COLINDEX, int COLOFFSET) {
        Tuples t = new Tuples(true);
        for (int i = 0; i < MATRIX.length; i++) {
            for (int j = 0; j < MATRIX[i].length; j++) {
                if (ROWINDEX.contains(i - ROWOFFSET)
                        && COLINDEX.contains(j - COLOFFSET)
                        && VALUE.contains(MATRIX[i][j])) {
                    t.add(i, j, MATRIX[i - -ROWOFFSET][j - COLOFFSET]);
                }
            }
        }
        return t;
    }

    /**
     * Generate valid tuples for minimum constraint: x % m = result
     *
     * @return a Tuples object, reserved for a table constraint
     */
    public static Tuples modulo(IntVar result, IntVar x, int m) {
        return generateTuplesWithResult(result, values -> values[0] % m, x);
    }

    /**
     * Generate valid tuples for absolute constraint: VAR1  = VAR2^POWER
     *
     * @return a Tuples object, reserved for a table constraint
     */
    public static Tuples power(IntVar VAR1, IntVar VAR2, final int POWER) {
        return generateTuples(values -> values[0] == Math.pow(values[1], POWER), true, VAR1, VAR2);
    }

    /**
     * Generate valid tuples for absolute constraint: result  = x^2
     *
     * @return a Tuples object, reserved for a table constraint
     */
    public static Tuples square(IntVar result, IntVar x) {
        return generateTuplesWithResult(result, values -> (int) Math.pow(values[0], 2), x);
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
    // TERNARIES
    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    /**
     * Generate valid tuples for euclidean division constraint: dividend / divisor = result, rounding towards 0
     *
     * @return a Tuples object, reserved for a table constraint
     */
    public static Tuples eucl_div(IntVar result, IntVar dividend, IntVar divisor) {
        return generateTuplesWithResult(result, TupleValidator.TRUE, values -> values[0] / values[1], dividend, divisor);
    }

    /**
     * Generate valid tuples for minus constraint: MAX = max(VAR1,VAR2)
     *
     * @return a Tuples object, reserved for a table constraint
     */
    public static Tuples maximum(IntVar VAR1, IntVar VAR2, IntVar MAX) {
        return generateTuples(values -> values[0] == Math.max(values[1], values[2]), true, MAX, VAR1, VAR2);
    }

    /**
     * Generate valid tuples for minimum constraint: MIN = min(VAR1,VAR2)
     *
     * @return a Tuples object, reserved for a table constraint
     */
    public static Tuples minimum(IntVar VAR1, IntVar VAR2, IntVar MIN) {
        return generateTuples(values -> values[0] == Math.min(values[1], values[2]), true, MIN, VAR1, VAR2);
    }

    /**
     * Generate valid tuples for minimum constraint: x % y = result
     *
     * @return a Tuples object, reserved for a table constraint
     */
    public static Tuples modulo(IntVar result, IntVar x, IntVar y) {
        return generateTuplesWithResult(result, values -> values[1] != 0, values -> values[0] % values[1], x, y);
    }

    /**
     * Generate valid tuples for minus constraint: VAR1 - VAR2 = RESULT
     *
     * @return a Tuples object, reserved for a table constraint
     */
    public static Tuples minus(IntVar VAR1, IntVar VAR2, IntVar RESULT) {
        return generateTuples(values -> values[0] - values[1] == values[2], true, VAR1, VAR2, RESULT);
    }

    /**
     * Generate valid tuples for plus constraint: VAR1 + VAR2 = RESULT
     *
     * @return a Tuples object, reserved for a table constraint
     */
    public static Tuples plus(IntVar VAR1, IntVar VAR2, IntVar RESULT) {
        return generateTuples(values -> values[0] + values[1] == values[2], true, VAR1, VAR2, RESULT);
    }

    /**
     * Generate valid tuples for times constraint: x * y = result
     *
     * @return a Tuples object, reserved for a table constraint
     */
    public static Tuples times(IntVar result, IntVar x, IntVar y) {
        return generateTuplesWithResult(result, values -> values[0] * values[1], x, y);
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
    // NARIES
    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    /**
     * Generate valid tuples for allDifferent constraint
     *
     * @param VARS concerned variables
     * @return a Tuples object, reserved for a table constraint
     */
    public static Tuples allDifferent(IntVar... VARS) {
        return generateTuples(values -> {
            for (int i = 0; i < values.length - 1; i++) {
                for (int j = i + 1; j < values.length; j++) {
                    if (values[j] == values[i]) return false;
                }
            }
            return true;
        }, true, VARS);
    }

    /**
     * Generate valid tuples for allEquals constraint
     *
     * @param VARS concerned variables
     * @return a Tuples object, reserved for a table constraint
     */
    public static Tuples allEquals(IntVar... VARS) {
        int min = Integer.MIN_VALUE;
        int max = Integer.MAX_VALUE;
        for (int i = 0; i < VARS.length; i++) {
            min = Math.max(min, VARS[i].getLB());
            max = Math.min(max, VARS[i].getUB());
        }
        Tuples tuples = new Tuples(true);
        for (int k = min; k <= max; k++) {
            int[] t = new int[VARS.length];
            for (int i = 0; i < VARS.length; i++) {
                t[i] = k;
            }
            tuples.add(t.clone());
        }
        return tuples;
        /*return generateTuples(new TupleValidator() {
            @Override
            public boolean valid(int... values) {
                for (int i = 0; i < values.length - 1; i++) {
                    if (values[i] != values[i + 1]) return false;
                }
                return true;
            }
        }, true, VARS);*/
    }

    /**
     * Generate valid tuples for lexChainLess constraint
     *
     * @param VARS concerned variables
     * @return a Tuples object, reserved for a table constraint
     */
    public static Tuples lex_chain_less(IntVar... VARS) {
        return generateTuples(values -> {
            for (int i = 0; i < values.length - 1; i++) {
                if (values[i] < values[i + 1]) return false;
            }
            return true;
        }, true, VARS);
    }

    /**
     * Generate valid tuples for lexChainLessEq constraint
     *
     * @param VARS concerned variables
     * @return a Tuples object, reserved for a table constraint
     */
    public static Tuples lex_chain_less_eq(IntVar... VARS) {
        return generateTuples(values -> {
            for (int i = 0; i < values.length - 1; i++) {
                if (values[i] <= values[i + 1]) return false;
            }
            return true;
        }, true, VARS);
    }

    /**
     * Generate valid tuples for &#8721;<sub>i in |VARS|</sub>VARS<sub>i</sub>*COEFFS<sub>i</sub> OPERATOR SCALAR
     *
     * @param VARS concerned variables
     * @return a Tuples object, reserved for a table constraint
     */
    public static Tuples scalar(IntVar[] VARS, final int[] COEFFS, IntVar SCALAR, final int SCALAR_COEFF) {
        Tuples left = generateTuples(TupleValidator.TRUE, true, VARS);
        Tuples tuples = new Tuples(true);
        int n = VARS.length;
        for (int[] tleft : left.tuples) {
            int right = 0;
            for (int i = 0; i < n; i++) {
                right += tleft[i] * COEFFS[i];
            }
            if (right % SCALAR_COEFF == 0 && SCALAR.contains(right / SCALAR_COEFF)) {
                int[] t = new int[n + 1];
                System.arraycopy(tleft, 0, t, 0, n);
                t[n] = right / SCALAR_COEFF;
                tuples.add(t);
            }
        }
        return tuples;
    }

    /**
     * Generate valid tuples for &#8721;<sub>i in |VARS|</sub>VARS<sub>i</sub>*COEFFS<sub>i</sub> OPERATOR SCALAR + CSTE
     * <p>
     * with OPERATOR in {"=", "!=", ">","<",">=","<="}
     *
     * @param VARS concerned variables
     * @return a Tuples object, reserved for a table constraint
     */
    public static Tuples scalar(IntVar[] VARS, final int[] COEFFS, final String OPERATOR, IntVar SCALAR, final int SCALAR_COEFF, int CSTE) {
        if ("=".equals(OPERATOR) && CSTE == 0) {
            return scalar(VARS, COEFFS, SCALAR, SCALAR_COEFF);
        }
        final Operator op = Operator.get(OPERATOR);
        return generateTuples(values -> {
            int scalar = 0;
            for (int i = 0; i < values.length - 1; i++) {
                scalar += values[i] * COEFFS[i];
            }
            switch (op) {
                case LT:
                    return scalar < values[values.length - 1] * SCALAR_COEFF + CSTE;
                case GT:
                    return scalar > values[values.length - 1] * SCALAR_COEFF + CSTE;
                case LE:
                    return scalar <= values[values.length - 1] * SCALAR_COEFF + CSTE;
                case GE:
                    return scalar >= values[values.length - 1] * SCALAR_COEFF + CSTE;
                case NQ:
                    return scalar != values[values.length - 1] * SCALAR_COEFF + CSTE;
                case EQ:
                    return scalar == values[values.length - 1] * SCALAR_COEFF + CSTE;
                default:
                    throw new SolverException("Unexpected Tuple operator " + op
                            + " (should be in {\"=\", \"!=\", \">\",\"<\",\">=\",\"<=\"})");
            }
        }, true, concat(VARS, SCALAR));
    }

    /**
     * Generate valid tuples for &#8721;<sub>i in |VARS|</sub>VARS<sub>i</sub> OPERATOR SUM + CSTE
     * <p>
     * with OPERATOR in {"=", "!=", ">","<",">=","<="}
     *
     * @param VARS concerned variables
     * @return a Tuples object, reserved for a table constraint
     */
    public static Tuples sum(IntVar[] VARS, final String OPERATOR, IntVar SUM, int CSTE) {
        final Operator op = Operator.get(OPERATOR);
        return generateTuples(values -> {
            int sum = 0;
            for (int i = 0; i < values.length - 1; i++) {
                sum += values[i];
            }
            switch (op) {
                case LT:
                    return sum < values[values.length - 1] + CSTE;
                case GT:
                    return sum > values[values.length - 1] + CSTE;
                case LE:
                    return sum <= values[values.length - 1] + CSTE;
                case GE:
                    return sum >= values[values.length - 1] + CSTE;
                case NQ:
                    return sum != values[values.length - 1] + CSTE;
                case EQ:
                    return sum == values[values.length - 1] + CSTE;
                default:
                    throw new SolverException("Unexpected Tuple operator " + op
                            + " (should be in {\"=\", \"!=\", \">\",\"<\",\">=\",\"<=\"})");
            }
        }, true, concat(VARS, SUM));
    }

    /**
     * Check whether the intension constraint to extension constraint substitution is enabled and can be achieved
     *
     * @param VARS list of variables involved
     * @return a boolean
     */
    public static boolean canBeTupled(IntVar... VARS) {
        Settings settings = VARS[0].getModel().getSettings();
        if (!settings.enableTableSubstitution()) {
            return false;
        }
        long doms = 1;
        for (int i = 0; i < VARS.length && doms < settings.getMaxTupleSizeForSubstitution(); i++) {
            if (!VARS[i].hasEnumeratedDomain()) {
                return false;
            }
            doms *= VARS[i].getDomainSize();
        }
        return (doms < settings.getMaxTupleSizeForSubstitution());
    }

    /**
     * Check whether the intension constraint to extension constraint substitution is enabled and can be achieved
     * Differs from canBeTupled in that the result variable is excluded from the search space estimate
     *
     * @param RESULT result variable
     * @param VARS list of variables inducing combinations
     * @return a boolean
     */
    public static boolean canBeTupledWithResult(IntVar RESULT, IntVar... VARS) {
        Settings settings = RESULT.getModel().getSettings();
        if (!settings.enableTableSubstitution()) {
            return false;
        }
        // with LCG, the table replaces a bounded variable by an enumerated copy restricted to the values of the tuples
        // (see ISatFactory#addTable): the result may have a bounded domain
        if (!RESULT.hasEnumeratedDomain() && !settings.isLCG()) {
            return false;
        }
        long doms = 1;
        for (int i = 0; i < VARS.length && doms < settings.getMaxTupleSizeForSubstitution(); i++) {
            if (!VARS[i].hasEnumeratedDomain()) {
                return false;
            }
            doms *= VARS[i].getDomainSize();
        }
        return (doms < settings.getMaxTupleSizeForSubstitution());
    }
}
