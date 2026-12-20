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
package org.moeaframework.problem;

import org.apache.commons.math3.linear.MatrixUtils;
import org.apache.commons.math3.linear.RealMatrix;
import org.junit.Test;
import org.moeaframework.Assert;
import org.moeaframework.CallCounter;
import org.moeaframework.TestEnvironment;
import org.moeaframework.core.Solution;
import org.moeaframework.core.constraint.LessThanOrEqual;
import org.moeaframework.core.objective.Maximize;
import org.moeaframework.core.objective.Minimize;
import org.moeaframework.core.variable.RealVariable;
import org.moeaframework.mock.MockSolution;
import org.moeaframework.util.RotationMatrixBuilder;
import org.moeaframework.util.Vector;

public class RotatedProblemTest {

	@Test
	public void testBoundsEqualWidth() {
		for (int numberOfVariables = 2; numberOfVariables <= 5; numberOfVariables++) {
			double extent = Math.sqrt(numberOfVariables) / 2.0;
			double[] expectedLower = Vector.of(numberOfVariables, 0.5 - extent);
			double[] expectedUpper = Vector.of(numberOfVariables, 0.5 + extent);

			RotationMatrixBuilder[] builders = {
					new RotationMatrixBuilder(numberOfVariables),
					new RotationMatrixBuilder(numberOfVariables).rotateAll().withThetas(Math.toRadians(45)),
					new RotationMatrixBuilder(numberOfVariables).rotateAll().withThetas(Math.toRadians(17)) };
	
			for (RotationMatrixBuilder builder : builders) {
				try (RotatedProblem problem = new RotatedProblem(createProblem(Vector.of(numberOfVariables, 1.0)), builder.create())) {
					Solution solution = problem.newSolution();
					
					Assert.assertArrayEquals(expectedLower, getLowerBounds(solution), TestEnvironment.HIGH_PRECISION);
					Assert.assertArrayEquals(expectedUpper, getUpperBounds(solution), TestEnvironment.HIGH_PRECISION);
				}
			}
		}
	}

	@Test
	public void testBoundsDifferentWidth() {
		RotationMatrixBuilder builder = new RotationMatrixBuilder(2).rotateAll().withThetas(Math.toRadians(90));
		RealMatrix rotation = builder.create();
		
		try (RotatedProblem problem = new RotatedProblem(createProblem(2.0, 200.0), builder.create())) {
			Solution solution = problem.newSolution();
			double[] lowerBounds = getLowerBounds(solution);
			double[] upperBounds = getUpperBounds(solution);
	
			double extent = Math.sqrt(1.0 * 1.0 + 100.0 * 100.0);
			double[] center = { 1.0, 100.0 };
			
			Assert.assertEquals(center[0] - extent, lowerBounds[0], TestEnvironment.HIGH_PRECISION);
			Assert.assertEquals(center[0] + extent, upperBounds[0], TestEnvironment.HIGH_PRECISION);
			Assert.assertEquals(center[1] - extent, lowerBounds[1], TestEnvironment.HIGH_PRECISION);
			Assert.assertEquals(center[1] + extent, upperBounds[1], TestEnvironment.HIGH_PRECISION);

			// check every corner of the original maps to a feasible location when rotated
			for (double[] u : new double[][] {{ -1.0, -100.0 }, { 1.0, -100.0 }, { -1.0, 100.0 }, { 1.0, 100.0 }}) {
				double[] x = rotation.transpose().operate(u);
				
				Assert.assertGreaterThanOrEqual(x[0] + center[0], lowerBounds[0]);
				Assert.assertLessThanOrEqual(x[0] + center[0], upperBounds[0]);
				Assert.assertGreaterThanOrEqual(x[1] + center[1], lowerBounds[1]);
				Assert.assertLessThanOrEqual(x[1] + center[1], upperBounds[1]);
			}
		}
	}

	@Test
	public void testNewSolutionCopiesObjectivesAndConstraints() {
		try (RotatedProblem problem = new RotatedProblem(createProblem(1.0, 1.0), new RotationMatrixBuilder(2).create())) {
			Solution solution = problem.newSolution();
	
			Assert.assertEquals(2, solution.getNumberOfVariables());
			Assert.assertEquals(2, solution.getNumberOfObjectives());
			Assert.assertEquals(2, solution.getNumberOfConstraints());
			Assert.assertTrue(solution.getObjective(0) instanceof Maximize);
			Assert.assertTrue(solution.getObjective(1) instanceof Minimize);
			Assert.assertTrue(solution.getConstraint(0) instanceof LessThanOrEqual);
		}
	}
	
	@Test
	public void testEvaluateCopiesAttributes() {
		try (RotatedProblem problem = new RotatedProblem(createProblem(1.0, 1.0), new RotationMatrixBuilder(2).create())) {
			Solution solution = MockSolution.of(problem).at(0.5, 0.5);
			problem.evaluate(solution);
			Assert.assertEquals("bar", solution.getAttribute("foo"));
		}
	}
	
	@Test
	public void testEvaluate() {
		RealMatrix rotation = new RotationMatrixBuilder(2).rotateAll().withThetas(Math.toRadians(45)).create();
		CallCounter<Problem> callCounter = CallCounter.of(createProblem(1.0, 1.0));
		
		try (RotatedProblem problem = new RotatedProblem(callCounter.getProxy(), rotation)) {
			Solution center = MockSolution.of(problem).at(0.5, 0.5);
			problem.evaluate(center);
			Assert.assertEquals(0.5, center.getObjectiveValue(0), TestEnvironment.HIGH_PRECISION);
			Assert.assertEquals(0.5, center.getObjectiveValue(1), TestEnvironment.HIGH_PRECISION);
			Assert.assertEquals(0.0, center.getConstraintValue(1), TestEnvironment.HIGH_PRECISION);
			
			Solution inside = MockSolution.of(problem).at(0.25, 0.75);
			problem.evaluate(inside);
			Assert.assertEquals(0.5 - Math.sqrt(2.0) / 4.0, inside.getObjectiveValue(0), TestEnvironment.HIGH_PRECISION);
			Assert.assertEquals(0.5, inside.getObjectiveValue(1), TestEnvironment.HIGH_PRECISION);
			Assert.assertEquals(0.0, inside.getConstraintValue(1), TestEnvironment.HIGH_PRECISION);
			
			Solution outside = MockSolution.of(problem).atLowerBounds();
			problem.evaluate(outside);
			Assert.assertEquals(0.5, outside.getObjectiveValue(0), TestEnvironment.HIGH_PRECISION);
			Assert.assertEquals(0.0, outside.getObjectiveValue(1), TestEnvironment.HIGH_PRECISION); // rotation produces -0.5 but clipped to lower bound
			Assert.assertGreaterThan(outside.getConstraintValue(1), 0.0);
		}
		
		Assert.assertEquals(3, callCounter.getTotalCallCount("evaluate"));
	}
	
	@SuppressWarnings("resource")
	@Test(expected = IllegalArgumentException.class)
	public void testInvalidDimensions() {
		new RotatedProblem(createProblem(1.0, 1.0, 1.0), new RotationMatrixBuilder(2).create());
	}
	
	@SuppressWarnings("resource")
	@Test(expected = IllegalArgumentException.class)
	public void testRotationNotSquare() {
		new RotatedProblem(createProblem(1, 1), MatrixUtils.createRealMatrix(2, 3));
	}
	
	@SuppressWarnings("resource")
	@Test(expected = IllegalArgumentException.class)
	public void testRotationNotOrthogonal() {
		new RotatedProblem(createProblem(1, 1), MatrixUtils.createRealMatrix(new double[][] { { 1, 1 }, { 0, 1 } }));
	}
	
	@SuppressWarnings("resource")
	@Test(expected = IllegalArgumentException.class)
	public void testRotationNull() {
		new RotatedProblem(createProblem(1, 1), null);
	}

	// the objectives expose the first two rotated decision variables
	private static Problem createProblem(double... upperBounds) {
		return new AbstractProblem(upperBounds.length, 2, 1) {
			
			@Override
			public void evaluate(Solution solution) {
				solution.setObjectiveValue(0, RealVariable.getReal(solution.getVariable(0)));
				solution.setObjectiveValue(1, RealVariable.getReal(solution.getVariable(1)));
				solution.setAttribute("foo", "bar");
			}
			
			@Override
			public Solution newSolution() {
				Solution solution = new Solution(upperBounds.length, 2, 1);

				for (int i = 0; i < upperBounds.length; i++) {
					solution.setVariable(i, new RealVariable(0.0, upperBounds[i]));
				}

				solution.setObjective(0, new Maximize());
				solution.setObjective(1, new Minimize());
				solution.setConstraint(0, new LessThanOrEqual(3.0));
				
				return solution;
			}
			
		};
	}

	private static double[] getLowerBounds(Solution solution) {
		double[] result = new double[solution.getNumberOfVariables()];

		for (int i = 0; i < result.length; i++) {
			result[i] = ((RealVariable)solution.getVariable(i)).getLowerBound();
		}

		return result;
	}

	private static double[] getUpperBounds(Solution solution) {
		double[] result = new double[solution.getNumberOfVariables()];

		for (int i = 0; i < result.length; i++) {
			result[i] = ((RealVariable)solution.getVariable(i)).getUpperBound();
		}

		return result;
	}

}
