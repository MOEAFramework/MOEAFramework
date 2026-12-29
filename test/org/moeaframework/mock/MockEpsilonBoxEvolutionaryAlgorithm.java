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
package org.moeaframework.mock;

import org.moeaframework.algorithm.EpsilonBoxEvolutionaryAlgorithm;
import org.moeaframework.core.population.EpsilonBoxDominanceArchive;
import org.moeaframework.core.population.Population;
import org.moeaframework.problem.Problem;

public class MockEpsilonBoxEvolutionaryAlgorithm extends MockAlgorithmWithExtensions implements EpsilonBoxEvolutionaryAlgorithm {
	
	private final Problem problem;
	
	private final Population population;
	
	private final EpsilonBoxDominanceArchive archive;
		
	public MockEpsilonBoxEvolutionaryAlgorithm(Population population, EpsilonBoxDominanceArchive archive) {
		super();
		this.population = population;
		this.archive = archive;
		
		problem = new MockRealProblem(2);
	}
	
	@Override
	public Problem getProblem() {
		return problem;
	}

	@Override
	public Population getPopulation() {
		return population;
	}

	@Override
	public EpsilonBoxDominanceArchive getArchive() {
		return archive;
	}
	
}
