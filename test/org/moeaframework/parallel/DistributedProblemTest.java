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

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.moeaframework.Assert;
import org.moeaframework.CIRunner;
import org.moeaframework.Retryable;
import org.moeaframework.TestEnvironment;
import org.moeaframework.algorithm.NSGAII;
import org.moeaframework.core.FrameworkException;
import org.moeaframework.core.Solution;
import org.moeaframework.core.population.Population;
import org.moeaframework.core.variable.RealVariable;
import org.moeaframework.problem.Problem;
import org.moeaframework.problem.ProblemException;

@RunWith(CIRunner.class)
@Retryable
public class DistributedProblemTest {

	@Test(timeout = 10000)
	public void testSmallSingleThread() {
		testRun(4, 1);
	}

	@Test(timeout = 10000)
	public void testSmallDualThread() {
		testRun(4, 2);
	}

	@Test(timeout = 10000)
	public void testSmallQuadThread() {
		testRun(4, 4);
	}

	@Test(timeout = 10000)
	public void testLargeHalfThread() {
		testRun(100, 50);
	}

	@Test(timeout = 10000)
	public void testLargeFullThread() {
		testRun(100, 100);
	}

	/**
	 * Tests the blocking functionality of the {@code DistributedProblem} and {@code FutureSolution} classes, ensuring
	 * the methods block when appropriate.
	 * 
	 * @param N the number of solutions to evaluate
	 * @param P the number of processing threads
	 */
	public void testRun(int N, int P) {
		if (N % P != 0) {
			Assert.fail("Test should only be run when N is a multiple of P");
		}
		
		TestableFutureProblem blockingProblem = new TestableFutureProblem(0);
		Set<Long> uniqueIds = new HashSet<>();
				
		try (DistributedProblem problem = DistributedProblem.from(blockingProblem, P)) {
			Population population = new Population();
	
			for (int i = 0; i < N; i++) {
				population.add(problem.newSolution());
			}
			
			// verify these are all future solutions
			for (int i = 0; i < N; i++) {
				Assert.assertInstanceOf(FutureSolution.class, population.get(i));
			}
	
			// submit the tasks to start processing
			for (int i = 0; i < N; i++) {
				problem.evaluate(population.get(i));
			}
			
			// futures are not updated yet
			for (int i = 0; i < N; i++) {
				TestableFutureSolution solution = (TestableFutureSolution)population.get(i);
				solution.assertNotUpdated();
				Assert.assertTrue(uniqueIds.add(solution.getDistributedEvaluationID()));
			}

			// evaluate should not block the test thread if properly distributed
			blockingProblem.releaseOrFailIfBlocked(N);
			
			// futures are not updated yet
			for (int i = 0; i < N; i++) {
				TestableFutureSolution solution = (TestableFutureSolution)population.get(i);
				solution.assertNotUpdated();
			}

			// verify reads call update
			for (int i = 0; i < N; i++) {
				TestableFutureSolution solution = (TestableFutureSolution)population.get(i);
				solution.getVariable(0);
				solution.getObjective(0);
				solution.getConstraint(0);
				solution.assertUpdated();
				Assert.assertTrue(uniqueIds.contains(solution.getDistributedEvaluationID()));
			}
		}
	}
	
	@Test(timeout = 10000)
	public void testEvaluateUnblocksUpdate() {
		TestableFutureProblem testProblem = new TestableFutureProblem(0);

		try (DistributedProblem problem = DistributedProblem.from(testProblem)) {
			TestableFutureSolution solution = new TestableFutureSolution(problem.newSolution());
			problem.evaluate(solution);

			testProblem.releaseOrFailIfBlocked(1);

			solution.update();
			solution.assertUpdated();
		}
	}
	
	@Test(timeout = 10000)
	public void testReadInsideEvaluate() {
		TestableFutureProblem testProblem = new TestableFutureProblem() {

			@Override
			public void evaluate(Solution solution) {
				double x = RealVariable.getReal(solution.getVariable(0));
				solution.getObjective(0).setValue(x);
			}
			
		};
		
		try (Problem distributedProblem = DistributedProblem.from(testProblem)) {
			NSGAII algorithm = new NSGAII(distributedProblem);
			algorithm.run(1000);
			Assert.assertNotEmpty(algorithm.getResult());
		}
	}
	
	@Test(timeout = 10000)
	public void testReadFromThreadsSpawnedInsideEvaluate() {
		TestableFutureProblem testProblem = new TestableFutureProblem() {

			@Override
			public void evaluate(Solution solution) {
				try {
					double x = RealVariable.getReal(solution.getVariable(0));
					
					Thread thread = new Thread(() -> solution.getObjective(0).setValue(x));
					thread.start();
					thread.join();
				} catch (InterruptedException e) {
					Assert.fail("Should not interrupt");
				}
			}
			
		};
		
		try (Problem distributedProblem = DistributedProblem.from(testProblem)) {
			NSGAII algorithm = new NSGAII(distributedProblem);
			algorithm.run(1000);
			Assert.assertNotEmpty(algorithm.getResult());
		}
	}

	@Test(timeout = 10000)
	public void testReevaluateAfterFailure() {
		AtomicInteger calls = new AtomicInteger();
		
		TestableFutureProblem testProblem = new TestableFutureProblem() {

			@Override
			public void evaluate(Solution solution) {
				if (calls.incrementAndGet() == 1) {
					throw new FrameworkException("Error!");
				}
				
				double x = RealVariable.getReal(solution.getVariable(0));
				solution.getObjective(0).setValue(x);
			}
			
		};

		try (DistributedProblem problem = DistributedProblem.from(testProblem)) {
			Solution solution = problem.newSolution();
			RealVariable.setReal(solution.getVariable(0), 0.25);
			
			problem.evaluate(solution);
			Assert.assertThrows(FrameworkException.class, () -> solution.getObjectiveValue(0));
			
			problem.evaluate(solution);
			Assert.assertEquals(0.25, solution.getObjectiveValue(0), TestEnvironment.HIGH_PRECISION);
		}
		
		Assert.assertEquals(2, calls.get());
	}
	
	@Test(timeout = 10000)
	public void testModifyingVariableWaitsForEvaluation() {
		try (DistributedProblem problem = DistributedProblem.from(new TestableFutureProblem(), 2)) {
			Solution solution = problem.newSolution();
			RealVariable.setReal(solution.getVariable(0), 0.25);
			
			problem.evaluate(solution);
			
			RealVariable.setReal(solution.getVariable(0), 0.75);
			Assert.assertEquals(0.75, RealVariable.getReal(solution.getVariable(0)), TestEnvironment.HIGH_PRECISION);
		}
	}
	
	@Test(timeout = 10000)
	public void testCloseInterruptsRunningEvaluations() {
		TestableFutureProblem testProblem = new TestableFutureProblem(0);
		
		try (Problem problem = DistributedProblem.from(testProblem)) {
			TestableFutureSolution solution = new TestableFutureSolution(problem.newSolution());
			RealVariable.setReal(solution.getVariable(0), 0.25);
			
			problem.evaluate(solution);
			
			CompletableFuture<?> blocking = CompletableFuture.runAsync(() -> solution.update());
			
			problem.close();
			
			ExecutionException ex = Assert.assertThrows(ExecutionException.class, () -> blocking.get());
			Assert.assertInstanceOf(CancellationException.class, ex.getCause().getCause());
		}
	}
	
	@Test
	public void testEvaluateAfterClose() {
		TestableFutureProblem testProblem = new TestableFutureProblem();
		DistributedProblem distributedProblem = DistributedProblem.from(testProblem);
		
		distributedProblem.close();

		Assert.assertThrows(ProblemException.class, () -> distributedProblem.evaluate(distributedProblem.newSolution()));
	}

}
