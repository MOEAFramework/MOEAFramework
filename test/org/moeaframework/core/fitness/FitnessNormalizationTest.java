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
package org.moeaframework.core.fitness;

import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.moeaframework.Assert;
import org.moeaframework.TestEnvironment;
import org.moeaframework.core.Solution;
import org.moeaframework.core.objective.Maximize;
import org.moeaframework.core.population.Population;
import org.moeaframework.mock.MockRealProblem;
import org.moeaframework.mock.MockSolution;
import org.moeaframework.problem.Problem;

public class FitnessNormalizationTest {
	
	private Problem problem;
	
	@Before
	public void setUp() {
		problem = new MockRealProblem(2);
	}
	
	@After
	public void tearDown() {
		problem = null;
	}
	
	@Test
	public void testEmpty() {
		Assert.assertTrue(FitnessNormalization.normalize(new Population()).isEmpty());
	}
	
	@Test
	public void testSingleSolution() {
		Population population = new Population();
		population.add(MockSolution.of(problem).withObjectives(3.0, 4.0));
		
		List<Solution> result = FitnessNormalization.normalize(population);
		Assert.assertEquals(1, result.size());
		Assert.assertArrayEquals(new double[] { 0.0, 0.0 }, result.get(0).getObjectiveValues(), TestEnvironment.HIGH_PRECISION);
	}
	
	@Test
	public void testOriginalSolutionsUnchanged() {
		Population population = new Population();
		population.add(MockSolution.of(problem).withObjectives(3.0, 4.0));
		
		FitnessNormalization.normalize(population);
		Assert.assertArrayEquals(new double[] { 3.0, 4.0 }, population.get(0).getObjectiveValues(), TestEnvironment.HIGH_PRECISION);

	}
	
	@Test
	public void testDegenerateDimension() {
		Population population = new Population();
		population.add(MockSolution.of(problem).withObjectives(1.0, 10.0));
		population.add(MockSolution.of(problem).withObjectives(3.0, 10.0));
		population.add(MockSolution.of(problem).withObjectives(5.0, 10.0));
		
		List<Solution> result = FitnessNormalization.normalize(population);
		Assert.assertEquals(3, result.size());
		Assert.assertArrayEquals(new double[] { 0.0, 0.0 }, result.get(0).getObjectiveValues(), TestEnvironment.HIGH_PRECISION);
		Assert.assertArrayEquals(new double[] { 0.5, 0.0 }, result.get(1).getObjectiveValues(), TestEnvironment.HIGH_PRECISION);
		Assert.assertArrayEquals(new double[] { 1.0, 0.0 }, result.get(2).getObjectiveValues(), TestEnvironment.HIGH_PRECISION);
	}
	
	@Test
	public void testKeepInfeasibleSolutions() {
		Population population = new Population();
		population.add(MockSolution.of().withObjectives(0.0, 1.0));
		population.add(MockSolution.of().withObjectives(1.0, 0.0).withConstraintViolation());
		
		Assert.assertEquals(2, FitnessNormalization.normalize(population).size());
	}
	
	@Test
	public void testMaximizedObjectivesAreNegated() {
		Population population = new Population();
		population.add(MockSolution.of(problem).withObjectives(Maximize.value().withValue(1.0), Maximize.value().withValue(2.0)));
		population.add(MockSolution.of(problem).withObjectives(Maximize.value().withValue(5.0), Maximize.value().withValue(4.0)));
		
		List<Solution> result = FitnessNormalization.normalize(population);
		Assert.assertArrayEquals(new double[] { 1.0, 1.0 }, result.get(0).getObjectiveValues(), TestEnvironment.HIGH_PRECISION);
		Assert.assertArrayEquals(new double[] { 0.0, 0.0 }, result.get(1).getObjectiveValues(), TestEnvironment.HIGH_PRECISION);
	}
	
}
