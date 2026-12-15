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

import java.io.ObjectStreamException;
import java.io.Serializable;
import java.util.Map;
import java.util.concurrent.Future;

import org.moeaframework.core.FrameworkException;
import org.moeaframework.core.Solution;
import org.moeaframework.core.constraint.Constraint;
import org.moeaframework.core.objective.Objective;
import org.moeaframework.core.variable.Variable;

/**
 * Represents a {@link Solution} evaluated asynchronously.  Calls to methods requiring the evaluated results, such as
 * {@link #getObjectiveValues()}, will block until the asynchronous evaluation completes.  This behavior is achieved by
 * assigning a {@link Future} through the {@link #setFuture(Future)} method after submitting this solution for
 * evaluation.
 * <p>
 * The evaluation itself is performed on an independent copy of this solution, created by {@link #detach()}, and the
 * results, including any changes to the decision variables (e.g., repairs), are copied back by {@link #update()}.
 * Consequently, the solution passed to {@link org.moeaframework.problem.Problem#evaluate(Solution)} never has a
 * pending future, and reading its state during evaluation will not block.  Since the variables are an output of
 * evaluation, accessing the variables of this solution also blocks until the evaluation completes.
 */
public class FutureSolution extends Solution {

	private static final long serialVersionUID = 4101855209843150767L;

	/**
	 * The {@code Future} for the asynchronous evaluation of this solution, or {@code null} if no asynchronous
	 * evaluation is underway.
	 */
	private transient volatile Future<Solution> future;

	/**
	 * The unique identifier for this solution.
	 */
	private long distributedEvaluationID;

	/**
	 * Constructs a future solution.  This future solution replaces the nested solution; there should exist no direct
	 * access to the nested solution.
	 * 
	 * @param solution the nested solution
	 */
	FutureSolution(Solution solution) {
		super(solution);
	}

	/**
	 * Sets the {@code Future} for this solution.
	 * 
	 * @param future the future
	 */
	synchronized void setFuture(Future<Solution> future) {
		this.future = future;
	}

	/**
	 * Sets the unique identifier for this solution.  This is assigned automatically by {@link DistributedProblem} when
	 * evaluating the solution.
	 * 
	 * @param distributedEvaluationID a unique identifier for this solution
	 */
	synchronized void setDistributedEvaluationID(long distributedEvaluationID) {
		this.distributedEvaluationID = distributedEvaluationID;
	}

	/**
	 * Returns the unique identifier for this solution.  This can be used to:
	 * <ol>
	 *   <li>Configure the random number generator (RNG) seed on stochastic problems, allowing reproducible results.
	 *   <li>Tracking files or other resources associated with the solution, such as writing program inputs to disk.
	 * </ol>
	 * 
	 * @return the unique identifier that was associated with this solution
	 */
	public long getDistributedEvaluationID() {
		return this.distributedEvaluationID;
	}

	/**
	 * Updates this solution with the result of the {@code Future}, or blocks until the result is available.  Since the
	 * result is a different instance than this solution (either the copy created by {@link #detach()} or, for remote
	 * executors, a deserialized copy), the variables, objectives, constraints, and attributes must be copied.  The
	 * variables are copied since the problem is permitted to modify them, such as to repair the solution.
	 * 
	 * @throws FrameworkException if the evaluation failed or was cancelled
	 */
	void update() {
		// fast check if the result was already processed outside the lock, reading is safe since future is volatile
		if (future == null) {
			return;
		}

		synchronized (this) {
			if (future == null) {
				return;
			}

			try {
				Solution solution = future.get();

				for (int i = 0; i < getNumberOfVariables(); i++) {
					Variable variable = solution.getVariable(i);
					super.setVariable(i, variable == null ? null : variable.copy());
				}

				setObjectiveValues(solution.getObjectiveValues());
				setConstraintValues(solution.getConstraintValues());

				for (Map.Entry<String, Serializable> entry : solution.getAttributes().entrySet()) {
					setAttribute(entry.getKey(), entry.getValue());
				}

				setFuture(null);
			} catch (Exception e) {
				throw new FrameworkException("Failed to read result from distributed evaluation " +
						getDistributedEvaluationID(), e);
			}
		}
	}

	/**
	 * Creates the independent copy of this solution that is submitted for evaluation.  The copy has no future, so
	 * reading its state never blocks.  It retains the distributed evaluation ID and attributes of this solution, same
	 * as serializing this solution for a remote executor would.
	 * <p>
	 * This supersedes any previous evaluation of this solution that is still pending or failed, as its results are
	 * about to be replaced by the new evaluation.
	 * 
	 * @return the detached copy
	 */
	synchronized FutureSolution detach() {
		setFuture(null);

		FutureSolution copy = new FutureSolution(this);
		copy.setDistributedEvaluationID(distributedEvaluationID);
		copy.addAttributes(super.getAttributes());
		return copy;
	}

	/**
	 * Waits for any pending evaluation to complete before serializing, so the serialized form contains the evaluated
	 * results rather than the stale, pre-evaluation state.
	 * 
	 * @return this solution after updating its state
	 */
	protected Object writeReplace() throws ObjectStreamException {
		update();
		return this;
	}

	/**
	 * {@inheritDoc}
	 * <p>
	 * Blocks until any pending evaluation completes.  Unlike {@link #detach()}, this copy does not retain the
	 * distributed evaluation ID or attributes.
	 */
	@Override
	public FutureSolution copy() {
		update();
		return new FutureSolution(this);
	}

	@Override
	public Variable getVariable(int index) {
		update();
		return super.getVariable(index);
	}

	@Override
	public void setVariable(int index, Variable variable) {
		update();
		super.setVariable(index, variable);
	}

	@Override
	public double[] getObjectiveValues() {
		update();
		return super.getObjectiveValues();
	}

	@Override
	public double[] getConstraintValues() {
		update();
		return super.getConstraintValues();
	}

	@Override
	public double getObjectiveValue(int index) {
		update();
		return super.getObjectiveValue(index);
	}

	@Override
	public double getConstraintValue(int index) {
		update();
		return super.getConstraintValue(index);
	}

	@Override
	public Objective getObjective(int index) {
		update();
		return super.getObjective(index);
	}

	@Override
	public Constraint getConstraint(int index) {
		update();
		return super.getConstraint(index);
	}

	@Override
	public boolean violatesConstraints() {
		update();
		return super.violatesConstraints();
	}

	@Override
	public Object getAttribute(String key) {
		update();
		return super.getAttribute(key);
	}

	@Override
	public boolean hasAttribute(String key) {
		update();
		return super.hasAttribute(key);
	}

	@Override
	public Map<String, Serializable> getAttributes() {
		update();
		return super.getAttributes();
	}

}
