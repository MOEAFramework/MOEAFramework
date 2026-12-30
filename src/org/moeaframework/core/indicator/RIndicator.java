/* Copyright 2009-2027 David Hadka
 *
 * This file is part of the MOEA Framework.
 *
 * The MOEA Framework is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or (at your
 * option) any later version.
 *
 * The MOEA Framework is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU Lesser General Public
 * License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with the MOEA Framework.  If not, see <http://www.gnu.org/licenses/>.
 */
package org.moeaframework.core.indicator;

import java.util.ArrayList;
import java.util.List;

import org.moeaframework.core.Solution;
import org.moeaframework.core.population.NondominatedPopulation;
import org.moeaframework.problem.Problem;
import org.moeaframework.util.validate.Validate;

/**
 * Abstract class for implementing R indicator functions.
 * <p>
 * References:
 * <ol>
 *   <li>Hansen, M. P. and A. Jaszkiewicz (1998).  Evaluating the Quality of Approximations to the Non-dominated Set.
 *       IMM Technical Report IMM-REP-1998-7.
 * </ol>
 */
public abstract class RIndicator extends NormalizedIndicator {

	/**
	 * Interface for defining utility functions.  These utility functions assume the solutions have been normalized.
	 */
	public interface UtilityFunction {

		/**
		 * Computes the utility of the given solution.
		 * 
		 * @param solution the solution
		 * @param weights the weights for the utility calculation
		 * @return the utility of the given solution
		 */
		public double computeUtility(Solution solution, double[] weights);

	}

	/**
	 * Linear-weighted sum utility function.
	 */
	public static class LinearWeightedSumUtility implements UtilityFunction {

		/**
		 * Constructs an instance of the linear-weighted sum utility function.
		 */
		public LinearWeightedSumUtility() {
			super();
		}

		@Override
		public double computeUtility(Solution solution, double[] weights) {
			double sum = 0.0;

			for (int i = 0; i < solution.getNumberOfObjectives(); i++) {
				sum += solution.getObjective(i).applyWeight(weights[i]);
			}

			return 1.0 - sum;
		}

	}

	/**
	 * Chebyshev (also referred to as Chebychev or Tchebycheff) utility function.
	 */
	public static class ChebyshevUtility implements UtilityFunction {

		/**
		 * Constructs an instance of the Chebyshev utility function.
		 */
		public ChebyshevUtility() {
			super();
		}

		@Override
		public double computeUtility(Solution solution, double[] weights) {
			double max = 0.0;

			for (int i = 0; i < solution.getNumberOfObjectives(); i++) {
				max = Math.max(max, solution.getObjective(i).applyWeight(weights[i]));
			}

			return 1.0 - max;
		}

	}

	/**
	 * The utility function used by the R2 calculation.
	 */
	protected UtilityFunction utilityFunction;

	/**
	 * The weights, typically uniformly distributed.
	 */
	protected double[][] weights;

	/**
	 * Constructs a new R indicator using the specified utility function.
	 * 
	 * @param problem the problem
	 * @param subdivisions the number of subdivisions along each objective
	 * @param referenceSet the reference set
	 * @param normalizer the user-provided normalizer, or {@code null} if the default is used
	 * @param utilityFunction the utility function
	 */
	public RIndicator(Problem problem, int subdivisions, NondominatedPopulation referenceSet, Normalizer normalizer,
			UtilityFunction utilityFunction) {
		super(problem, referenceSet, normalizer);
		this.utilityFunction = utilityFunction;

		weights = generateUniformWeights(subdivisions, problem.getNumberOfObjectives());
	}

	/**
	 * Computes the expected utility for the given population.
	 * 
	 * @param population the population
	 * @return the expected utility
	 */
	public double expectedUtility(NondominatedPopulation population) {
		double sum = 0.0;

		for (int i = 0; i < weights.length; i++) {
			double max = Double.NEGATIVE_INFINITY;

			for (Solution solution : population) {
				max = Math.max(max, utilityFunction.computeUtility(solution, weights[i]));
			}

			sum += max;
		}

		return sum / weights.length;
	}

	/**
	 * Generates uniformly-distributed weight vectors over a {@code k}-dimensional unit simplex (also known as the
	 * Das and Dennis method).  Each weight vector has length {@code k} and sums to {@code 1.0}.  The total number of
	 * generated vectors is given by the binomial coefficient {@code C(s + k - 1, k - 1)}.
	 * 
	 * @param s the number of subdivisions along each objective
	 * @param k the number of objectives
	 * @return the uniformly-distributed weights
	 */
	static double[][] generateUniformWeights(int s, int k) {
		Validate.that("s", s).isGreaterThan(0);
		Validate.that("k", k).isGreaterThan(0);

		List<double[]> result = new ArrayList<>();
		appendWeights(result, new double[k], 0, s, s);
		return result.toArray(double[][]::new);
	}

	/**
	 * Recursively populates all valid weight vector combinations by partitioning the remaining subdivision units
	 * across the remaining vector coordinates.
	 *
	 * @param result the accumulator where completed weight vectors are stored
	 * @param weight the working array holding the weight vector currently being constructed
	 * @param coordinate the current index (objective) in the {@code weight} array being assigned
	 * @param remaining the number of subdivision units left to distribute among the remaining coordinates
	 * @param subdivisions the total number of subdivisions used to normalize integer counts into fractional weights
	 */
	private static void appendWeights(List<double[]> result, double[] weight, int coordinate, int remaining,
			int subdivisions) {
		if (coordinate == weight.length - 1) {
			weight[coordinate] = remaining / (double)subdivisions;
			result.add(weight.clone());
			return;
		}

		for (int i = 0; i <= remaining; i++) {
			weight[coordinate] = i / (double)subdivisions;
			appendWeights(result, weight, coordinate + 1, remaining - i, subdivisions);
		}
	}

	/**
	 * Returns the default number of subdivisions for a given problem.  The defaults, for an M objective problem, are:
	 * <ul>
	 *   <li>if M=2, then 500
	 *   <li>if M=3, then 30
	 *   <li>if M=4, then 12
	 *   <li>if M=5, then 8
	 *   <li>else 3
	 * </ul>
	 * 
	 * @param problem the problem
	 * @return the default number of subdivisions for a given problem
	 */
	public static int getDefaultSubdivisions(Problem problem) {
		return switch (problem.getNumberOfObjectives()) {
		case 2 -> 500;
		case 3 -> 30;
		case 4 -> 12;
		case 5 -> 8;
		default -> 3;
		};
	}


}
