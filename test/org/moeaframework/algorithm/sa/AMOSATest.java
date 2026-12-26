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
package org.moeaframework.algorithm.sa;

import org.junit.Assert;
import org.junit.Test;
import org.moeaframework.TestEnvironment;
import org.moeaframework.algorithm.AlgorithmTest;
import org.moeaframework.core.Solution;
import org.moeaframework.core.objective.Maximize;
import org.moeaframework.mock.MockRealProblem;
import org.moeaframework.mock.MockSolution;

public class AMOSATest extends AlgorithmTest {
	
	@Test
	public void testCalculateDeltaDominance() {
		AMOSA amosa = new AMOSA(new MockRealProblem(2));
		
		Solution solutionA = MockSolution.of().withObjectives(1.0, 2.0);
		Solution solutionB = MockSolution.of().withObjectives(2.0, 6.0);
		
		Assert.assertEquals(0.25, amosa.calculateDeltaDominance(solutionA, solutionB, new double[] { 2.0, 8.0 }), TestEnvironment.HIGH_PRECISION);
	}
	
	@Test
	public void testCalculateDeltaDominanceSkipsEqualObjectives() {
		AMOSA amosa = new AMOSA(new MockRealProblem(3));
		
		Solution solutionA = MockSolution.of().withObjectives(1.0, 2.0, 5.0);
		Solution solutionB = MockSolution.of().withObjectives(2.0, 2.0, 9.0);
		
		Assert.assertEquals(0.25, amosa.calculateDeltaDominance(solutionA, solutionB, new double[] { 2.0, 0.0, 8.0 }), TestEnvironment.HIGH_PRECISION);
	}
	
	@Test
	public void testCalculateDeltaDominanceWithMaximizedObjectives() {
		AMOSA amosa = new AMOSA(new MockRealProblem(2));
		
		Solution solutionA = MockSolution.of().withObjectives(Maximize.value().withValue(-1.0), Maximize.value().withValue(-2.0));
		Solution solutionB = MockSolution.of().withObjectives(Maximize.value().withValue(-2.0), Maximize.value().withValue(-6.0));
		
		Assert.assertEquals(0.25, amosa.calculateDeltaDominance(solutionA, solutionB, new double[] { 2.0, 8.0 }), TestEnvironment.HIGH_PRECISION);
	}
	

}
