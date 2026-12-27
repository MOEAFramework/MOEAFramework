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
package org.moeaframework.core.fitness;

import java.util.List;

import org.moeaframework.core.FrameworkException;
import org.moeaframework.core.Settings;
import org.moeaframework.core.Solution;
import org.moeaframework.core.attribute.Fitness;
import org.moeaframework.core.population.Population;
import org.moeaframework.problem.Problem;

/**
 * Abstract class for assigning fitness based on a binary indicator.  This class combines the pair-wise fitness of
 * each solution into an aggregate fitness within the entire population.
 */
public abstract class IndicatorFitnessEvaluator implements FitnessEvaluator {
	
	/**
	 * Scaling factor for fitness calculation.
	 */
	private static final double KAPPA = 0.05;

	/**
	 * The problem.
	 */
	private final Problem problem;
	
	/**
	 * Record of the maximum indicator value from the last call to {@link #evaluate(Population)}.
	 */
	private double maxAbsIndicatorValue;
	
	/**
	 * Record of the fitness components from the last call to {@link #evaluate(Population)}.
	 */
	private double[][] fitcomp;

	/**
	 * Constructs an indicator-based fitness for the specified problem.
	 * 
	 * @param problem the problem
	 */
	public IndicatorFitnessEvaluator(Problem problem) {
		this.problem = problem;
	}

	/**
	 * Returns the problem.
	 * 
	 * @return the problem
	 */
	public Problem getProblem() {
		return problem;
	}

	/*
	 * The following method is modified from the IBEA implementation for the PISA framework, available at
	 * <a href="http://www.tik.ee.ethz.ch/pisa/">PISA Homepage</a>.
	 * 
	 * Copyright (c) 2002-2003 Swiss Federal Institute of Technology, Computer Engineering and Networks Laboratory.
	 * All rights reserved.
	 * 
	 * PISA - A Platform and Programming Language Independent Interface for Search Algorithms.
	 * 
	 * IBEA - Indicator Based Evoluationary Algorithm - A selector module for PISA
	 * 
	 * Permission to use, copy, modify, and distribute this software and its documentation for any purpose, without
	 * fee, and without written agreement is hereby granted, provided that the above copyright notice and the following
	 * two paragraphs appear in all copies of this software.
	 * 
	 * IN NO EVENT SHALL THE SWISS FEDERAL INSTITUTE OF TECHNOLOGY, COMPUTER ENGINEERING AND NETWORKS LABORATORY BE
	 * LIABLE TO ANY PARTY FOR DIRECT, INDIRECT, SPECIAL, INCIDENTAL, OR CONSEQUENTIAL DAMAGES ARISING OUT OF THE USE
	 * OF THIS SOFTWARE AND ITS DOCUMENTATION, EVEN IF THE SWISS FEDERAL INSTITUTE OF TECHNOLOGY, COMPUTER ENGINEERING
	 * AND NETWORKS LABORATORY HAS BEEN ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
	 * 
	 * THE SWISS FEDERAL INSTITUTE OF TECHNOLOGY, COMPUTER ENGINEERING AND NETWORKS LABORATORY, SPECIFICALLY DISCLAIMS
	 * ANY WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A
	 * PARTICULAR PURPOSE.  THE SOFTWARE PROVIDED HEREUNDER IS ON AN "AS IS" BASIS, AND THE SWISS FEDERAL INSTITUTE OF
	 * TECHNOLOGY, COMPUTER ENGINEERING AND NETWORKS LABORATORY HAS NO OBLIGATION TO PROVIDE MAINTENANCE, SUPPORT,
	 * UPDATES, ENHANCEMENTS, OR MODIFICATIONS.
	 */
	
	@Override
	public void evaluate(Population population) {
		List<Solution> normalizedPopulation = FitnessNormalization.normalize(population);

		// compute fitness components
		fitcomp = new double[population.size()][population.size()];
		maxAbsIndicatorValue = Double.NEGATIVE_INFINITY;

		for (int i = 0; i < population.size(); i++) {
			for (int j = 0; j < population.size(); j++) {
				fitcomp[i][j] = calculateIndicator(normalizedPopulation.get(i), normalizedPopulation.get(j));

				if (Math.abs(fitcomp[i][j]) > maxAbsIndicatorValue) {
					maxAbsIndicatorValue = Math.abs(fitcomp[i][j]);
				}
			}
		}
		
		// guard against division by 0
		if (maxAbsIndicatorValue < Settings.EPS) {
			maxAbsIndicatorValue = 1.0;
		}

		// calculate fitness from fitness components
		for (int i = 0; i < population.size(); i++) {
			double sum = 0.0;
			
			for (int j = 0; j < population.size(); j++) {
				if (i != j) {
					sum += Math.exp((-fitcomp[j][i] / maxAbsIndicatorValue) / KAPPA);
				}
			}
			
			Fitness.setAttribute(population.get(i), sum);
		}
	}
	
	/**
	 * After calling {@link #evaluate(Population)}, this method is used to iteratively remove solutions from the
	 * population while updating the fitness value.  There must be no other modifications to the population
	 * between invocations of {@link #evaluate(Population)} and this method other than removing solutions using
	 * this method.
	 * 
	 * @param population the population
	 * @param removeIndex the index to remove
	 */
	public void removeAndUpdate(Population population, int removeIndex) {
		if (fitcomp == null) {
			throw new FrameworkException("Evaluate must be called first");
		}
		
		for (int i = 0; i < population.size(); i++) {
			if (i != removeIndex) {
				Solution solution = population.get(i);
				double fitness = Fitness.getAttribute(solution);
				
				fitness -= Math.exp((-fitcomp[removeIndex][i] / maxAbsIndicatorValue) / KAPPA);
				
				Fitness.setAttribute(solution, fitness);
			}
		}
		
		for (int i = 0; i < population.size(); i++) {
			for (int j = removeIndex+1; j < population.size(); j++) {
				fitcomp[i][j-1] = fitcomp[i][j];
			}
			
			if (i > removeIndex) {
				fitcomp[i-1] = fitcomp[i];
			}
		}

		population.remove(removeIndex);
	}

	/**
	 * Returns the indicator value relative to the two solutions.
	 * 
	 * @param solution1 the first solution
	 * @param solution2 the second solution
	 * @return the indicator value relative to the two solutions
	 */
	protected abstract double calculateIndicator(Solution solution1, Solution solution2);

}
