/*
 * This file is part of choco-solver, http://choco-solver.org/
 * Copyright (c) 1999, IMT Atlantique.
 * SPDX-License-Identifier: BSD-3-Clause.
 * See LICENSE file in the project root for full license information.
 */
package org.chocosolver.solver.variables;

import org.chocosolver.solver.ISelf;
import org.chocosolver.solver.Model;
import gnu.trove.set.hash.TIntHashSet;
import org.chocosolver.solver.constraints.binary.element.ElementFactory;
import org.chocosolver.solver.constraints.extension.TuplesFactory;
import org.chocosolver.solver.constraints.presolve.MinMaxPresolve;
import org.chocosolver.solver.exception.SolverException;
import org.chocosolver.util.tools.MathUtils;
import org.chocosolver.util.tools.VariableUtils;

import java.util.Arrays;

/**
 * Interface to create variables resulting from functions (encoded as constraints).
 * <p>
 *
 * @author Jean-Guillaume FAGES
 */
public interface IResultVariableFactory extends ISelf<Model> {

	//*************************************************************************************
	// MODULO
	//*************************************************************************************

	/**
	 * Creates an integer variable equal to x % c
	 *
	 * @param name the result variable name
	 * @param x    an integer variable
	 * @param mod  an integer
	 * @return an intvar equal to x % c
	 */
	default IntVar mod(String name, IntVar x, int mod) {
		if (mod == 0) {
			throw new SolverException("a should not be 0 for " + x.getName() + " MOD a = " + name);
		}
		final IntVar result;
		if (x.hasEnumeratedDomain() && x.getDomainSize() <= 10) {
			int[] domain = x.stream().map(v -> v % mod).toArray();
			result = ref().intVar(name, domain);
		} else {
			int lb;
			int ub;
			int absMod = Math.abs(mod);
			if (x.getLB() >= 0) {
				lb = 0;
				ub = absMod - 1;
			} else if (x.getUB() < 0) {
				lb = -absMod + 1;
				ub = 0;
			} else {
				lb = -absMod + 1;
				ub = absMod - 1;
			}
			result = ref().intVar(name, lb, ub);
		}
		ref().mod(x, mod, result).post();
		return result;
	}

	/**
	 * Creates an integer variable equal to x % y
	 *
	 * @param name the result variable name
	 * @param x    an integer variable
	 * @param y    an integer variable
	 * @return an intvar equal to x % y
	 */
	default IntVar mod(String name, IntVar x, IntVar y) {
		if (y.isInstantiated()) {
			return mod(name, x, y.getValue());
		}
		int lb;
		int ub;
		int absMod = Math.max(Math.abs(y.getLB()), Math.abs(y.getUB()));
		if (x.getLB() >= 0) {
			lb = 0;
			ub = absMod - 1;
		} else if (x.getUB() < 0) {
			lb = -absMod + 1;
			ub = 0;
		} else {
			lb = -absMod + 1;
			ub = absMod - 1;
		}
		IntVar result = ref().intVar(name, lb, ub);
		ref().mod(x, y, result).post();
		return result;
	}

	//*************************************************************************************
	// TIMES
	//*************************************************************************************

	/**
	 * Creates an integer variable equal to x * y.
	 * <p>
	 * When a factor is instantiated, returns an affine view of the other factor (<i>name</i> is then unused).
	 * When the multiplication is turned into a table (table substitution enabled, small enumerated domains),
	 * the variable is created over the values that x * y reaches, otherwise over the bounds of x * y.
	 * With LCG, such a variable is enumerated over these values only, whatever the size of its bounds.
	 * When x and y are the same variable, see {@link #square(String, IntVar)}.
	 *
	 * @param name name of the resulting variable
	 * @param x    an integer variable
	 * @param y    an integer variable
	 * @return an integer variable equal to x * y
	 */
	default IntVar times(String name, IntVar x, IntVar y) {
		if (x == y) {
			return square(name, x);
		} else if (y.isInstantiated()) {
			return ref().mul(x, y.getValue());
		} else if (x.isInstantiated()) {
			return ref().mul(y, x.getValue());
		}
		IntVar result = null;
		if (TuplesFactory.canBeTupled(x, y)) {
			TIntHashSet values = new TIntHashSet();
			for (int vx = x.getLB(); vx <= x.getUB() && values != null; vx = x.nextValue(vx)) {
				for (int vy = y.getLB(); vy <= y.getUB(); vy = y.nextValue(vy)) {
					long value = (long) vx * vy;
					if ((int) value != value) {
						values = null; // overflow: falls back to the bounds
						break;
					}
					values.add((int) value);
				}
			}
			result = values == null ? null : ref().intVar(name, values.toArray());
		}
		if (result == null) {
			int[] bounds = VariableUtils.boundsForMultiplication(x, y);
			result = ref().intVar(name, bounds[0], bounds[1]);
		}
		ref().times(x, y, result).post();
		return result;
	}

	/**
	 * Creates an integer variable equal to x * x.
	 * <p>
	 * When the square is turned into a table (LCG, table substitution enabled, small enumerated domain),
	 * the variable is created over the squares of the values of x, otherwise over the bounds of x * x.
	 * When x is instantiated, returns a constant (<i>name</i> is then unused).
	 * With LCG, such a variable is enumerated over these values only, whatever the size of its bounds.
	 *
	 * @param name name of the resulting variable
	 * @param x    an integer variable
	 * @return an integer variable equal to x * x
	 */
	default IntVar square(String name, IntVar x) {
		if (x.isInstantiated()) {
			return ref().intVar(MathUtils.safeMultiply(x.getValue(), x.getValue()));
		}
		long lb = (long) x.getLB() * x.getLB();
		long ub = (long) x.getUB() * x.getUB();
		long max = Math.max(lb, ub);
		long min = x.getLB() <= 0 && x.getUB() >= 0 ? 0 : Math.min(lb, ub);
		IntVar result;
		// only LCG turns the square into a table (pow), otherwise a propagator reasons on the bounds
		if (max <= Integer.MAX_VALUE && ref().getSolver().isLCG() && TuplesFactory.canBeTupled(x)) {
			TIntHashSet values = new TIntHashSet();
			for (int v = x.getLB(); v <= x.getUB(); v = x.nextValue(v)) {
				values.add(v * v);
			}
			result = ref().intVar(name, values.toArray());
		} else {
			result = ref().intVar(name, MathUtils.safeCast(min), MathUtils.safeCast(max));
		}
		ref().square(result, x).post();
		return result;
	}

	//*************************************************************************************
	// SUM
	//*************************************************************************************

	/**
	 * Creates an integer variable equal to the sum of input variables toSum
	 *
	 * @param name  name of the resulting variable
	 * @param toSum integer variables to be summed
	 * @return an integer variable equal to the sum of input variables toSum
	 */
	default IntVar sum(String name, IntVar... toSum) {
		int lb = MathUtils.safeSum(Arrays.stream(toSum).mapToInt(IntVar::getLB));
		int ub = MathUtils.safeSum(Arrays.stream(toSum).mapToInt(IntVar::getUB));
		IntVar result = ref().intVar(name, lb, ub, true);
		if (!result.isInstantiated()) {
			ref().sum(toSum, "=", result).post();
		}
		return result;
	}

	//*************************************************************************************
	// COUNT
	//*************************************************************************************

	/**
	 * Creates a variable counting how many variables in vars are equal to value
	 *
	 * @param name  name of the result variable
	 * @param value integer value whose occurrence in vars to be counted
	 * @param vars  integer variables to be counted
	 * @return a variable counting how many variables in vars are equal to value
	 */
	default IntVar count(String name, int value, IntVar... vars) {
		int lb = (int) Arrays.stream(vars).filter(v -> v.isInstantiatedTo(value)).count();
		int ub = (int) Arrays.stream(vars).filter(v -> v.contains(value)).count();
		IntVar result = ref().intVar(name, lb, ub, true);
		if (!result.isInstantiated()) {
			ref().count(value, vars, result).post();
		}
		return result;
	}

	/**
	 * Creates a variable counting how many variables in vars are equal to value
	 *
	 * @param name  name of the result variable
	 * @param value integer variable whose occurrence in vars is to be counted
	 * @param vars  integer variables to be counted
	 * @return a variable counting how many variables in vars are equal to value
	 */
	default IntVar count(String name, IntVar value, IntVar... vars) {
		if (value.isInstantiated()) {
			return count(name, value.getValue(), vars);
		}
		IntVar result = ref().intVar(name, 0, vars.length, true);
		if (!result.isInstantiated()) {
			ref().count(value, vars, result).post();
		}
		return result;
	}

	//*************************************************************************************
	// ELEMENT
	//*************************************************************************************

	/**
	 * Creates a variable equal to table[index]
	 *
	 * @param name   name of the result variable
	 * @param table  the array of values
	 * @param index  the index variable
	 * @return an integer variable
	 */
	default IntVar element(String name, int[] table, IntVar index) {
		return element(name, table, index, 0);
	}

	/**
	 * Creates a variable equal to table[index-offset]
	 *
	 * @param name   name of the result variable
	 * @param table  the array of values
	 * @param index  the index variable
	 * @param offset parameter applying to index
	 * @return an integer variable
	 */
	default IntVar element(String name, int[] table, IntVar index, int offset) {
		int n = table.length;
		if (n == 0) {
			throw new IllegalArgumentException("empty table");
		}
		// single value
		int nbValues = (int) Arrays.stream(table).distinct().count();
		if (nbValues == 1) {
			ref().member(index, offset, offset + table.length - 1).post();
			return ref().intVar(name, table[0]);
		}
		IntVar result;
		// large tables
		if (n > 50 && index.hasEnumeratedDomain() && !ref().getSolver().isLCG()) {
			// table reduction by merging same value cells
			if (nbValues * 10 < n) {
				result = index.getModel().intVar(name, table);
				ElementFactory.buildReducedElementAC(result, table, index, offset).post();
			} else {
				// bound counsistency on result variable (fast)
				int lb = Arrays.stream(table).min().getAsInt();
				int ub = Arrays.stream(table).max().getAsInt();
				result = index.getModel().intVar(name, lb, ub, true);
				ElementFactory.buildElementBC(result, table, index, offset).post();
			}
		} else {
			// classical element constraint
			result = index.getModel().intVar(name, table);
			ref().element(result, table, index, offset).post();
		}
		return result;
	}

	/**
	 * Creates a variable equal to table[index-offser]
	 *
	 * @param name   name of the result variable
	 * @param table  array of integer variables
	 * @param index  variable indicating which cell to select
	 * @param offset parameter applying to index
	 * @return a variable equal to table[index-offser]
	 */
	default IntVar element(String name, IntVar[] table, IntVar index, int offset) {
		int lb = index.stream()
				.filter(v -> v >= offset && v < table.length + offset)
				.map(v -> table[v - offset].getLB()).min().getAsInt();
		int ub = index.stream()
				.filter(v -> v >= offset && v < table.length + offset)
				.map(v -> table[v - offset].getUB()).max().getAsInt();
		IntVar result = ref().intVar(name, lb, ub);
		if (!result.isInstantiated()) {
			ref().element(result, table, index, offset).post();
		} else if (index.getLB() < offset || index.getUB() > offset + table.length - 1) {
			ref().member(index, offset, offset + table.length - 1).post();
		}
		return result;
	}

	/**
	 * Creates a variable equal to min(vars).
	 * The variables of <i>vars</i> that cannot be the minimum are ignored
	 * (see {@link MinMaxPresolve#undominated(IntVar[], boolean)}): when a single one remains,
	 * it is returned and <i>name</i> is not used.
	 *
	 * @param name name of the result variable
	 * @param vars a set of integer variables
	 * @return a variable equal to min(vars)
	 */
	default IntVar min(String name, IntVar... vars) {
		IntVar[] kept = MinMaxPresolve.undominated(vars, false);
		if (kept.length == 1) {
			return kept[0];
		}
		int lb = Arrays.stream(kept).mapToInt(IntVar::getLB).min().getAsInt();
		int ub = Arrays.stream(kept).mapToInt(IntVar::getUB).min().getAsInt();
		IntVar result = ref().intVar(name, lb, ub);
		ref().min(result, kept).post();
		return result;
	}

	/**
	 * Creates a variable equal to max(vars).
	 * The variables of <i>vars</i> that cannot be the maximum are ignored
	 * (see {@link MinMaxPresolve#undominated(IntVar[], boolean)}): when a single one remains,
	 * it is returned and <i>name</i> is not used.
	 *
	 * @param name name of the result variable
	 * @param vars a set of integer variables
	 * @return a variable equal to max(vars)
	 */
	default IntVar max(String name, IntVar[] vars) {
		IntVar[] kept = MinMaxPresolve.undominated(vars, true);
		if (kept.length == 1) {
			return kept[0];
		}
		int lb = Arrays.stream(kept).mapToInt(IntVar::getLB).max().getAsInt();
		int ub = Arrays.stream(kept).mapToInt(IntVar::getUB).max().getAsInt();
		IntVar result = ref().intVar(name, lb, ub);
		ref().max(result, kept).post();
		return result;
	}

	/**
	 * Creates a variable equal to argmin(vars)
	 *
	 * @param name name of the result variable
	 * @param vars a set of integer variables
	 * @return a variable equal to argmin(vars)
	 */
	default IntVar argmin(String name, IntVar[] vars) {
		IntVar result = ref().intVar(name, 0, vars.length - 1, false);
		if (!result.isInstantiated()) {
			ref().argmin(result, 0, vars).post();
		}
		return result;
	}

	/**
	 * Creates a variable equal to argmax(vars)
	 *
	 * @param name name of the result variable
	 * @param vars a set of integer variables
	 * @return a variable equal to argmax(vars)
	 */
	default IntVar argmax(String name, IntVar[] vars) {
		IntVar result = ref().intVar(name, 0, vars.length - 1, false);
		if (!result.isInstantiated()) {
			ref().argmax(result, 0, vars).post();
		}
		return result;
	}


	//*************************************************************************************
	// SET CONSTRAINTS
	//*************************************************************************************

	/**
	 * Creates a set variable equal to the union of vars
	 *
	 * @param name name of the result variable
	 * @param vars integer variables
	 * @return a set variable equal to the union of vars
	 */
	default SetVar union(String name, IntVar... vars) {
		int[] lb = new int[0];
		int[] ub = Arrays.stream(vars).flatMapToInt(IntVar::stream).distinct().toArray();
		SetVar result = ref().setVar(name, lb, ub);
		if (!result.isInstantiated()) {
			ref().union(vars, result).post();
		}
		return result;
	}

	/**
	 * Creates a set variable equal to the union of sets
	 *
	 * @param name name of the result variable
	 * @param sets set variables
	 * @return a set variable equal to the union of sets
	 */
	default SetVar union(String name, SetVar... sets) {
		int[] lb = new int[0];
		int[] ub = Arrays.stream(sets).flatMapToInt(s -> Arrays.stream(s.getUB().toArray())).distinct().toArray();
		SetVar result = ref().setVar(name, lb, ub);
		if (!result.isInstantiated()) {
			ref().union(sets, result).post();
		}
		return result;
	}

	/**
	 * Creates a set variable equal to the intersection of sets
	 *
	 * @param name name of the result variable
	 * @param sets set variables
	 * @return a set variable equal to the intersection of sets
	 */
	default SetVar intersection(String name, SetVar... sets) {
		int[] lb = new int[0];
		int[] ub = Arrays.stream(sets).flatMapToInt(s -> Arrays.stream(s.getUB().toArray())).distinct().toArray();
		SetVar result = ref().setVar(name, lb, ub);
		if (!result.isInstantiated()) {
			ref().intersection(sets, result).post();
		}
		return result;
	}

	/**
	 * Creates a variable counting how many set variables are empty
	 *
	 * @param name name of the result variable
	 * @param vars set variables
	 * @return an integer variable counting how many set variables are empty
	 */
	default IntVar nbEmpty(String name, SetVar... vars) {
		int lb = (int) Arrays.stream(vars).filter(s -> s.getUB().isEmpty()).count();
		int ub = (int) Arrays.stream(vars).filter(s -> s.getLB().isEmpty()).count();
		IntVar result = ref().intVar(name, lb, ub, true);
		if (!result.isInstantiated()) {
			ref().nbEmpty(vars, result).post();
		}
		return result;
	}

	/**
	 * Creates an integer variable equal to SUM_i_in_indices_(values[i-offset])
	 *
	 * @param name    name of the result variable
	 * @param values
	 * @param offset
	 * @param indices
	 * @return an integer variable equal to SUM_i_in_indices_(values[i-offset])
	 */
	default IntVar sum(String name, int[] values, int offset, SetVar indices) {
		int lb = MathUtils.safeSum(Arrays.stream(indices.getLB().toArray()).map(i -> values[i - offset]));
		int ub = MathUtils.safeSum(Arrays.stream(indices.getUB().toArray()).map(i -> values[i - offset]));
		IntVar result = ref().intVar(name, lb, ub, true);
		if (!result.isInstantiated()) {
			ref().sumElements(indices, values, offset, result).post();
		}
		return result;
	}

	/**
	 * Creates a set variable <i>set</i> = <i>sets</i>[<i>index</i>-<i>offset</i>]
	 *
	 * @param name   name of the result variable
	 * @param index  an integer variable pointing to <i>set</i>'s index into array <i>sets</i>
	 * @param sets   an array of set variables representing possible values for <i>set</i>
	 * @param offset offset index : should be 0 by default
	 *               but generally 1 with MiniZinc API
	 *               which counts from 1 to n instead of counting from 0 to n-1 (Java standard)
	 * @return a set variable equal to <i>sets</i>[<i>index</i>-<i>offset</i>]
	 */
	default SetVar element(String name, IntVar index, SetVar[] sets, int offset) {
		int[] lb = new int[0];
		int[] ub = index.stream()
				.filter(i -> i >= offset && i < sets.length + offset)
				.flatMap(i -> Arrays.stream(sets[i].getUB().toArray())).distinct().toArray();
		SetVar result = ref().setVar(name, lb, ub);
		if (!result.isInstantiated()) {
			ref().element(index, sets, offset, result).post();
		} else if (index.getLB() < offset || index.getUB() > offset + sets.length - 1) {
			ref().member(index, offset, offset + sets.length - 1).post();
		}
		return result;
	}
}
