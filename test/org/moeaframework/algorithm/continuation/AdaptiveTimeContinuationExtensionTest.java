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

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.moeaframework.Assert;
import org.moeaframework.core.Solution;
import org.moeaframework.core.population.EpsilonBoxDominanceArchive;
import org.moeaframework.core.population.Population;
import org.moeaframework.mock.MockEpsilonBoxEvolutionaryAlgorithm;
import org.moeaframework.mock.MockSolution;

public class AdaptiveTimeContinuationExtensionTest {

	protected Population population;
	
	protected EpsilonBoxDominanceArchive archive;
	
	protected MockEpsilonBoxEvolutionaryAlgorithm algorithm;
	
	protected AdaptiveTimeContinuationExtension adaptiveTimeContinuation;
	
	protected int numberOfRestarts;
	
	@Before
	public void setUp() {
		population = new Population();
		archive = new EpsilonBoxDominanceArchive(0.01);
		algorithm = new MockEpsilonBoxEvolutionaryAlgorithm(population, archive);
		
		adaptiveTimeContinuation = new AdaptiveTimeContinuationExtension(10, 100, 0.25, 4, 20);
		adaptiveTimeContinuation.addRestartListener(event -> numberOfRestarts++);
		
		algorithm.addExtension(adaptiveTimeContinuation);
		numberOfRestarts = 0;
	}
	
	@After
	public void tearDown() {
		population = null;
		archive = null;
		algorithm = null;
		adaptiveTimeContinuation = null;
	}
	
	@Test
	public void testRestart() {
		Solution s1 = MockSolution.of().withObjectives(1.0, 0.0);
		Solution s2 = MockSolution.of().withObjectives(0.0, 1.0);
		Solution s3 = MockSolution.of().withObjectives(0.5, 0.5);
		
		population.add(s3);
		archive.addAll(List.of(s1, s2));
		
		adaptiveTimeContinuation.restart(algorithm, RestartType.HARD);
		
		Assert.assertEquals(8, population.size());
		Assert.assertContains(population, s1);
		Assert.assertContains(population, s2);
		Assert.assertNotContains(population, s3);
	}
	
	@Test
	public void testRestartWithEmptyArchive() {
		adaptiveTimeContinuation.restart(algorithm, RestartType.HARD);
		Assert.assertEquals(4, population.size());
	}
	
	@Test
	public void testRestartAtMaxPopulationSize() {
		archive.add(MockSolution.of().withObjectives(0.0, 1.0));
		archive.add(MockSolution.of().withObjectives(0.1, 0.9));
		archive.add(MockSolution.of().withObjectives(0.2, 0.8));
		archive.add(MockSolution.of().withObjectives(0.8, 0.2));
		archive.add(MockSolution.of().withObjectives(0.9, 0.1));
		archive.add(MockSolution.of().withObjectives(1.0, 0.0));

		adaptiveTimeContinuation.restart(algorithm, RestartType.HARD);
		
		Assert.assertEquals(20, population.size());
	}
	
	@Test
	public void testRestartTriggeredAtMaxWindowSize() {
		population.add(MockSolution.of().withObjectives(0.0, 1.0));
		population.add(MockSolution.of().withObjectives(0.5, 0.5));
		population.add(MockSolution.of().withObjectives(1.0, 0.0));
		archive.add(MockSolution.of().withObjectives(0.0, 1.0));
		
		for (int i = 0; i < 50; i++) {
			algorithm.step();
		}
		
		Assert.assertEquals(0, numberOfRestarts);
		Assert.assertEquals(3, population.size());
		
		for (int i = 0; i < 50; i++) {
			algorithm.step();
		}
		
		Assert.assertEquals(1, numberOfRestarts);
		Assert.assertEquals(4, population.size());
	}

	@Test
	public void testSaveAndLoadState() throws IOException, ClassNotFoundException {
		ByteArrayOutputStream output = new ByteArrayOutputStream();
		
		try (ObjectOutputStream stream = new ObjectOutputStream(output)) {
			adaptiveTimeContinuation.saveState(stream);
		}
		
		AdaptiveTimeContinuationExtension loaded = new AdaptiveTimeContinuationExtension();
		
		try (ObjectInputStream stream = new ObjectInputStream(new ByteArrayInputStream(output.toByteArray()))) {
			loaded.loadState(stream);
		}

		Assert.assertEquals(10, loaded.getWindowSize());
		Assert.assertEquals(100, loaded.getMaxWindowSize());
		Assert.assertEquals(0.25, loaded.getInjectionRate());
		Assert.assertEquals(4, loaded.getMinimumPopulationSize());
		Assert.assertEquals(20, loaded.getMaximumPopulationSize());
	}
	
}
