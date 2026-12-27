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
package org.moeaframework.core.fitness;

import java.util.ArrayList;
import java.util.List;

import org.moeaframework.core.Solution;
import org.moeaframework.core.population.Population;

/**
 * Normalizes a population for use in fitness calculations.
 * <p>
 * This differs from {@link org.moeaframework.core.indicator.Normalizer} in a few ways:
 * <ol>
 *   <li>Fitness evaluators can be applied to subsets of the population.
 *   <li>All solutions are kept, including those violating constraints.
 *   <li>Works on degenerate populations with fewer than 2 solutions.
 * </ol>
 */
class FitnessNormalization {

	private FitnessNormalization() {
		super();
	}
	
	/**
	 * Normalizes all solutions in the population, returning copies with the normalized objective values.
	 * 
	 * @param population the population
	 * @return the normalized solutions, in the same order as the original population
	 */
	public static List<Solution> normalize(Population population) {
		List<Solution> result = new ArrayList<>(population.size());
		
		if (population.isEmpty()) {
			return result;
		}
		
		double[] minimum = population.getLowerBounds();
		double[] maximum = population.getUpperBounds();
		
		for (Solution solution : population) {
			Solution normalized = solution.copy();
			
			for (int i = 0; i < solution.getNumberOfObjectives(); i++) {
				normalized.setObjective(i, solution.getObjective(i).normalize(minimum[i], maximum[i]));
			}
			
			result.add(normalized);
		}
		
		return result;
	}

}
