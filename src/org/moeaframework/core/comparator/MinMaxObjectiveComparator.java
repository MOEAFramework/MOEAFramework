/* Copyright 2009-2025 David Hadka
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
package org.moeaframework.core.comparator;

import org.moeaframework.core.Solution;
import org.moeaframework.util.Vector;

/**
 * Weighted min-max aggregate function.  By default, all weights are assumed to be equal.
 * 
 * @see MinMaxDominanceComparator
 */
public class MinMaxObjectiveComparator extends AbstractAggregateObjectiveComparator {
		
	/**
	 * Constructs a new comparator using a weighted min-max aggregate function.
	 * 
	 * @param weights the weight vector
	 */
	public MinMaxObjectiveComparator(double... weights) {
		super(weights);
	}
	
	@Override
	public double calculate(Solution solution) {
		return calculate(solution, weights);
	}
	
	/**
	 * Computes the weighted min-max aggregate value of the solution.
	 * <p>
	 * For flexibility, if the provided weights array is shorter than the number of objectives, the last value in the
	 * array is repeated for any remaining objectives.
	 * 
	 * @param solution the solution
	 * @param weights the weight vector
	 * @return the fitness, where smaller values are preferred
	 */
	public static final double calculate(Solution solution, double[] weights) {
		return calculate(solution, weights, Vector.of(weights.length, 0.0));
	}
	
	/**
	 * Computes the weighted min-max aggregate value of the solution, measured relative to the given ideal point.
	 * <p>
	 * For flexibility, if the provided weights or idealPoint arrays are shorter than the number of objectives, the
	 * last value in the array is repeated for any remaining objectives.
	 * 
	 * @param solution the solution
	 * @param weights the weight vector
	 * @param idealPoint the ideal point (canonical) that is translated to the origin
	 * @return the fitness, where smaller values are preferred
	 */
	public static final double calculate(Solution solution, double[] weights, double[] idealPoint) {
		double max = Double.NEGATIVE_INFINITY;

		for (int i = 0; i < solution.getNumberOfObjectives(); i++) {
			double value = solution.getObjective(i).getCanonicalValue() -
					idealPoint[i >= idealPoint.length ? idealPoint.length - 1 : i];
			
			max = Math.max(max, Math.max(weights[i >= weights.length ? weights.length - 1 : i], 0.0001) * value);
		}

		return max;
	}

}
