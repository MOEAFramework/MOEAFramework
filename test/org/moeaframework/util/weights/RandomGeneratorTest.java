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
package org.moeaframework.util.weights;

import java.util.List;

import org.junit.Test;
import org.moeaframework.Assert;
import org.moeaframework.TestEnvironment;

public class RandomGeneratorTest extends AbstractWeightGeneratorTest<RandomGenerator> {
	
	@Override
	public RandomGenerator createInstance(int numberOfObjectives) {
		return new RandomGenerator(numberOfObjectives, SAMPLES);
	}
	
	@Override
	public int getExpectedNumberOfSamples(int numberOfObjectives) {
		return SAMPLES;
	}
	
	@Override
	protected void checkBounds(List<double[]> weights, int D) {
		super.checkBounds(weights, D);
		
		// the first D points lie on the boundary
		for (int i = 0; i < Math.min(weights.size(), D); i++) {
			double[] expected = new double[D];
			expected[i] = 1.0;

			Assert.assertArrayEquals(expected, weights.get(i), TestEnvironment.HIGH_PRECISION);
		}
	}
	
	@Test
	public void test1D() {
		test(createInstance(1), 1);
	}
	
	@Test
	public void testSmallSampleSize() {
		RandomGenerator generator = new RandomGenerator(4, 2);
		List<double[]> weights = generator.generate();
		
		Assert.assertEquals(2, generator.size());
		Assert.assertEquals(2, weights.size());
		
		checkBounds(weights, 4);
	}

}
