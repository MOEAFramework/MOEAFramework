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

import java.io.Serializable;

import org.apache.commons.lang3.SerializationException;
import org.apache.commons.lang3.SerializationUtils;
import org.junit.Test;
import org.moeaframework.core.Solution;
import org.moeaframework.core.variable.RealVariable;
import org.moeaframework.problem.AbstractProblem;
import org.moeaframework.problem.Problem;

public class SerializationTest {

	public static class SerializableProblem implements Problem, Serializable {

		private static final long serialVersionUID = -3302870514053909846L;

		public SerializableProblem() {
			super();
		}

		@Override
		public int getNumberOfVariables() {
			return 1;
		}

		@Override
		public int getNumberOfObjectives() {
			return 1;
		}

		@Override
		public int getNumberOfConstraints() {
			return 0;
		}

		@Override
		public void evaluate(Solution solution) {
			solution.setObjectiveValue(0, 1.0);
		}

		@Override
		public Solution newSolution() {
			Solution solution = new Solution(1, 1);
			solution.setVariable(0, new RealVariable(0.0, 1.0));
			return solution;
		}

	}

	public static class SerializableAbstractProblem extends AbstractProblem implements Serializable {

		private static final long serialVersionUID = 7625179136408006554L;

		public SerializableAbstractProblem() {
			super(1, 1);
		}

		@Override
		public void evaluate(Solution solution) {
			solution.setObjectiveValue(0, 1.0);
		}

		@Override
		public Solution newSolution() {
			Solution solution = new Solution(1, 1);
			solution.setVariable(0, new RealVariable(0.0, 1.0));
			return solution;
		}

	}

	@Test
	public void testSerialization() {
		SerializationUtils.roundtrip(new SerializableProblem());
	}

	// TODO: AbstractProblem and its subclasses are not serializable, even after adding the Serializable interface,
	// due to the lack of an empty constructor.
	@Test(expected = SerializationException.class)
	public void testSerializationOfAbstractProblem() {
		SerializationUtils.roundtrip(new SerializableAbstractProblem());
	}

}
