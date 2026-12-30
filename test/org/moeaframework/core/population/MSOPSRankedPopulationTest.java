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
package org.moeaframework.core.population;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.Test;
import org.moeaframework.Assert;
import org.moeaframework.TestEnvironment;
import org.moeaframework.core.Solution;
import org.moeaframework.core.attribute.Rank;
import org.moeaframework.core.objective.Maximize;
import org.moeaframework.mock.MockSolution;
import org.moeaframework.util.Vector;

public class MSOPSRankedPopulationTest {
	
	private final List<double[]> points = List.of(
			new double[] { 0.0, 1.0 },
			new double[] { 0.2, 0.7 },
			new double[] { 0.5, 0.5 }, // balanced solution
			new double[] { 0.8, 0.2 },
			new double[] { 1.0, 0.0 },
			new double[] { 1.0, 1.0 }); // dominated solution
	
	private final List<double[]> weights = List.of(
			new double[] { 1.0, 0.0 },
			new double[] { Math.sqrt(0.5), Math.sqrt(0.5) },
			new double[] { 0.0, 1.0 });
	
	private MSOPSRankedPopulation createPopulation() {
		return createPopulation(new double[] { 0.0, 0.0 });
	}
	
	private MSOPSRankedPopulation createPopulation(double[] offset) {
		MSOPSRankedPopulation population = new MSOPSRankedPopulation(weights);
		
		for (double[] point : points) {
			population.add(MockSolution.of().withObjectives(Vector.add(point, offset)));
		}
		
		population.update();
		
		return population;
	}
	
	@Test
	public void testNumberOfWeights() {
		Assert.assertEquals(3, createPopulation().getNumberOfWeights());
	}
	
	@Test
	public void testScores() {
		MSOPSRankedPopulation population = createPopulation();
		
		// min-max scores use the weights, with a minimum of 0.0001
		Assert.assertEquals(0.2, population.scores[1][0], TestEnvironment.HIGH_PRECISION);
		Assert.assertEquals(0.7, population.scores[1][2], TestEnvironment.HIGH_PRECISION);
		Assert.assertEquals(0.0001, population.scores[4][2], TestEnvironment.HIGH_PRECISION);
		Assert.assertEquals(1.0, population.scores[5][0], TestEnvironment.HIGH_PRECISION);

		// VADS scores are smallest for solutions aligned with the weight vector
		Assert.assertLessThan(population.scores[2][4], population.scores[1][4]);
		Assert.assertLessThan(population.scores[2][4], population.scores[3][4]);
	}
	
	@Test
	public void testScoresAreRelativeToIdealPoint() {
		MSOPSRankedPopulation population = createPopulation();
		MSOPSRankedPopulation shifted = createPopulation(new double[] { -10.0, -10.0 });
		
		for (int i = 0; i < points.size(); i++) {
			Assert.assertArrayEquals(population.scores[i], shifted.scores[i], TestEnvironment.HIGH_PRECISION);
			Assert.assertArrayEquals(population.ranks[i], shifted.ranks[i]);
		}
	}
	
	@Test
	public void testScoresWithMaximizedObjectives() {
		MSOPSRankedPopulation minimized = createPopulation();
		MSOPSRankedPopulation maximized = new MSOPSRankedPopulation(weights);
		
		for (double[] point : points) {
			maximized.add(MockSolution.of().withObjectives(
					Maximize.value().withValue(10.0 - point[0]),
					Maximize.value().withValue(10.0 - point[1])));
		}
		
		maximized.update();
		
		for (int i = 0; i < points.size(); i++) {
			Assert.assertArrayEquals(minimized.scores[i], maximized.scores[i], TestEnvironment.HIGH_PRECISION);
			Assert.assertArrayEquals(minimized.ranks[i], maximized.ranks[i]);
			Assert.assertEquals(Rank.getAttribute(minimized.get(i)), Rank.getAttribute(maximized.get(i)));
		}
	}
	
	@Test
	public void testSolutionAtIdealPoint() {
		MSOPSRankedPopulation population = createPopulation();
		
		Solution ideal = MockSolution.of().withObjectives(0.0, 0.0);
		population.add(ideal);
		population.update();
		
		int index = population.indexOf(ideal);
		
		Assert.assertArrayEquals(Vector.of(2 * weights.size(), 0.0), population.scores[index], TestEnvironment.HIGH_PRECISION);
		Assert.assertEquals(0, Rank.getAttribute(ideal));
	}
	
	@Test
	public void testRanks() {
		MSOPSRankedPopulation population = createPopulation();
		Set<Integer> ranks = new HashSet<>();
		
		for (Solution solution : population) {
			ranks.add(Rank.getAttribute(solution));
		}
		
		Assert.assertEquals(points.size(), ranks.size());
		Assert.assertEquals(0, Collections.min(ranks));
		Assert.assertEquals(points.size() - 1, Collections.max(ranks));
		
		// balanced solution is best
		Assert.assertEquals(0, Rank.getAttribute(population.get(2)));
		
		// dominated solution is worst
		Assert.assertEquals(points.size() - 1, Rank.getAttribute(population.get(5)));
	}
	
	@Test
	public void testUpdateOnModification() {
		MSOPSRankedPopulation population = createPopulation();
		
		Assert.assertEquals(0, Rank.getAttribute(population.get(2)));
		Assert.assertEquals(points.size() - 1, Rank.getAttribute(population.get(5)));
		
		Solution dominating = MockSolution.of().withObjectives(0.0, 0.0);
		population.add(dominating);
		population.get(0); // trigger update
		
		Assert.assertEquals(0, Rank.getAttribute(dominating));
		Assert.assertEquals(points.size(), Rank.getAttribute(population.get(5)));
		
		population.remove(dominating);
		population.get(0); // trigger update
		
		Assert.assertEquals(0, Rank.getAttribute(population.get(2)));
		Assert.assertEquals(points.size() - 1, Rank.getAttribute(population.get(5)));
	}
	
	@Test
	public void testTruncate() {
		MSOPSRankedPopulation population = createPopulation();
		Solution balanced = population.get(2);
		Solution dominated = population.get(5);
		
		population.truncate(3);
		
		Assert.assertEquals(3, population.size());
		Assert.assertTrue(population.contains(balanced));
		Assert.assertFalse(population.contains(dominated));
	}
	
	@Test
	public void testFindNearest() {
		MSOPSRankedPopulation population = createPopulation();
		Solution solution = population.get(2);
		
		Population nearest = population.findNearest(2, 3);
		
		Assert.assertSame(solution, nearest.get(0));
		Assert.assertBetween(3, 4, nearest.size());
		Assert.assertEquals(nearest.size(), new HashSet<>(nearest.asList()).size());
	}
	
	@Test
	public void testCopy() {
		MSOPSRankedPopulation population = createPopulation();
		MSOPSRankedPopulation copy = population.copy();
		
		Assert.assertNotSame(population, copy);
		Assert.assertEquals(population, copy);
		Assert.assertEquals(population.getNumberOfWeights(), copy.getNumberOfWeights());
		
		for (int i = 0; i < population.size(); i++) {
			Assert.assertNotSame(population.get(i), copy.get(i));
			Assert.assertEquals(Rank.getAttribute(population.get(i)), Rank.getAttribute(copy.get(i)));
		}
	}
	
	@Test
	public void testSaveAndLoadState() throws IOException, ClassNotFoundException {
		MSOPSRankedPopulation population = new MSOPSRankedPopulation(weights);
		
		// construct real solutions that are serializable
		for (double[] point : points) {
			Solution solution = new Solution(0, 2);
			solution.setObjectiveValues(point);
			population.add(solution);
		}
		
		population.update();
		
		// save the population
		ByteArrayOutputStream output = new ByteArrayOutputStream();
		
		try (ObjectOutputStream stream = new ObjectOutputStream(output)) {
			population.saveState(stream);
		}
		
		// create a new population and load the state
		MSOPSRankedPopulation loaded = new MSOPSRankedPopulation(List.of(new double[] { 1.0, 0.0 }));
		
		try (ObjectInputStream stream = new ObjectInputStream(new ByteArrayInputStream(output.toByteArray()))) {
			loaded.loadState(stream);
		}

		Assert.assertEquals(population.size(), loaded.size());
		Assert.assertEquals(population.getNumberOfWeights(), loaded.getNumberOfWeights());
		
		for (int i = 0; i < population.size(); i++) {
			Assert.assertArrayEquals(population.scores[i], loaded.scores[i], TestEnvironment.HIGH_PRECISION);
			Assert.assertArrayEquals(population.ranks[i], loaded.ranks[i]);
		}
	}
	
	@Test
	public void testInfeasibleSolutionsAreRankedWorst() {
		MSOPSRankedPopulation population = new MSOPSRankedPopulation(weights);

		for (double[] point : points) {
			population.add(MockSolution.of().withObjectives(point));
		}
		
		Solution infeasible = MockSolution.of().withObjectives(-0.5, -0.5).withConstraintViolation();
		population.add(infeasible);
		population.update();
		
		for (Solution solution : population) {
			if (solution == infeasible) {
				Assert.assertEquals(points.size(), Rank.getAttribute(infeasible));
			} else {
				Assert.assertLessThan(Rank.getAttribute(solution), Rank.getAttribute(infeasible));
			}
		}
	}

}
