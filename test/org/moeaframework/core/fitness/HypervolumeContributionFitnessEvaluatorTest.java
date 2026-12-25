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

import org.junit.Test;
import org.moeaframework.Assert;
import org.moeaframework.core.attribute.Fitness;
import org.moeaframework.core.population.Population;
import org.moeaframework.mock.MockRealProblem;
import org.moeaframework.core.indicator.DirectionTestUtils;

/**
 * All points are given in minimized form, with the sign flipped for any maximized objective, so every combination of
 * directions must produce the same contributions.
 */
public class HypervolumeContributionFitnessEvaluatorTest {
	
	@Test
	public void testContributions() {
		// normalized to {101,100}, {100.9,100.5}, {100.5,100.6}, {100,101} with the reference point at the origin
		assertContributions(new double[][] { { 0.0, 1.0 }, { 0.1, 0.5 }, { 0.5, 0.4 }, { 1.0, 0.0 } },
				new double[] { 10.0, 0.2, 0.05, 40.0 });
	}
	
	@Test(timeout = 10000)
	public void testObjectiveWithIdenticalValues() {
		// the second objective can not be scaled, so it contributes a constant factor of 101
		assertContributions(new double[][] { { 0.0, 5.0 }, { 0.5, 5.0 }, { 1.0, 5.0 } },
				new double[] { 50.5, 0.0, 0.0 });
	}
	
	@Test(timeout = 10000)
	public void testNonFiniteObjectives() {
		for (double value : new double[] { Double.POSITIVE_INFINITY, Double.NaN }) {
			for (boolean[] maximized : DirectionTestUtils.getDirections(2)) {
				Population population = DirectionTestUtils.createPopulation(
						new double[][] { { 0.0, 1.0 }, { 1.0, 0.0 }, { 0.5, value } }, maximized);

				Assert.assertThrows(IllegalArgumentException.class,
						() -> new HypervolumeContributionFitnessEvaluator(new MockRealProblem(2)).evaluate(population));
			}
		}
	}
	
	private void assertContributions(double[][] points, double[] expected) {
		for (boolean[] maximized : DirectionTestUtils.getDirections(2)) {
			Population population = DirectionTestUtils.createPopulation(points, maximized);
			
			new HypervolumeContributionFitnessEvaluator(new MockRealProblem(2)).evaluate(population);
			
			for (int i = 0; i < points.length; i++) {
				Assert.assertEquals(expected[i], Fitness.getAttribute(population.get(i)), 0.000001);
			}
		}
	}
	

}
