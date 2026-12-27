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

import org.junit.Test;
import org.moeaframework.Assert;
import org.moeaframework.TestEnvironment;
import org.moeaframework.mock.MockSolution;

public class MinMaxObjectiveComparatorTest {
	
	@Test
	public void testCalculate() {
		double[] weights = new double[] { 1.0, 1.0 };
		
		Assert.assertEquals(1.0, MinMaxObjectiveComparator.calculate(MockSolution.of().withObjectives(0.0, 1.0), weights), TestEnvironment.LOW_PRECISION);
		Assert.assertEquals(1.0, MinMaxObjectiveComparator.calculate(MockSolution.of().withObjectives(1.0, 0.0), weights), TestEnvironment.LOW_PRECISION);
		Assert.assertEquals(0.0, MinMaxObjectiveComparator.calculate(MockSolution.of().withObjectives(-1.0, 0.0), weights), TestEnvironment.LOW_PRECISION);
		Assert.assertEquals(0.0, MinMaxObjectiveComparator.calculate(MockSolution.of().withObjectives(0.0, -1.0), weights), TestEnvironment.LOW_PRECISION);
		Assert.assertEquals(1.0, MinMaxObjectiveComparator.calculate(MockSolution.of().withObjectives(1.0, 1.0), weights), TestEnvironment.LOW_PRECISION);
		Assert.assertEquals(1.0, MinMaxObjectiveComparator.calculate(MockSolution.of().withObjectives(1.0, -1.0), weights), TestEnvironment.LOW_PRECISION);
		Assert.assertEquals(0.0, MinMaxObjectiveComparator.calculate(MockSolution.of().withObjectives(0.0, 0.0), weights), TestEnvironment.LOW_PRECISION);
	}
	
	@Test
	public void testCalculateWithIdealPoint() {
		double[] weights = new double[] { 1.0, 1.0 };
		double[] idealPoint = new double[] { -10.0, -5.0 };
		
		Assert.assertEquals(3.0, MinMaxObjectiveComparator.calculate(MockSolution.of().withObjectives(-7.0, -5.0), weights, idealPoint), TestEnvironment.LOW_PRECISION);
		Assert.assertEquals(0.0, MinMaxObjectiveComparator.calculate(MockSolution.of().withObjectives(-10.0, -5.0), weights, idealPoint), TestEnvironment.LOW_PRECISION);
	}
	
	@Test
	public void testNoWeights() {
		MinMaxObjectiveComparator comparator = new MinMaxObjectiveComparator();
		
		Assert.assertEquals(0,
				comparator.compare(MockSolution.of().withObjectives(0.0, 1.0), MockSolution.of().withObjectives(1.0, 0.0)));
		Assert.assertEquals(1,
				comparator.compare(MockSolution.of().withObjectives(0.0, 1.0), MockSolution.of().withObjectives(0.5, 0.5)));
		Assert.assertEquals(-1,
				comparator.compare(MockSolution.of().withObjectives(0.0, 1.0), MockSolution.of().withObjectives(1.5, 1.0)));
		Assert.assertEquals(0,
				comparator.compare(MockSolution.of().withObjectives(0.0, 1.0), MockSolution.of().withObjectives(1.0, 1.0)));
	}
	
	@Test
	public void testGivenWeights() {
		MinMaxObjectiveComparator comparator = new MinMaxObjectiveComparator(new double[] { 0.5, 0.25 });

		Assert.assertEquals(-1,
				comparator.compare(MockSolution.of().withObjectives(0.0, 1.0), MockSolution.of().withObjectives(1.0, 0.0)));
		Assert.assertEquals(0,
				comparator.compare(MockSolution.of().withObjectives(0.0, 1.0), MockSolution.of().withObjectives(0.5, 0.0)));
		Assert.assertEquals(1,
				comparator.compare(MockSolution.of().withObjectives(0.0, 1.0), MockSolution.of().withObjectives(0.25, 0.0)));
	}

}
