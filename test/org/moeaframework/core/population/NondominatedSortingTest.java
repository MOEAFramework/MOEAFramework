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
package org.moeaframework.core.population;

import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.moeaframework.Assert;
import org.moeaframework.TestEnvironment;
import org.moeaframework.core.Solution;
import org.moeaframework.core.attribute.CrowdingDistance;
import org.moeaframework.core.attribute.Rank;
import org.moeaframework.core.objective.Maximize;
import org.moeaframework.core.objective.Minimize;
import org.moeaframework.mock.MockSolution;

public class NondominatedSortingTest {

	protected Population population;
	protected NondominatedSorting sorting;

	@Before
	public void setUp() {
		population = new Population();
		sorting = new NondominatedSorting();
	}

	@After
	public void tearDown() {
		population = null;
		sorting = null;
	}

	@Test
	public void testRankAssignment() {
		Solution solution1 = MockSolution.of().withObjectives(0.0, 0.0);
		Solution solution2 = MockSolution.of().withObjectives(0.5, 0.5);
		Solution solution3 = MockSolution.of().withObjectives(1.0, 1.0);

		population.addAll(List.of(solution1, solution2, solution3));
		sorting.evaluate(population);
		
		assertHasAttributes(population);

		Assert.assertEquals(0, Rank.getAttribute(solution1));
		Assert.assertEquals(1, Rank.getAttribute(solution2));
		Assert.assertEquals(2, Rank.getAttribute(solution3));
	}

	@Test
	public void testCrowdingAssignment() {
		Solution solution1 = MockSolution.of().withObjectives(0.0, 1.0);
		Solution solution2 = MockSolution.of().withObjectives(0.5, 0.5);
		Solution solution3 = MockSolution.of().withObjectives(1.0, 0.0);
		
		population.addAll(List.of(solution1, solution2, solution3));
		sorting.evaluate(population);
		
		assertHasAttributes(population);

		Assert.assertEquals(0, Rank.getAttribute(solution1));
		Assert.assertEquals(0, Rank.getAttribute(solution2));
		Assert.assertEquals(0, Rank.getAttribute(solution3));
		Assert.assertEquals(Double.POSITIVE_INFINITY, CrowdingDistance.getAttribute(solution1), TestEnvironment.HIGH_PRECISION);
		Assert.assertEquals(2.0, CrowdingDistance.getAttribute(solution2), TestEnvironment.HIGH_PRECISION);
		Assert.assertEquals(Double.POSITIVE_INFINITY, CrowdingDistance.getAttribute(solution3), TestEnvironment.HIGH_PRECISION);
	}

	@Test
	public void testCrowdingAssignmentWithMaximizedObjectives() {
		double[][] points = { { 0.0, 1.0 }, { 0.1, 0.8 }, { 0.5, 0.5 }, { 0.9, 0.1 }, { 1.0, 0.0 } };
		double[] expected = { Double.POSITIVE_INFINITY, 1.0, 1.5, 1.0, Double.POSITIVE_INFINITY };
		
		for (boolean[] maximized : new boolean[][] { { true, true }, { true, false }, { false, true } }) {
			population.clear();
			
			for (double[] point : points) {
				Solution solution = new Solution(0, 2);
				
				for (int i = 0; i < 2; i++) {
					solution.setObjective(i, maximized[i] ? new Maximize() : new Minimize());
					solution.setObjectiveValue(i, maximized[i] ? -point[i] : point[i]);
				}
				
				population.add(solution);
			}
			
			List<Solution> original = population.asList();
			sorting.evaluate(population);
			
			for (int i = 0; i < points.length; i++) {
				Assert.assertEquals(expected[i], CrowdingDistance.getAttribute(original.get(i)),
						TestEnvironment.HIGH_PRECISION);
			}
		}
	}

	@Test
	public void testIdenticalSolutions() {
		Solution solution1 = MockSolution.of().withObjectives(0.0, 1.0);
		Solution solution2 = MockSolution.of().withObjectives(0.5, 0.5);
		Solution solution3 = MockSolution.of().withObjectives(0.0, 1.0);

		population.addAll(List.of(solution1, solution2, solution3));
		sorting.evaluate(population);
		
		assertHasAttributes(population);

		Assert.assertEquals(0, Rank.getAttribute(solution1));
		Assert.assertEquals(0, Rank.getAttribute(solution2));
		Assert.assertEquals(0, Rank.getAttribute(solution3));
		
		Assert.assertTrue(Double.isInfinite(CrowdingDistance.getAttribute(solution1)));
		Assert.assertEquals(0.0, CrowdingDistance.getAttribute(solution3), TestEnvironment.HIGH_PRECISION);
	}
	
	@Test
	public void testSingularDimension() {
		Solution solution1 = MockSolution.of().withObjectives(0.0, 0.0, 1.0);
		Solution solution2 = MockSolution.of().withObjectives(0.5, 0.0, 0.5);
		Solution solution3 = MockSolution.of().withObjectives(1.0, 0.0, 0.0);

		population.addAll(List.of(solution1, solution2, solution3));
		sorting.evaluate(population);
		
		assertHasAttributes(population);

		Assert.assertEquals(0, Rank.getAttribute(solution1));
		Assert.assertEquals(0, Rank.getAttribute(solution2));
		Assert.assertEquals(0, Rank.getAttribute(solution3));
		
		Assert.assertTrue(Double.isInfinite(CrowdingDistance.getAttribute(solution1)));
		Assert.assertFalse(Double.isNaN(CrowdingDistance.getAttribute(solution2)));
		Assert.assertTrue(Double.isInfinite(CrowdingDistance.getAttribute(solution3)));
	}
	
	private void assertHasAttributes(Population population) {
		for (Solution solution : population) {
			Assert.assertTrue(solution.hasAttribute(Rank.ATTRIBUTE_NAME));
			Assert.assertTrue(solution.hasAttribute(CrowdingDistance.ATTRIBUTE_NAME));
		}
	}

}
