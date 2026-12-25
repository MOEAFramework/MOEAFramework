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

import org.junit.Test;
import org.moeaframework.Assert;
import org.moeaframework.TestEnvironment;
import org.moeaframework.core.Solution;
import org.moeaframework.core.objective.Maximize;
import org.moeaframework.core.objective.Minimize;
import org.moeaframework.core.population.NondominatedPopulation;
import org.moeaframework.mock.MockRealProblem;
import org.moeaframework.problem.Problem;

/**
 * Tests the non-normalized {@link WFGHypervolume}.  All points are given in minimized form, with the sign flipped for
 * any maximized objective, so every combination of directions must produce the same hypervolume.
 */
public class WFGHypervolumeTest {
	
	private static final double[][] POINTS_2D = { { 0.0, 1.0 }, { 0.25, 0.5 }, { 0.5, 0.25 }, { 1.0, 0.0 } };
	
	private static final double[][] POINTS_3D = { { 0.0, 1.0, 1.0 }, { 1.0, 0.0, 1.0 }, { 1.0, 1.0, 0.0 },
			{ 0.4, 0.4, 0.4 }, { 0.2, 0.6, 0.7 } };
	
	@Test
	public void testReferencePoint2D() {
		assertHypervolume(0.71, POINTS_2D, 1.1);
	}
	
	@Test
	public void testReferencePoint3D() {
		assertHypervolume(0.393, POINTS_3D, 1.1);
	}
	
	@Test
	public void testReferencePointFromReferenceSet() {
		for (boolean[] maximized : directions(2)) {
			NondominatedPopulation population = createPopulation(POINTS_2D, maximized);
			Problem problem = new MockRealProblem(2);
			
			Assert.assertEquals(0.5, new WFGHypervolume(problem, population).evaluate(population),
					TestEnvironment.HIGH_PRECISION);
		}
	}
	
	@Test
	public void testEvaluateDoesNotModifyApproximationSet() {
		for (boolean[] maximized : directions(2)) {
			NondominatedPopulation population = createPopulation(POINTS_2D, maximized);
			NondominatedPopulation original = population.copy();
			
			// this reference point excludes the two extreme points
			double[] referencePoint = createReferencePoint(0.75, maximized);
			
			new WFGHypervolume(new MockRealProblem(2), referencePoint).evaluate(population);
			
			Assert.assertEquals(original.size(), population.size());
			
			for (int i = 0; i < original.size(); i++) {
				Assert.assertArrayEquals(original.get(i).getObjectiveValues(), population.get(i).getObjectiveValues(),
						TestEnvironment.HIGH_PRECISION);
			}
		}
	}
	
	private void assertHypervolume(double expected, double[][] points, double reference) {
		int numberOfObjectives = points[0].length;
		Problem problem = new MockRealProblem(numberOfObjectives);
		
		for (boolean[] maximized : directions(numberOfObjectives)) {
			WFGHypervolume hypervolume = new WFGHypervolume(problem, createReferencePoint(reference, maximized));
			
			Assert.assertEquals(expected, hypervolume.evaluate(createPopulation(points, maximized)),
					TestEnvironment.HIGH_PRECISION);
		}
	}
	
	/**
	 * Returns every combination of minimized and maximized objectives.
	 */
	private boolean[][] directions(int numberOfObjectives) {
		boolean[][] result = new boolean[1 << numberOfObjectives][numberOfObjectives];
		
		for (int i = 0; i < result.length; i++) {
			for (int j = 0; j < numberOfObjectives; j++) {
				result[i][j] = (i & (1 << j)) != 0;
			}
		}
		
		return result;
	}
	
	private double[] createReferencePoint(double value, boolean[] maximized) {
		double[] result = new double[maximized.length];
		
		for (int i = 0; i < maximized.length; i++) {
			result[i] = maximized[i] ? -value : value;
		}
		
		return result;
	}
	
	private NondominatedPopulation createPopulation(double[][] points, boolean[] maximized) {
		NondominatedPopulation result = new NondominatedPopulation();
		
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

}
