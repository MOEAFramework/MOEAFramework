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
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicLong;

import org.moeaframework.algorithm.Algorithm;
import org.moeaframework.core.Solution;
import org.moeaframework.problem.Problem;
import org.moeaframework.problem.ProblemException;
import org.moeaframework.problem.ProblemWrapper;

/**
 * Distributes the {@link #evaluate(Solution)} method across multiple threads, cores or compute nodes using the
 * provided {@link ExecutorService}.  The {@code ExecutorService} defines the type and method of distribution.  The
 * problem must be {@link Serializable} if executing on remote nodes.
 * <p>
 * Internally, this works by using {@link Future}s, via the {@link FutureSolution} wrapper, to perform the evaluations
 * asynchronously.  Methods requiring the result will block until the result is available.  To best utilize this
 * feature, implementations should prefer calling {@link Algorithm#evaluateAll(Solution[])} to submit all solutions at
 * once for evaluation.
 * <p>
 * Any {@link ExecutorService} can be used.  For example, {@link Executors} provides various options for distributing
 * locally.  For remote evaluations, Java frameworks such as <a href="https://github.com/jppf-grid/JPPF">JPPF</a>,
 * <a href="http://www.gridgain.com">GridGain</a>, and <a href="https://ignite.apache.org/">Apache Ignite</a> should
 * work out-of-the-box.
 * <p>
 * Each evaluation is performed on an independent copy of the solution, regardless of whether the executor is local
 * or remote, with the variables, objectives, constraints, and attributes copied back once the evaluation successfully
 * completes.  Therefore, implementations of {@link Problem#evaluate(Solution)} may freely read the solution's state
 * and may modify the decision variables, such as repairing the solution.
 * <p>
 * <strong>Users are required to call {@link #close()} to ensure the process and any resources are shutdown and
 * disposed.</strong>  Failure to do so could leave any spawned processes running in the background.  We recommend
 * using a try-with-resources block to automatically close the problem.
 */
public class DistributedProblem extends ProblemWrapper {

	/**
	 * The minimum number of outstanding futures before completed futures are pruned.
	 */
	private static final int MIN_PRUNE_THRESHOLD = 64;
	
	/**
	 * The scaling factor, multiplied by the outstanding evaluations, that determines when completed futures are pruned.
	 */
	private static final int PRUNE_THRESHOLD_SCALING_FACTOR = 2;
	
	/**
	 * The {@code ExecutorService} for distributing jobs across multiple threads, cores or compute nodes.
	 */
	private final ExecutorService executor;
	
	/**
	 * If {@code true}, the {@code ExecutorService} will be shutdown when this problem is closed; if {@code false},
	 * it's the caller's responsibility to manage the lifecycle of the executor.  The latter is useful when sharing a
	 * single executor across multiple problems or runs.
	 */
	private final boolean shutdownWhenClosed;

	/**
	 * By assigning a unique id to each {@code FutureSolution} that this {@code DistributedProblem} creates, problems
	 * with stochastic evaluation functions (e.g., certain types of simulations) can use this as a random seed
	 * in order to get replicability of results even when run in parallel.
	 */
	private final AtomicLong nextDistributedEvaluationID;
	
	/**
	 * Tracks evaluations running locally so {@link #close()} can wait for them before closing the wrapped problem.
	 */
	private final RunningEvaluations tracker;
	
	/**
	 * Futures for submitted evaluations that may not have completed yet, so {@link #close()} can cancel them.
	 * Completed futures are pruned periodically.
	 */
	private final Set<Future<Solution>> outstanding;
	
	/**
	 * The size at which {@link #outstanding} is next pruned, keeping the pruning cost amortized O(1) per evaluation.
	 */
	private int pruneThreshold;
	
	/**
	 * Creates a distributed problem using the number of available processors on the local computer.  Callers should
	 * ensure the returned problem is closed, preferably using a try-with-resources block, to clean up the underlying
	 * resources.
	 * 
	 * @param problem the problem to distribute
	 * @return the distributed problem
	 */
	public static DistributedProblem from(Problem problem) {
		return from(problem, Runtime.getRuntime().availableProcessors());
	}
	
	/**
	 * Creates a distributed problem using a fixed number of threads.  Callers should ensure the returned problem is
	 * closed, preferably using a try-with-resources block, to clean up the underlying resources.
	 * 
	 * @param problem the problem to distribute
	 * @param numberOfThreads the number of threads
	 * @return the distributed problem
	 */
	public static DistributedProblem from(Problem problem, int numberOfThreads) {
		return new DistributedProblem(problem, Executors.newFixedThreadPool(numberOfThreads), true);
	}
	
	/**
	 * Decorates a problem for distributing the evaluation of the problem across multiple threads, cores or compute
	 * nodes as defined by the specified {@code ExecutorService}.  This will not shutdown the executor and is
	 * equivalent to calling the constructor with {@code shutdownWhenClosed} set to {@code false}.
	 * 
	 * @param problem the problem being distributed
	 * @param executor the {@code ExecutorService} for distributing jobs across multiple threads, cores or compute nodes
	 */
	public DistributedProblem(Problem problem, ExecutorService executor) {
		this(problem, executor, false);
	}
	
	/**
	 * Decorates a problem for distributing the evaluation of the problem across multiple threads, cores or compute
	 * nodes as defined by the specified {@code ExecutorService}.
	 * 
	 * @param problem the problem being distributed
	 * @param executor the {@code ExecutorService} for distributing jobs across multiple threads, cores or compute nodes
	 * @param shutdownWhenClosed {@code true} to shutdown the executor when this problem instance is closed;
	 *        {@code false} otherwise
	 */
	public DistributedProblem(Problem problem, ExecutorService executor, boolean shutdownWhenClosed) {
		super(problem);
		this.executor = executor;
		this.shutdownWhenClosed = shutdownWhenClosed;
		
		nextDistributedEvaluationID = new AtomicLong(0);
		tracker = new RunningEvaluations();
		outstanding = ConcurrentHashMap.newKeySet();
		pruneThreshold = MIN_PRUNE_THRESHOLD;
	}
	
	/**
	 * Counts the evaluations running locally so {@link #close()} can wait for them to exit before closing the wrapped
	 * problem.
	 * <p>
	 * Evaluations are counted when they start rather than when they are submitted, since cancelled evaluations that
	 * are still queued never run.  The closed flag is checked and the count incremented atomically, so an evaluation
	 * can not start after {@link #closeAndAwait()} observes no running evaluations.
	 */
	private static final class RunningEvaluations {
		
		private int running;
		
		private boolean closed;
		
		/**
		 * When {@code true}, evaluations that have not started will be rejected by {@link #tryStart()}.
		 * 
		 * @return {@code true} if closed; {@code false} otherwise
		 */
		synchronized boolean isClosed() {
			return closed;
		}
		
		/**
		 * Called on the worker before evaluating.  Returns {@code false} if the problem was already closed, in which
		 * case the evaluation must be skipped.
		 */
		synchronized boolean tryStart() {
			if (closed) {
				return false;
			}
			
			running++;
			return true;
		}
		
		/**
		 * Called on the worker after evaluating, including when the evaluation failed.
		 */
		synchronized void finish() {
			if (--running == 0) {
				notifyAll();
			}
		}
		
		/**
		 * Prevents any further evaluations from starting and waits until no evaluation is running.
		 */
		synchronized void closeAndAwait() throws InterruptedException {
			closed = true;
			
			while (running > 0) {
				wait();
			}
		}
		
	}
	
	/**
	 * The {@link Callable} sent to the {@code ExecutorService} for distributed processing.  Note that serialization
	 * may result in the solution being evaluated and returned being a different instance than provided to the
	 * constructor.  It is therefore necessary to ensure the required fields are copied when appropriate.
	 */
	private static class ProblemEvaluator implements Callable<Solution>, Serializable {

		private static final long serialVersionUID = -4812427470992224532L;

		/**
		 * The problem.
		 */
		private final Problem problem;

		/**
		 * The solution being evaluated.
		 */
		private final Solution solution;
		
		/**
		 * The tracker counting in-progress evaluations.  This is only used locally; remote runs will be {@code null}.
		 */
		private final transient RunningEvaluations tracker;

		/**
		 * Constructs a distributed job to evaluate the specified solution.
		 * 
		 * @param problem the problem
		 * @param solution the solution to be evaluated
		 * @param tracker the tracker of locally running evaluations
		 */
		public ProblemEvaluator(Problem problem, Solution solution, RunningEvaluations tracker) {
			super();
			this.problem = problem;
			this.solution = solution;
			this.tracker = tracker;
		}

		@Override
		public Solution call() throws Exception {
			if (tracker != null && !tracker.tryStart()) {
				throw new CancellationException("DistributedProblem is closed");
			}
			
			try {
				problem.evaluate(solution);
				return solution;
			} finally {
				if (tracker != null) {
					tracker.finish();
				}
			}
		}

	}

	@Override
	public void evaluate(Solution solution) {
		if (tracker.isClosed()) {
			throw new ProblemException(this, "DistributedProblem is closed");
		}
		
		if (solution instanceof FutureSolution futureSolution) {
			futureSolution.setDistributedEvaluationID(nextDistributedEvaluationID.getAndIncrement());
			
			// Send a detached copy without a Future so it does not block
			Future<Solution> future = executor.submit(new ProblemEvaluator(problem, futureSolution.detach(), tracker));
			futureSolution.setFuture(future);
			
			// Register this future so it can be cleaned up on #close().
			outstanding.add(future);
			
			if (outstanding.size() >= pruneThreshold) {
				outstanding.removeIf(Future::isDone);
				pruneThreshold = Math.max(MIN_PRUNE_THRESHOLD, PRUNE_THRESHOLD_SCALING_FACTOR * outstanding.size());
			}
		} else {
			throw new ProblemException(this, "must provide FutureSolution to DistributedProblem");
		}
	}
	
	@Override
	public Solution newSolution() {
		Solution solution = super.newSolution();
		
		if (solution instanceof FutureSolution) {
			return solution;
		} else {
			return new FutureSolution(solution);
		}
	}
	
	/**
	 * {@inheritDoc}
	 * <p>
	 * Performs the following cleanup:
	 * <ol>
	 *   <li>Cancels any outstanding futures, either rejecting queued evaluations or sending an interrupt signal to
	 *       running evaluations.  Results from cancelled evaluations are discarded.
	 *   <li>Closes the tracker so any queued evaluations are rejected before they start.
	 *   <li>Shuts down the executor (if {@link #shutdownWhenClosed} is set).
	 *   <li>Closes the underlying problem.
	 * </ol>
	 * <p>
	 * Canceling a running evaluation is best effort and requires {@link Problem#evaluate(Solution)} to respect the
	 * interrupt signal. 
	 */
	@Override
	public void close() {
		try {
			for (Future<Solution> future : outstanding) {
				future.cancel(true);
			}
			
			outstanding.clear();
			
			tracker.closeAndAwait();
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		} finally {
			try {
				if (shutdownWhenClosed && !executor.isShutdown()) {
					executor.shutdown();
				}
			} finally {
				super.close();
			}
		}
	}

}
