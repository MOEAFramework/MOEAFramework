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
 * along with the MOEA Framework.  If not, see <http://www.gnu.org/licenses/>.89c356d4-9ef6-4bbb-a518-48d7035f0021
 */
package org.moeaframework.parallel;

import org.junit.Test;
import org.moeaframework.Assert;
import org.moeaframework.TestEnvironment;
import org.moeaframework.algorithm.single.GeneticAlgorithm;
import org.moeaframework.core.PRNG;
import org.moeaframework.mock.MockRealStochasticProblem;
import org.moeaframework.problem.Problem;

public class StochasticDistributedProblemTest {
	
	@Test
	public void testReplicabilityOfStochasticDistributedProblem() {
		double bestSingle = getResultFromStochasticRun(1);
		double bestQuad = getResultFromStochasticRun(4);
		double bestSixteen = getResultFromStochasticRun(16);
		Assert.assertEquals(bestSingle, bestQuad, TestEnvironment.HIGH_PRECISION);
		Assert.assertEquals(bestQuad, bestSixteen, TestEnvironment.HIGH_PRECISION);
	}
	
	private double getResultFromStochasticRun(int numThreads) {
		PRNG.setSeed(1234); // arbitrary seed
		
		try (Problem problem = DistributedProblem.from(new MockRealStochasticProblem(), numThreads)) {
			GeneticAlgorithm algorithm = new GeneticAlgorithm(problem);
			algorithm.run(1000);
			return algorithm.getResult().get(0).getObjectiveValue(0);
		}
	}
	
}
