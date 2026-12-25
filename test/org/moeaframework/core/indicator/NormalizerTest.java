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
package org.moeaframework.core.indicator;

import org.junit.Test;
import org.moeaframework.Assert;
import org.moeaframework.core.Settings;
import org.moeaframework.core.objective.Maximize;
import org.moeaframework.core.objective.Minimize;
import org.moeaframework.core.objective.Objective;
import org.moeaframework.core.population.NondominatedPopulation;
import org.moeaframework.mock.MockSolution;

public class NormalizerTest {
	
	@Test
	public void testNormalizeDoesNotAffectOriginal() {
		NondominatedPopulation population = new NondominatedPopulation();
		population.add(MockSolution.of().withObjectives(0.0, 1.0));
		population.add(MockSolution.of().withObjectives(1.0, 0.0));
		
		Normalizer normalizer = new Normalizer(population);
		NondominatedPopulation result = normalizer.normalize(population);
		
		Assert.assertNotSame(population, result);
		Assert.assertNotContains(population, result.get(0));
		Assert.assertNotContains(population, result.get(1));
	}
	
	@Test
	public void testNoChangeIfAlreadyNormalized() {
		NondominatedPopulation population = new NondominatedPopulation();
		population.add(MockSolution.of().withObjectives(0.0, 1.0));
		population.add(MockSolution.of().withObjectives(1.0, 0.0));
		
		Normalizer normalizer = new Normalizer(population);
		
		Assert.assertEquals(population, normalizer.normalize(population));
	}
	
	@Test
	public void testBoundsFromPopulation() {
		NondominatedPopulation population = new NondominatedPopulation();
		population.add(MockSolution.of().withObjectives(0.0, 0.1));
		population.add(MockSolution.of().withObjectives(10.0, -0.1));
		population.add(MockSolution.of().withObjectives(5.0, 0.0));
		
		Normalizer normalizer = new Normalizer(population);
		
		NondominatedPopulation expected = new NondominatedPopulation();
		expected.add(MockSolution.of().withObjectives(0.0, 1.0));
		expected.add(MockSolution.of().withObjectives(1.0, 0.0));
		expected.add(MockSolution.of().withObjectives(0.5, 0.5));
		
		Assert.assertEquals(expected, normalizer.normalize(population));
	}
	
	@Test
	public void testBoundsFromReferencePoint() {
		NondominatedPopulation population = new NondominatedPopulation();
		population.add(MockSolution.of().withObjectives(0.0, 0.1));
		population.add(MockSolution.of().withObjectives(10.0, -0.1));
		population.add(MockSolution.of().withObjectives(5.0, 0.0));
		
		Normalizer normalizer = new Normalizer(population, new double[] { 20.0, 0.2 });
		
		NondominatedPopulation expected = new NondominatedPopulation();
		expected.add(MockSolution.of().withObjectives(0.0, 0.6666666));
		expected.add(MockSolution.of().withObjectives(0.5, 0.0));
		expected.add(MockSolution.of().withObjectives(0.25, 0.3333333));
		
		Assert.assertEquals(expected, normalizer.normalize(population));
	}
	
	@Test
	public void testBoundsFromIdealAndReferencePoint() {
		NondominatedPopulation population = new NondominatedPopulation();
		population.add(MockSolution.of().withObjectives(0.0, 0.1));
		population.add(MockSolution.of().withObjectives(10.0, -0.1));
		population.add(MockSolution.of().withObjectives(5.0, 0.0));
		
		Normalizer normalizer = new Normalizer(new double[] { 0.0, -0.2 }, new double[] { 20.0, 0.2 });
		
		NondominatedPopulation expected = new NondominatedPopulation();
		expected.add(MockSolution.of().withObjectives(0.0, 0.75));
		expected.add(MockSolution.of().withObjectives(0.5, 0.25));
		expected.add(MockSolution.of().withObjectives(0.25, 0.5));
		
		Assert.assertEquals(expected, normalizer.normalize(population));
	}
	
	@Test
	public void testBoundsFromReferencePointWithMaximizedObjectives() {
		// mirrors testBoundsFromReferencePoint, so the normalized values must be identical
		NondominatedPopulation population = new NondominatedPopulation();
		population.add(MockSolution.of().withObjectives(maximize(0.0), maximize(-0.1)));
		population.add(MockSolution.of().withObjectives(maximize(-10.0), maximize(0.1)));
		population.add(MockSolution.of().withObjectives(maximize(-5.0), maximize(0.0)));
		
		Normalizer normalizer = new Normalizer(population, new double[] { -20.0, -0.2 });
		
		NondominatedPopulation expected = new NondominatedPopulation();
		expected.add(MockSolution.of().withObjectives(0.0, 0.6666666));
		expected.add(MockSolution.of().withObjectives(0.5, 0.0));
		expected.add(MockSolution.of().withObjectives(0.25, 0.3333333));
		
		Assert.assertEquals(expected, normalizer.normalize(population));
	}
	
	@Test
	public void testDeltaWithMaximizedObjectives() {
		NondominatedPopulation population = new NondominatedPopulation();
		population.add(MockSolution.of().withObjectives(maximize(0.0), maximize(10.0)));
		population.add(MockSolution.of().withObjectives(maximize(10.0), maximize(0.0)));
		
		Normalizer normalizer = new Normalizer(population, 0.25);
		
		// the best value maps to 0.0, and the worst value sits inside the reference point by delta
		NondominatedPopulation expected = new NondominatedPopulation();
		expected.add(MockSolution.of().withObjectives(0.8, 0.0));
		expected.add(MockSolution.of().withObjectives(0.0, 0.8));
		
		Assert.assertEquals(expected, normalizer.normalize(population));
	}
	
	@Test
	public void testDeltaAndReferencePointWithMixedObjectives() {
		NondominatedPopulation population = new NondominatedPopulation();
		population.add(MockSolution.of().withObjectives(minimize(0.0), maximize(0.0)));
		population.add(MockSolution.of().withObjectives(minimize(10.0), maximize(10.0)));
		
		NondominatedPopulation expected = new NondominatedPopulation();
		expected.add(MockSolution.of().withObjectives(0.0, 0.8));
		expected.add(MockSolution.of().withObjectives(0.8, 0.0));
		
		Assert.assertEquals(expected, new Normalizer(population, 0.25).normalize(population));
		Assert.assertEquals(expected, new Normalizer(population, new double[] { 12.5, -2.5 }).normalize(population));
	}
	
	@Test
	public void testInfeasibleSolutions() {
		NondominatedPopulation population = new NondominatedPopulation();
		population.add(MockSolution.of().withObjectives(0.0, 1.0));
		population.add(MockSolution.of().withObjectives(0.5, 0.5).withConstraintViolation());
		population.add(MockSolution.of().withObjectives(1.0, 0.0));
		
		Normalizer normalizer = Normalizer.of(new double[] { 0.0, 0.0 }, new double[] { 1.0, 1.0 });
		
		NondominatedPopulation expected = new NondominatedPopulation();
		expected.add(MockSolution.of().withObjectives(0.0, 1.0));
		expected.add(MockSolution.of().withObjectives(1.0, 0.0));
		
		Assert.assertEquals(expected, normalizer.normalize(population));
	}
	
	@Test
	public void testNullNormalizer() {
		NondominatedPopulation population = new NondominatedPopulation();
		population.add(MockSolution.of().withObjectives(0.0, 0.0));
		population.add(MockSolution.of().withObjectives(10.0, -10.0));
		population.add(MockSolution.of().withObjectives(5.0, 0.0));
		
		Normalizer normalizer = Normalizer.none();
		
		Assert.assertEquals(population, normalizer.normalize(population));
	}
	
	@Test(expected=IllegalArgumentException.class)
	public void testConstructorEmptyReferenceSet() {
		new Normalizer(new NondominatedPopulation());
	}
	
	@Test(expected=IllegalArgumentException.class)
	public void testConstructorSingleSolutionInReferenceSet() {
		NondominatedPopulation population = new NondominatedPopulation();
		population.add(MockSolution.of().withObjectives(0.0, 1.0));
		
		new Normalizer(population);
	}
	
	@Test(expected=IllegalArgumentException.class)
	public void testConstructorDegenerateReferenceSet() {
		NondominatedPopulation population = new NondominatedPopulation();
		population.add(MockSolution.of().withObjectives(1.0, 1.0));
		population.add(MockSolution.of().withObjectives(0.0, 1.0 + Settings.EPS/2.0));
		
		new Normalizer(population);
	}

	private static Objective minimize(double value) {
		return Minimize.value().withValue(value);
	}
	
	private static Objective maximize(double value) {
		return Maximize.value().withValue(value);
	}

}
