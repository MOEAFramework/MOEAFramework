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
package org.moeaframework.core.operator;

import org.junit.Ignore;
import org.junit.Test;
import org.moeaframework.Assert;
import org.moeaframework.core.Solution;
import org.moeaframework.core.variable.Permutation;

@Ignore("Abstract test class")
public abstract class AbstractPermutationOperatorTest<T extends Variation> extends AbstractOperatorTest<T, Permutation> {
	
	@Override
	public Permutation createTestVariable() {
		Permutation permutation = new Permutation(100);
		permutation.randomize();
		return permutation;
	}
	
	@Test
	public void testSingletonPermutation() {
		T variation = createInstance();
		
		Solution[] parents = new Solution[variation.getArity()];

		for (int i = 0; i < variation.getArity(); i++) {
			Solution solution = new Solution(2, 0);
			solution.setVariable(0, new Permutation(1));
			parents[i] = solution;
		}

		Solution[] offspring = variation.evolve(parents);
		
		for (int i = 0; i < variation.getArity(); i++) {
			Assert.assertEquals(parents[i], offspring[i]);
		}
	}

}
