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

import java.io.IOException;
import java.util.HashSet;
import java.util.Set;

import org.apache.commons.math3.stat.StatUtils;
import org.junit.Test;
import org.moeaframework.Assert;
import org.moeaframework.TestEnvironment;
import org.moeaframework.core.population.NondominatedPopulation;
import org.moeaframework.mock.MockRealProblem;
import org.moeaframework.problem.Problem;

/**
 * The raw values used here were produced using the PISA r-ind.exe program.
 */
public class RIndicatorTest {
	
	@Test
	public void testChebyshev() throws IOException {
		testUtility("./pf/DTLZ2.2D.pf", new RIndicator.ChebyshevUtility(), 0.782451);
	}
	
	@Test
	public void testLinearWeights() throws IOException {
		testUtility("./pf/DTLZ2.2D.pf", new RIndicator.LinearWeightedSumUtility(), 0.750497);
	}
	
	@Test
	public void testGenerateUniformWeights()  {
		double[][] weights = RIndicator.generateUniformWeights(2, 2);
		
		Assert.assertEquals(3, weights.length);
		Assert.assertArrayEquals(new double[] { 0.0, 1.0 }, weights[0], TestEnvironment.HIGH_PRECISION);
		Assert.assertArrayEquals(new double[] { 0.5, 0.5 }, weights[1], TestEnvironment.HIGH_PRECISION);
		Assert.assertArrayEquals(new double[] { 1.0, 0.0 }, weights[2], TestEnvironment.HIGH_PRECISION);
	}
	
	@Test
	public void testGenerateUniformWeightsHandlesManyObjectives()  {
		double[][] weights = RIndicator.generateUniformWeights(3, 16);
		
		Assert.assertEquals(816, weights.length);
		
		// all entries are >= 0 and finite
		for (int i = 0; i < weights.length; i++) {
			Assert.assertEquals(16, weights[i].length);
			
			for (int j = 0; j < weights[i].length; j++) {
				Assert.assertGreaterThanOrEqual(weights[i][j], 0.0);
				Assert.assertTrue(Double.isFinite(weights[i][j]));
			}
		}
		
		// rows sum to 1
		for (int i = 0; i < weights.length; i++) {
			Assert.assertEquals(1.0, StatUtils.sum(weights[i]));
		}
		
		// all vectors are unique
		Set<double[]> uniqueWeights = new HashSet<>();

		for (int i = 0; i < weights.length; i++) {
			uniqueWeights.add(weights[i]);
		}
		
		Assert.assertEquals(816, uniqueWeights.size());
	}
		
	private void testUtility(String resource, RIndicator.UtilityFunction utilityFunction, double expectedUtility)
			throws IOException {
		Problem problem = new MockRealProblem(2);
		NondominatedPopulation referenceSet = NondominatedPopulation.load(resource);
		Normalizer normalizer = new Normalizer(referenceSet);
		
		RIndicator indicator = new RIndicator(problem, 500, referenceSet, normalizer, utilityFunction) {

			@Override
			public double evaluate(NondominatedPopulation approximationSet) {
				throw new UnsupportedOperationException();
			}
			
		};
		
		Assert.assertEquals(expectedUtility, indicator.expectedUtility(referenceSet), 0.000001);
	}

}
