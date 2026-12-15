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

import java.util.concurrent.Executors;

import org.junit.Test;
import org.moeaframework.Assert;
import org.moeaframework.core.population.Population;
import org.moeaframework.problem.Problem;

public class SynchronizedDistributedProblemTest {
	
	@Test
	public void testSerialExecution() {
		int N = 10;
		TestableSynchronizedProblem synchronizedProblem = new TestableSynchronizedProblem();
		
		try (Problem problem = new DistributedProblem(synchronizedProblem, Executors.newFixedThreadPool(N))) {
			Population population = new Population();
			
			for (int i = 0; i < N; i++) {
				population.add(problem.newSolution());
			}
			
			// verify these are all future solutions
			for (int i = 0; i < N; i++) {
				Assert.assertInstanceOf(FutureSolution.class, population.get(i));
			}
			
			// calls to evaluate are serialized (assertions in evaluate method)
			for (int i = 0; i < N; i++) {
				problem.evaluate(population.get(i));
			}
			
			// futures are still used even when synchronized, should not be updated yet
			for (int i = 0; i < N; i++) {
				TestableFutureSolution solution = (TestableFutureSolution)population.get(i);
				solution.assertNotUpdated();
			}

			// verify reads call update
			for (int i = 0; i < N; i++) {
				TestableFutureSolution solution = (TestableFutureSolution)population.get(i);
				solution.getObjectiveValues();
				solution.assertUpdated();
			}
		}
	}

}
