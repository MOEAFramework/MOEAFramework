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
// TODO: Fix class reference and re-enable
//package org.moeaframework.examples;
//
//import java.io.File;
//import java.io.IOException;
//import java.nio.file.Files;
//import java.util.List;
//
//import org.junit.Test;
//import org.moeaframework.Assert;
//import org.moeaframework.TempFiles;
//import org.moeaframework.TestEnvironment;
//import org.moeaframework.core.Solution;
//import org.moeaframework.core.variable.BinaryVariable;
//import org.moeaframework.examples.NK.MNKProblem;
//
//public class MNKProblemTest {
//
//	@Test
//	public void test() throws IOException {
//		File input = TempFiles.createFile();
//		Files.write(input.toPath(), List.of(
//				"2 2 0",
//				"0", "1",        // objective 1 neighbors
//				"0", "1",        // objective 2 neighbors
//				"0.1", "0.2",    // objective 1, bit 1 contributions
//				"0.3", "0.4",    // objective 1, bit 2 contributions
//				"1.0", "2.0",    // objective 2, bit 1 contributions
//				"3.0", "4.0",    // objective 2, bit 2 contributions
//				"Optimum: ?"));
//
//		try (MNKProblem problem = new MNKProblem(input)) {
//			Assert.assertEquals(2, problem.getM());
//			Assert.assertEquals(2, problem.getN());
//			Assert.assertEquals(0, problem.getK());
//			Assert.assertEquals(1, problem.getNumberOfVariables());
//			Assert.assertEquals(2, problem.getNumberOfObjectives());
//			Assert.assertEquals(0, problem.getNumberOfConstraints());
//	
//			// bits (1, 0): objective 1 = 0.2 + 0.3, objective2 = 2.0 + 3.0
//			Solution solution1 = problem.newSolution();
//			BinaryVariable.setBinary(solution1.getVariable(0), new boolean[] { true, false });
//			problem.evaluate(solution1);
//			Assert.assertArrayEquals(new double[] { 0.5, 5.0 }, solution1.getObjectiveValues(), TestEnvironment.HIGH_PRECISION);
//	
//			// bits (0, 1): objective 1 = 0.1 + 0.4, objective2 = 1.0 + 4.0
//			Solution solution2 = problem.newSolution();
//			BinaryVariable.setBinary(solution2.getVariable(0), new boolean[] { false, true });
//			problem.evaluate(solution2);
//			Assert.assertArrayEquals(new double[] { 0.5, 5.0 }, solution2.getObjectiveValues(), TestEnvironment.HIGH_PRECISION);
//	
//			// bits (1, 1): objective 1 = 0.2 + 0.4, objective2 = 2.0 + 4.0
//			Solution solution3 = problem.newSolution();
//			BinaryVariable.setBinary(solution3.getVariable(0), new boolean[] { true, true });
//			problem.evaluate(solution3);
//			Assert.assertArrayEquals(new double[] { 0.6, 6.0 }, solution3.getObjectiveValues(), TestEnvironment.HIGH_PRECISION);
//			
//			// save should be identical
//			File output = TempFiles.createFile();
//			problem.save(output);
//			Assert.assertEquals(Files.readString(input.toPath()), Files.readString(output.toPath()));
//		}
//	}
//
//}
