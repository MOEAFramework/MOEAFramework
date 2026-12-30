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
package org.moeaframework.algorithm.continuation;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.moeaframework.Assert;
import org.moeaframework.core.population.EpsilonBoxDominanceArchive;
import org.moeaframework.core.population.Population;
import org.moeaframework.mock.MockEpsilonBoxEvolutionaryAlgorithm;
import org.moeaframework.mock.MockSolution;

public class EpsilonProgressContinuationExtensionTest {
	
	protected Population population;
	
	protected EpsilonBoxDominanceArchive archive;
	
	protected MockEpsilonBoxEvolutionaryAlgorithm algorithm;
	
	protected EpsilonProgressContinuationExtension epsilonProgressContinuation;
	
	protected int numberOfRestarts;
		
	@Before
	public void setUp() {
		population = new Population();
		archive = new EpsilonBoxDominanceArchive(0.1);
		algorithm = new MockEpsilonBoxEvolutionaryAlgorithm(population, archive);
		
		epsilonProgressContinuation = new EpsilonProgressContinuationExtension(10, 1000, 0.25, 4, 20);
		epsilonProgressContinuation.addRestartListener(event -> numberOfRestarts++);
		
		algorithm.addExtension(epsilonProgressContinuation);
		numberOfRestarts = 0;
	}
	
	@After
	public void tearDown() {
		population = null;
		archive = null;
		algorithm = null;
		epsilonProgressContinuation = null;
	}
	
	@Test
	public void test() {
		population.add(MockSolution.of().withObjectives(0.0, 1.0));
		population.add(MockSolution.of().withObjectives(0.1, 0.9));
		population.add(MockSolution.of().withObjectives(0.9, 0.1));
		population.add(MockSolution.of().withObjectives(1.0, 0.0));
		
		// add solution, no restart
		Assert.assertTrue(archive.add(MockSolution.of().withObjectives(0.75, 0.25)));
		Assert.assertEquals(RestartType.NONE, epsilonProgressContinuation.check(algorithm));
		
		// no improvement, restart
		Assert.assertEquals(RestartType.HARD, epsilonProgressContinuation.check(algorithm));
		
		// no improvement, restart
		Assert.assertEquals(RestartType.HARD, epsilonProgressContinuation.check(algorithm));
		
		// solution dominated, no improvement, restart
		Assert.assertFalse(archive.add(MockSolution.of().withObjectives(0.75, 0.25)));
		Assert.assertEquals(RestartType.HARD, epsilonProgressContinuation.check(algorithm));
		
		// solution dominates in new epsilon-box, no restart
		Assert.assertTrue(archive.add(MockSolution.of().withObjectives(0.65, 0.15)));
		Assert.assertEquals(RestartType.NONE, epsilonProgressContinuation.check(algorithm));
		
		// solution dominates in current epsilon-box, restart
		Assert.assertTrue(archive.add(MockSolution.of().withObjectives(0.64, 0.14)));
		Assert.assertEquals(RestartType.HARD, epsilonProgressContinuation.check(algorithm));
	}
	
}
