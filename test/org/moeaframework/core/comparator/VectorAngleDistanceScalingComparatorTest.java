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
package org.moeaframework.core.comparator;

import org.junit.Test;
import org.moeaframework.Assert;
import org.moeaframework.core.Solution;
import org.moeaframework.core.objective.Maximize;
import org.moeaframework.mock.MockSolution;
import org.moeaframework.util.Vector;

public class VectorAngleDistanceScalingComparatorTest {
	
	@Test
	public void testCalculateFitness() {
		double[] weights = Vector.normalize(new double[] { 1.0, 1.0 });
		
		Assert.assertEquals(calculate(MockSolution.of().withObjectives(1.0, 1.0), weights),
				calculate(MockSolution.of().withObjectives(1.0, 1.0), weights));
		Assert.assertGreaterThan(calculate(MockSolution.of().withObjectives(1.0, 1.0), weights),
				calculate(MockSolution.of().withObjectives(0.5, 0.5), weights));
		Assert.assertLessThan(calculate(MockSolution.of().withObjectives(1.0, 1.0), weights),
				calculate(MockSolution.of().withObjectives(1.5, 1.5), weights));
		Assert.assertLessThan(calculate(MockSolution.of().withObjectives(1.0, 1.0), weights),
				calculate(MockSolution.of().withObjectives(1.0, 0.0), weights));
		Assert.assertLessThan(calculate(MockSolution.of().withObjectives(0.5, 0.0), weights),
				calculate(MockSolution.of().withObjectives(1.0, 0.0), weights));
		Assert.assertLessThan(calculate(MockSolution.of().withObjectives(0.75, 0.35), weights),
				calculate(MockSolution.of().withObjectives(0.75, 0.25), weights));
	}
	
	@Test
	public void testCalculate() {
		double[] weights = Vector.normalize(new double[] { 1.0, 1.0 });
		
		Assert.assertEquals(0.0, calculate(MockSolution.of().withObjectives(0.0, 0.0), weights));
		Assert.assertEquals(Math.sqrt(2.0) / 1.01, calculate(MockSolution.of().withObjectives(1.0, 1.0), weights));
	}
	
	@Test
	public void testCalculateWithIdealPoint() {
		double[] weights = Vector.normalize(new double[] { 1.0, 1.0 });
		double[] idealPoint = new double[] { -10.0, -5.0 };
		
		// compare translated points with those already at that location
		Assert.assertEquals(calculate(MockSolution.of().withObjectives(1.0, 1.0), weights),
				calculate(MockSolution.of().withObjectives(-9.0, -4.0), weights, idealPoint));
		Assert.assertEquals(calculate(MockSolution.of().withObjectives(1.0, 0.0), weights),
				calculate(MockSolution.of().withObjectives(-9.0, -5.0), weights, idealPoint));
				
	}
	
	@Test
	public void testCalculateWithMaximizedObjectives() {
		double[] weights = Vector.normalize(new double[] { 1.0, 1.0 });
		Solution solution = MockSolution.of().withObjectives(Maximize.value().withValue(9.0),
				Maximize.value().withValue(9.0));
		
		Assert.assertEquals(calculate(MockSolution.of().withObjectives(1.0, 1.0), weights),
				calculate(solution, weights, new double[] { -10.0, -10.0 }));
				
	}
	
	private double calculate(Solution solution, double[] weights) {
		return VectorAngleDistanceScalingComparator.calculate(solution, weights, 100.0);
	}
	
	private double calculate(Solution solution, double[] weights, double[] idealPoint) {
		return VectorAngleDistanceScalingComparator.calculate(solution, weights, 100.0, idealPoint);
	}

}
