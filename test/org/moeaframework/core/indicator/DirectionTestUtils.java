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
package org.moeaframework.core.indicator;

import org.moeaframework.core.Solution;
import org.moeaframework.core.objective.Maximize;
import org.moeaframework.core.objective.Minimize;
import org.moeaframework.core.population.NondominatedPopulation;
import org.moeaframework.core.population.Population;

public class DirectionTestUtils {
	
	private DirectionTestUtils() {
		super();
	}
	
	public static boolean[][] getDirections(int numberOfObjectives) {
		boolean[][] result = new boolean[1 << numberOfObjectives][numberOfObjectives];
		
		for (int i = 0; i < result.length; i++) {
			for (int j = 0; j < numberOfObjectives; j++) {
				result[i][j] = (i & (1 << j)) != 0;
			}
		}
		
		return result;
	}
	
	public static Population createPopulation(double[][] points, boolean[] maximized) {
		Population result = new Population();
		
		for (double[] point : points) {
			Solution solution = new Solution(0, point.length);
			
			for (int i = 0; i < point.length; i++) {
				solution.setObjective(i, maximized[i] ? new Maximize() : new Minimize());
				solution.setObjectiveValue(i, maximized[i] ? -point[i] : point[i]);
			}
			
			result.add(solution);
		}
		
		return result;
	}
	
	public static NondominatedPopulation createNondominatedPopulation(double[][] points, boolean[] maximized) {
		NondominatedPopulation result = new NondominatedPopulation();
		
		for (Solution solution : createPopulation(points, maximized)) {
			result.add(solution);
		}
		
		return result;
	}
	
}
