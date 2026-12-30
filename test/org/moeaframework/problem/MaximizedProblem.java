/* Copyright 2009-2027 David Hadka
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

import org.moeaframework.Assert;
import org.moeaframework.core.Solution;
import org.moeaframework.core.objective.Maximize;
import org.moeaframework.core.objective.Minimize;
import org.moeaframework.core.objective.Objective;
import org.moeaframework.core.population.NondominatedPopulation;
import org.moeaframework.util.validate.Validate;

/**
 * Converts a minimization problem into an equivalent maximization problem by negating the objective values.
 */
public class MaximizedProblem extends ProblemWrapper {

	public MaximizedProblem(Problem problem) {
		super(problem);
		
		Solution prototype = problem.newSolution();
		
		for (int i = 0; i < prototype.getNumberOfObjectives(); i++) {
			if (!(prototype.getObjective(i) instanceof Minimize)) {
				Validate.that("problem", problem).fails("Objective " + i + " is not minimized, found " +
						prototype.getObjective(i).getClass().getSimpleName());
			}
		}
	}

	@Override
	public String getName() {
		return "Maximized " + super.getName();
	}

	@Override
	public void evaluate(Solution solution) {
		super.evaluate(solution);
		maximize(solution);
	}
	
	public static void maximize(Solution solution) {
		for (int i = 0; i < solution.getNumberOfObjectives(); i++) {
			Objective objective = solution.getObjective(i);
			solution.setObjective(i, Maximize.value(objective.getName()).withValue(-objective.getValue()));
		}
	}
	
	public static NondominatedPopulation maximize(NondominatedPopulation referenceSet) {
		NondominatedPopulation result = new NondominatedPopulation();
		
		for (Solution solution : referenceSet) {
			Solution copy = solution.copy();
			maximize(copy);
			result.add(copy);
		}
		
		return result;
	}
	
	public static void assertMaximized(Solution solution) {
		for (int i = 0; i < solution.getNumberOfObjectives(); i++) {
			Assert.assertInstanceOf(Maximize.class, solution.getObjective(i));
		}
	}
	
	public static void assertMaximized(NondominatedPopulation population) {
		Assert.assertNotEmpty(population);
		
		for (Solution solution : population) {
			assertMaximized(solution);
		}
	}

}