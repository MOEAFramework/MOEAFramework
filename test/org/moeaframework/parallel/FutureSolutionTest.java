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
package org.moeaframework.parallel;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;

import org.apache.commons.lang3.SerializationUtils;
import org.junit.Before;
import org.junit.Test;
import org.moeaframework.Assert;
import org.moeaframework.core.FrameworkException;
import org.moeaframework.core.Solution;
import org.moeaframework.core.variable.RealVariable;

public class FutureSolutionTest {

	private TestableFutureProblem testProblem;
	private TestableFutureSolution unevaluatedSolution;
	private Solution evaluatedSolution;

	@Before
	public void setUp() {
		testProblem = new TestableFutureProblem();

		unevaluatedSolution = testProblem.newSolution();
		unevaluatedSolution.randomize();

		evaluatedSolution = unevaluatedSolution.copy();
		testProblem.evaluate(evaluatedSolution);
	}

	@Test(timeout = 10000)
	public void testUpdate() {
		TestableFutureSolution solution = new TestableFutureSolution(unevaluatedSolution);

		CompletableFuture<Solution> future = new CompletableFuture<>();
		solution.setFuture(future);
		future.complete(evaluatedSolution);

		solution.update();

		solution.assertEquals(evaluatedSolution);
		solution.assertUpdated();
	}

	@Test(timeout = 30000)
	public void testBlockingBehavior() throws InterruptedException, ExecutionException, TimeoutException {
		assertBlocksUntilUpdate((solution) -> solution.copy());
		assertBlocksUntilUpdate((solution) -> solution.getVariable(0));
		assertBlocksUntilUpdate((solution) -> solution.setVariable(0, new RealVariable(0.0, 1.0)));
		assertBlocksUntilUpdate((solution) -> solution.getObjective(0));
		assertBlocksUntilUpdate((solution) -> solution.getObjectiveValue(0));
		assertBlocksUntilUpdate((solution) -> solution.getObjectiveValues());
		assertBlocksUntilUpdate((solution) -> solution.getConstraint(0));
		assertBlocksUntilUpdate((solution) -> solution.getConstraintValue(0));
		assertBlocksUntilUpdate((solution) -> solution.getConstraintValues());
		assertBlocksUntilUpdate((solution) -> solution.violatesConstraints());
		assertBlocksUntilUpdate((solution) -> solution.getAttribute("foo"));
		assertBlocksUntilUpdate((solution) -> solution.hasAttribute("foo"));
		assertBlocksUntilUpdate((solution) -> solution.getAttributes());
		assertBlocksUntilUpdate((solution) -> SerializationUtils.clone(solution));
		
		assertNonBlocking((solution) -> solution.setObjectiveValue(0, 1.0));
		assertNonBlocking((solution) -> solution.setObjectiveValues(new double[] { 1.0 }));
		assertNonBlocking((solution) -> solution.setConstraintValue(0, 1.0));
		assertNonBlocking((solution) -> solution.setConstraintValues(new double[] { 1.0, 2.0, 3.0 }));
		assertNonBlocking((solution) -> solution.setAttribute("foo", "bar"));
		assertNonBlocking((solution) -> solution.removeAttribute("foo"));
		assertNonBlocking((solution) -> solution.clearAttributes());
	}
	
	private void assertNonBlocking(Consumer<FutureSolution> action) throws InterruptedException, ExecutionException, TimeoutException {
		TestableFutureSolution solution = new TestableFutureSolution(unevaluatedSolution);

		CompletableFuture<Solution> future = new CompletableFuture<>();
		solution.setFuture(future);

		CompletableFuture<?> nonblocking = CompletableFuture.runAsync(() -> action.accept(solution));
		nonblocking.get(500, TimeUnit.MILLISECONDS);
		
		solution.assertNotUpdated();
	}
	
	private void assertBlocksUntilUpdate(Consumer<FutureSolution> action) throws InterruptedException, ExecutionException, TimeoutException {
		TestableFutureSolution solution = new TestableFutureSolution(unevaluatedSolution);

		CompletableFuture<Solution> future = new CompletableFuture<>();
		solution.setFuture(future);

		CompletableFuture<?> blocking = CompletableFuture.runAsync(() -> action.accept(solution));
		Assert.assertThrows(TimeoutException.class, () -> blocking.get(500, TimeUnit.MILLISECONDS));
		
		solution.assertNotUpdated();
		
		future.complete(evaluatedSolution);
		
		CompletableFuture<?> nonblocking = CompletableFuture.runAsync(() -> action.accept(solution));
		nonblocking.get(500, TimeUnit.MILLISECONDS);
		
		solution.assertUpdated();
	}

	@Test(timeout = 10000)
	public void testExceptionIsRethrownOnUpdate() {
		TestableFutureSolution solution = new TestableFutureSolution(unevaluatedSolution);
		solution.setFuture(CompletableFuture.failedFuture(new FrameworkException("Error!")));
		
		Assert.assertThrows(FrameworkException.class, () -> solution.update());
		Assert.assertThrows(FrameworkException.class, () -> solution.getVariable(0));
		Assert.assertThrows(FrameworkException.class, () -> solution.getObjective(0));
		Assert.assertThrows(FrameworkException.class, () -> solution.getConstraint(0));
		Assert.assertThrows(FrameworkException.class, () -> solution.getAttribute("foo"));
	}

	@Test(timeout = 10000)
	public void testUpdateCopiesModifiedVariables() {
		TestableFutureSolution solution = new TestableFutureSolution(unevaluatedSolution);

		evaluatedSolution.getVariable(0).randomize();
		solution.setFuture(CompletableFuture.completedFuture(evaluatedSolution));

		solution.update();

		for (int i = 0; i < solution.getNumberOfVariables(); i++) {
			Assert.assertEquals(evaluatedSolution.getVariable(i), solution.getVariable(i));
			Assert.assertNotSame(evaluatedSolution.getVariable(i), solution.getVariable(i));
		}
	}

	@Test(timeout = 10000)
	public void testDetach() {
		TestableFutureSolution solution = new TestableFutureSolution(unevaluatedSolution);
		solution.setDistributedEvaluationID(42);
		solution.setAttribute("foo", "bar");
		solution.setFuture(new CompletableFuture<>());

		FutureSolution detached = solution.detach();

		Assert.assertNotSame(solution, detached);
		Assert.assertEquals(42, detached.getDistributedEvaluationID());
		Assert.assertEquals("bar", detached.getAttribute("foo"));

		for (int i = 0; i < solution.getNumberOfVariables(); i++) {
			Assert.assertNotSame(solution.getVariable(i), detached.getVariable(i));
		}
		
		for (int i = 0; i < solution.getNumberOfObjectives(); i++) {
			Assert.assertNotSame(solution.getObjective(i), detached.getObjective(i));
		}
		
		for (int i = 0; i < solution.getNumberOfConstraints(); i++) {
			Assert.assertNotSame(solution.getConstraint(i), detached.getConstraint(i));
		}

		// verify operations are non-blocking
		detached.getObjectiveValues();
		detached.getConstraintValues();
		solution.getObjectiveValues();
	}

}
