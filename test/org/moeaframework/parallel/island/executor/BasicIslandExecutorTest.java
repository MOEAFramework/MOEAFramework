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
package org.moeaframework.parallel.island.executor;

import java.io.IOException;
import java.util.concurrent.Executors;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.moeaframework.Assert;
import org.moeaframework.CallCounter;
import org.moeaframework.algorithm.NSGAII;
import org.moeaframework.algorithm.extension.Extension;
import org.moeaframework.algorithm.extension.Frequency;
import org.moeaframework.core.comparator.ChainedComparator;
import org.moeaframework.core.comparator.CrowdingComparator;
import org.moeaframework.core.comparator.ParetoDominanceComparator;
import org.moeaframework.core.population.NondominatedPopulation;
import org.moeaframework.core.selection.Selection;
import org.moeaframework.core.selection.TournamentSelection;
import org.moeaframework.mock.MockRealProblem;
import org.moeaframework.parallel.island.AbstractIslandModelTest;
import org.moeaframework.parallel.island.Island;
import org.moeaframework.parallel.island.IslandModel;
import org.moeaframework.parallel.island.migration.Migration;
import org.moeaframework.parallel.island.migration.SingleNeighborMigration;
import org.moeaframework.parallel.island.topology.FullyConnectedTopology;
import org.moeaframework.parallel.island.topology.Topology;

public class BasicIslandExecutorTest extends AbstractIslandModelTest {
	
	private IslandModel model;
	
	private CallCounter<Migration> counter;
	
	@Before
	public void setUp() {
		Selection migrationSelection = new TournamentSelection(2,
				new ChainedComparator(
						new ParetoDominanceComparator(),
						new CrowdingComparator()));
		
		Topology topology = new FullyConnectedTopology();
		
		counter = CallCounter.of(new SingleNeighborMigration(1, migrationSelection));
		model = new IslandModel(Frequency.ofEvaluations(1000), counter.getProxy(), topology);
				
		for (int i = 0; i < 2; i++) {
			NSGAII algorithm = new NSGAII(new MockRealProblem(2));
			model.addIsland(new Island(algorithm, algorithm.getPopulation()));
		}
	}
	
	@After
	public void tearDown() {
		model = null;
		counter = null;
	}
	
	@Test
	public void test() throws IOException {
		for (Island island : model.getIslands()) {
			Assert.assertEquals(0 , island.getAlgorithm().getNumberOfEvaluations());
		}
		
		try (BasicIslandExecutor executor = new BasicIslandExecutor(model, Executors.newSingleThreadExecutor())) {
			NondominatedPopulation result = executor.run(100000);
			Assert.assertNotNull(result);
			
			for (Island island : model.getIslands()) {
				Assert.assertNotNull(island.getAlgorithm().getExtension(IslandMigrationExtension.class));
				Assert.assertEquals(50000, island.getAlgorithm().getNumberOfEvaluations());
			}
			
			Assert.assertEquals(100, counter.getTotalCallCount());
			
			// check that the overall result is the combined set of individual results
			NondominatedPopulation expectedResult = new NondominatedPopulation();

			for (Island island : model.getIslands()) {
				expectedResult.addAll(island.getAlgorithm().getResult());
			}
			
			Assert.assertEquals(expectedResult, result);
		}
	}
	
	@Test
	public void testMutlipleRuns() throws IOException {
		for (Island island : model.getIslands()) {
			Assert.assertEquals(0 , island.getAlgorithm().getNumberOfEvaluations());
		}
		
		try (BasicIslandExecutor executor = new BasicIslandExecutor(model, Executors.newSingleThreadExecutor())) {
			NondominatedPopulation result1 = executor.run(50000);
			NondominatedPopulation result2 = executor.run(50000);
			
			Assert.assertNotSame(result1, result2);
			
			for (Island island : model.getIslands()) {
				int count = 0;
				
				for (Extension extension : island.getAlgorithm().getExtensions()) {
					if (extension instanceof IslandMigrationExtension) {
						count++;
					}
				}
				
				Assert.assertEquals(1, count);
				Assert.assertEquals(50000, island.getAlgorithm().getNumberOfEvaluations());
			}
			
			Assert.assertEquals(100, counter.getTotalCallCount());
		}
	}
	

}
