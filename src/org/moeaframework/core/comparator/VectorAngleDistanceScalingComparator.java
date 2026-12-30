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
package org.moeaframework.core.comparator;

import org.moeaframework.core.Settings;
import org.moeaframework.core.Solution;
import org.moeaframework.util.Vector;

/**
 * The vector angle distance scaling aggregate function.  The distance between the origin and the objective vector is
 * scaled by the cosine angle between the objective vector and a target vector.
 * <p>
 * References:
 * <ol>
 *   <li>E. J. Hughes.  "Multiple Single Objective Pareto Sampling."  2003 Congress on Evolutionary Computation,
 *       pp. 2678-2684.
 * </ol>
 */
public class VectorAngleDistanceScalingComparator extends AbstractAggregateObjectiveComparator {

	/**
	 * Factor for scaling the effects of the angle.
	 */
	private final double q;
	
	/**
	 * Constructs a new instance of the vector angle distance scaling aggregate function with the given weights.
	 * 
	 * @param weights the weight vector; must have a magnitude of 1.0
	 */
	public VectorAngleDistanceScalingComparator(double[] weights) {
		this(weights, 100.0);
	}
	
	/**
	 * Constructs a new instance of the vector angle distance scaling aggregate function with the given weights.
	 * 
	 * @param weights the weight vector; must have a magnitude of 1.0
	 * @param q factor for scaling the effects of the angle
	 */
	public VectorAngleDistanceScalingComparator(double[] weights, double q) {
		super(weights);
		this.q = q;
	}
	
	/**
	 * Returns the factor for scaling the effects of the angle.
	 * 
	 * @return the factor for scaling the effects of the angle
	 */
	public double getAngleScalingFactor() {
		return q;
	}
	
	@Override
	public double calculate(Solution solution) {
		return calculate(solution, weights, q);
	}

	/**
	 * Computes the vector angle distance scaling aggregate value of the solution.  One weight should be given for
	 * each objective.
	 * <p>
	 * This version assumes the ideal point is at the origin (0, ..., 0).  If the objectives can be negative, such as
	 * when maximizing objectives with positive values (negative canonical values), the angle is not meaningful.  Use
	 * {@link #calculate(Solution, double[], double, double[])} instead to translate the ideal point to the origin.
	 * 
	 * @param solution the solution
	 * @param weights the weight vector
	 * @param q factor for scaling the effects of the angle
	 * @return the fitness, where smaller values are preferred
	 */
	public static final double calculate(Solution solution, double[] weights, double q) {
		return calculate(solution, weights, q, Vector.of(weights.length, 0.0));
	}
	
	/**
	 * Computes the vector angle distance scaling aggregate value of the solution, measured relative to the given ideal
	 * point.
	 * 
	 * @param solution the solution
	 * @param weights the weight vector
	 * @param q factor for scaling the effects of the angle
	 * @param idealPoint the ideal point (canonical) that is translated to the origin
	 * @return the fitness, where smaller values are preferred
	 */
	public static final double calculate(Solution solution, double[] weights, double q, double[] idealPoint) {
		double[] objectives = Vector.subtract(solution.getCanonicalObjectiveValues(), idealPoint);
		double magnitude = Vector.magnitude(objectives);
		
		// return if solution is at the ideal point, since the angle is undefined
		if (magnitude < Settings.EPS) {
			return 0.0;
		}
		
		double cosine = Vector.dot(weights, Vector.divide(objectives, magnitude));
		
		// prevent numerical error
		if (cosine > 1.0) {
			cosine = 1.0;
		}
				
		return magnitude / (Math.pow(cosine, q) + 0.01);
	}

	
}
