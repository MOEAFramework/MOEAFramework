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
package org.moeaframework.algorithm;

import java.io.File;
import java.io.IOException;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.moeaframework.Assert;
import org.moeaframework.TempFiles;
import org.moeaframework.TestEnvironment;
import org.moeaframework.algorithm.continuation.EpsilonProgressContinuationExtension;
import org.moeaframework.algorithm.extension.CheckpointExtension;
import org.moeaframework.algorithm.extension.Frequency;
import org.moeaframework.algorithm.sa.AMOSA;
import org.moeaframework.analysis.runtime.IndicatorCollector;
import org.moeaframework.analysis.runtime.InstrumentedAlgorithm;
import org.moeaframework.analysis.series.IndexedResult;
import org.moeaframework.analysis.series.ResultSeries;
import org.moeaframework.core.DefaultEpsilons;
import org.moeaframework.core.PRNG;
import org.moeaframework.core.TypedProperties;
import org.moeaframework.core.comparator.ChainedComparator;
import org.moeaframework.core.comparator.CrowdingComparator;
import org.moeaframework.core.comparator.ParetoDominanceComparator;
import org.moeaframework.core.configuration.Configurable;
import org.moeaframework.core.indicator.Hypervolume;
import org.moeaframework.core.indicator.Indicators;
import org.moeaframework.core.indicator.Indicators.IndicatorValues;
import org.moeaframework.core.indicator.StandardIndicator;
import org.moeaframework.core.initialization.Initialization;
import org.moeaframework.core.initialization.RandomInitialization;
import org.moeaframework.core.operator.Variation;
import org.moeaframework.core.operator.real.UM;
import org.moeaframework.core.population.EpsilonBoxDominanceArchive;
import org.moeaframework.core.population.NondominatedPopulation;
import org.moeaframework.core.population.NondominatedSortingPopulation;
import org.moeaframework.core.selection.TournamentSelection;
import org.moeaframework.core.selection.UniformSelection;
import org.moeaframework.core.spi.AlgorithmFactory;
import org.moeaframework.core.spi.OperatorFactory;
import org.moeaframework.core.spi.ProblemFactory;
import org.moeaframework.core.spi.ProviderException;
import org.moeaframework.core.variable.Program;
import org.moeaframework.mock.MockBinaryProblem;
import org.moeaframework.mock.MockGrammarProblem;
import org.moeaframework.mock.MockPermutationProblem;
import org.moeaframework.mock.MockProgramProblem;
import org.moeaframework.mock.MockRealProblem;
import org.moeaframework.mock.MockSubsetProblem;
import org.moeaframework.problem.DTLZ.DTLZ2;
import org.moeaframework.problem.MaximizedProblem;
import org.moeaframework.problem.Problem;

/**
 * Tests basic functionality of all default algorithms, including:
 * <ol>
 *   <li>Validates the algorithm can be constructed and run on each problem type;
 *   <li>Validates that the configuration can be saved and reloaded;
 *   <li>Validates the algorithm is resumable;
 *   <li>Validates that the algorithm produces identical results if given the same seed; and
 *   <li>Validates that the algorithm handles maximized objectives, producing results equivalent to their minimization
 *       counterpart.
 * </ol>
 * Note that this does not test for correctness of results.  Additional tests should be added to test specific
 * features.
 */
public class DefaultAlgorithmsTest {
	
	/**
	 * The number of NFE to run each test.
	 */
	private final int NFE = 10000;
	
	/**
	 * The number of steps to perform during resumability and instrumenter tests.
	 */
	private static final int STEPS = 10;
	
	protected Problem real;
	protected Problem binary;
	protected Problem permutation;
	protected Problem subset;
	protected Problem grammar;
	protected Problem program;
	protected List<Problem> allProblems;
	protected TypedProperties properties;

	@Before
	public void setUp() throws IOException {
		real = new MockRealProblem(2);
		binary = new MockBinaryProblem(2);
		permutation = new MockPermutationProblem(2);
		subset = new MockSubsetProblem(2);
		grammar = new MockGrammarProblem(2);
		program = new MockProgramProblem(2);
		
		allProblems = List.of(real, binary, permutation, subset, grammar, program);
				
		properties = new TypedProperties();
		properties.setInt("maxEvaluations", NFE);
		properties.setInt("instances", 10); // for RSO: maxEvaluations (1000) / instances (10) == GA population size (100)
	}

	@After
	public void tearDown() {
		real = null;
		binary = null;
		permutation = null;
		subset = null;
		grammar = null;
		program = null;
		allProblems = null;
		properties = null;
	}
	
	@Test
	public void testAGEMOEAII() {
		test("AGE-MOEA-II", real, binary, permutation, subset, grammar, program);
	}
	
	@Test
	public void testAMOSA() {
		test("AMOSA", real, binary, permutation, subset, grammar, program);
	}
	
	@Test
	public void testCMAES() {
		test("CMA-ES", real);
	}
	
	@Test
	public void testDBEA() {
		test("DBEA", real, binary, permutation, subset, grammar, program);
	}
	
	@Test
	public void testEpsilonMOEA() {
		test("eMOEA", real, binary, permutation, subset, grammar, program);
	}
	
	@Test
	public void testEpsilonNSGAII() {
		test("eNSGAII", real, binary, permutation, subset, grammar, program);
	}
	
	@Test
	public void testGDE3() {
		test("GDE3", real);
	}
	
	@Test
	public void testIBEA() {
		test("IBEA", real, binary, permutation, subset, grammar, program);
	}
	
	@Test
	public void testMOEAD() {
		test("MOEAD", real, binary, permutation, subset, grammar, program);
	}
	
	@Test
	public void testNSGAII() {
		test("NSGAII", real, binary, permutation, subset, grammar, program);
	}
	
	@Test
	public void testNSGAIII() {
		test("NSGAIII", real, binary, permutation, subset, grammar, program);
	}
	
	@Test
	public void testOMOPSO() {
		test("OMOPSO", real);
	}
	
	@Test
	public void testPAES() {
		test("PAES", real, binary, permutation, subset, grammar, program);
	}

	@Test
	public void testPESA2() {
		test("PESA2", real, binary, permutation, subset, grammar, program);
	}
	
	@Test
	public void testRVEA() {
		test("RVEA", real, binary, permutation, subset, grammar, program);
	}
	
	@Test
	public void testSMPSO() {
		test("SMPSO", real);
	}
	
	@Test
	public void testSMSEMOA() {
		test("SMS-EMOA", real, binary, permutation, subset, grammar, program);
	}
	
	@Test
	public void testSPEA2() {
		test("SPEA2", real, binary, permutation, subset, grammar, program);
	}
	
	@Test
	public void testUNSGAIII() {
		test("UNSGAIII", real, binary, permutation, subset, grammar, program);
	}
	
	@Test
	public void testVEGA() {
		test("VEGA", real, binary, permutation, subset, grammar, program);
	}
	
	@Test
	public void testRandomSearch() {
		test("Random", real, binary, permutation, subset, grammar, program);
	}

	@Test
	public void testGA() {
		test("GA", real, binary, permutation, subset, grammar, program);
	}
	
	@Test
	public void testES() {
		test("ES", real);
	}
	
	@Test
	public void testDE() {
		test("DE", real);
	}
	
	@Test
	public void testSA() {
		test("SA", real, binary, permutation, subset, grammar, program);
	}
	
	@Test
	public void testRSO() {
		test("RSO", real, binary, permutation, subset, grammar, program);
	}
	
	@Test
	public void testMSOPS() {
		test("MSOPS", real);
	}
	
	@Test
	public void testEpsilonProgressContinuation() throws IOException {
		AlgorithmFactory.setInstance(new TestAlgorithmFactory());
		test("EpsilonProgressContinuation", real);
		AlgorithmFactory.setInstance(new AlgorithmFactory());
	}
	
	@Test
	public void testMOEAD_DRA() {
		MOEAD algorithm = (MOEAD)AlgorithmFactory.getInstance().getAlgorithm("MOEA/D", properties, real);
		Assert.assertEquals(-1, algorithm.getUpdateUtility());
		Assert.assertEquals("MOEA/D", algorithm.getName());
		
		algorithm = (MOEAD)AlgorithmFactory.getInstance().getAlgorithm("MOEA/D-DRA", properties, real);
		Assert.assertEquals(50, algorithm.getUpdateUtility());
		Assert.assertEquals("MOEA/D-DRA", algorithm.getName());
		
		properties.setInt("updateUtility", 100);
		algorithm = (MOEAD)AlgorithmFactory.getInstance().getAlgorithm("MOEA/D-DRA", properties, real);
		Assert.assertEquals(100, algorithm.getUpdateUtility());
		Assert.assertEquals("MOEA/D-DRA", algorithm.getName());
		
		// this is permitted even though it disables the DRA aspect
		properties.setInt("updateUtility", -1);
		algorithm = (MOEAD)AlgorithmFactory.getInstance().getAlgorithm("MOEA/D-DRA", properties, real);
		Assert.assertEquals(-1, algorithm.getUpdateUtility());
		Assert.assertEquals("MOEA/D", algorithm.getName());
	}
	
	@Test
	public void testInstrumentedResumable() throws IOException {
		testInstrumentedResumable("NSGAII");
	}
	
	protected void test(String name, Problem... supportedProblems) {
		System.out.println("Testing " + name + "...");
		
		for (Problem problem : allProblems) {
			boolean isSupported = List.of(supportedProblems).contains(problem);

			// test if the algorithm can be instantiated and run against the problem type
			try {
				System.out.print("  Test run on " + problem.getName() + "...");
				testRun(name, problem);
				System.out.println("passed!");
			} catch (ProviderException e) {
				if (isSupported) {
					System.out.println("failed!");
					throw new AssertionError(name + " failed test run on " + problem.getName(), e);
				}

				System.out.println("not supported!");
				continue;
			} catch (AssertionError e) {
				throw new AssertionError(name + " failed test run on " + problem.getName(), e);
			}
			
			// test if the configuration can be saved and reloaded without error
			try {
				System.out.print("  Test configuration on " + problem.getName() + "...");
				testConfiguration(name, problem);
				System.out.println("passed!");
			} catch (AssertionError e) {
				System.out.println("failed!");
				throw new AssertionError(name + " failed configuration test on " + problem.getName(), e);
			}
			
			// test if the algorithm is resumable
			try {
				System.out.print("  Test resumable on " + problem.getName() + "...");

				if (problem.isType(Program.class)) {
					// programs are not serializable and hence do not support resuming
					System.out.println("not supported!");
				} else {
					testResumable(name, problem);
					System.out.println("passed!");
				}
			} catch (IOException | AssertionError e) {
				System.out.println("failed!");
				throw new AssertionError(name + " failed resumable test on " + problem.getName(), e);
			}
		}
		
		// test if the algorithm has reproducible results given the same seed
		try {
			System.out.print("  Test reproducibility on DTLZ2...");
			testReproducibility(name, new DTLZ2(2));
			System.out.println("passed!");
		} catch (AssertionError e) {
			System.out.println("failed!");
			throw new AssertionError(name + " failed reproducibility test on DTLZ2", e);
		}
		
		// test if the algorithm handles maximized objectives equivalently to minimized objectives
		try {
			System.out.print("  Test maximization on DTLZ2...");
			testMaximization(name, new DTLZ2(2), ProblemFactory.getInstance().getReferenceSet("DTLZ2_2"));
			System.out.println("passed!");
		} catch (AssertionError e) {
			System.out.println("failed!");
			throw new AssertionError(name + " failed maximization test on DTLZ2", e);
		}
	}

	private void testRun(String name, Problem problem) {
		Algorithm algorithm = AlgorithmFactory.getInstance().getAlgorithm(name, properties, problem);
		
		Assert.assertStringStartsWith(algorithm.getClass().getPackageName(), "org.moeaframework");
		Assert.assertEquals(0, algorithm.getNumberOfEvaluations());
		Assert.assertEquals(0, algorithm.getResult().size());
		Assert.assertFalse(algorithm.isTerminated());
		
		algorithm.run(NFE);
		
		if (!(algorithm instanceof AMOSA)) {
			Assert.assertTrue((algorithm.getNumberOfEvaluations() - NFE) < 200);
		}
		
		Assert.assertNotEmpty(algorithm.getResult());
		Assert.assertTrue(algorithm.isTerminated());
	}
	
	private void testConfiguration(String name, Problem problem) {
		Algorithm algorithm = AlgorithmFactory.getInstance().getAlgorithm(name, properties, problem);
			
		if (algorithm instanceof Configurable configurable) {
			TypedProperties properties = configurable.getConfiguration();
			configurable.applyConfiguration(properties);
		}
	}
	
	private void testReproducibility(String name, Problem problem) {
		long seed = PRNG.nextLong();
		
		// first trial
		PRNG.setSeed(seed);
		Algorithm algorithm = AlgorithmFactory.getInstance().getAlgorithm(name, properties, problem);
		algorithm.run(NFE);
		NondominatedPopulation firstResult = algorithm.getResult();
		
		// second trial
		PRNG.setSeed(seed);
		algorithm = AlgorithmFactory.getInstance().getAlgorithm(name, properties, problem);
		algorithm.run(NFE);
		NondominatedPopulation secondResult = algorithm.getResult();
		
		// comparison
		Assert.assertEquals(firstResult, secondResult);
	}
	
	private void testMaximization(String name, Problem problem, NondominatedPopulation referenceSet) {
		Problem maximizedProblem = new MaximizedProblem(problem);
		NondominatedPopulation maximizedReferenceSet = MaximizedProblem.maximize(referenceSet);
		
		long seed = PRNG.nextLong();
		
		// first, run on the minimization problem
		PRNG.setSeed(seed);
		Algorithm algorithm = AlgorithmFactory.getInstance().getAlgorithm(name, properties, problem);
		algorithm.run(NFE);
		NondominatedPopulation minimizedResult = algorithm.getResult();
		
		// second, run on the maximization problem
		PRNG.setSeed(seed);
		algorithm = AlgorithmFactory.getInstance().getAlgorithm(name, properties, maximizedProblem);
		algorithm.run(NFE);
		NondominatedPopulation maximizedResult = algorithm.getResult();
		
		// assert objectives are the correct form
		MaximizedProblem.assertMaximized(maximizedResult);
		
		// compare using performance indicators
		Indicators minimizedIndicators = new Indicators(problem, referenceSet).includeStandardMetrics();
		Indicators maximizedIndicators = new Indicators(maximizedProblem, maximizedReferenceSet).includeStandardMetrics();
		
		IndicatorValues minimizedValues = minimizedIndicators.apply(minimizedResult);
		IndicatorValues maximizedValues = maximizedIndicators.apply(maximizedResult);
		
		for (StandardIndicator indicator : minimizedIndicators.getSelectedIndicators()) {
			Assert.assertEquals("Indicator " + indicator + " differs between minimized and maximized problem",
					minimizedValues.get(indicator), maximizedValues.get(indicator), TestEnvironment.HIGH_PRECISION);
		}
	}
	
	private void testResumable(String name, Problem problem) throws IOException {
		long seed = PRNG.nextLong();
		
		// first, run the algorithm normally
		PRNG.setSeed(seed);
		Algorithm algorithm = AlgorithmFactory.getInstance().getAlgorithm(name, properties, problem);
		
		for (int i = 0; i < STEPS; i++) {
			algorithm.step();
		}
		
		NondominatedPopulation normalResult = algorithm.getResult();
		
		// second, run the algorithm using checkpoints
		File file = TempFiles.createFile();
		PRNG.setSeed(seed);
		
		for (int i = 0; i < STEPS; i++) {
			algorithm = AlgorithmFactory.getInstance().getAlgorithm(name, properties, problem);
			algorithm.addExtension(new CheckpointExtension(file, Frequency.ofIterations(1)));
			algorithm.step();
		}
		
		NondominatedPopulation checkpointResult = algorithm.getResult();
		
		// finally, compare the two results
		Assert.assertEquals(normalResult, checkpointResult);
	}
	
	private void testInstrumentedResumable(String algorithmName) throws IOException {
		Problem problem = ProblemFactory.getInstance().getProblem("DTLZ2_2");
		NondominatedPopulation referenceSet = ProblemFactory.getInstance().getReferenceSet("DTLZ2_2");
		long seed = PRNG.nextLong();
		
		// first, run the algorithm normally
		PRNG.setSeed(seed);
		Algorithm algorithm = AlgorithmFactory.getInstance().getAlgorithm(algorithmName, new TypedProperties(), problem);
		InstrumentedAlgorithm<?> instrumentedAlgorithm = new InstrumentedAlgorithm<>(algorithm);
		instrumentedAlgorithm.registerExtension(Frequency.ofEvaluations(100));
		instrumentedAlgorithm.addCollector(new IndicatorCollector(new Hypervolume(problem, referenceSet)).attach(algorithm));
		
		for (int i = 0; i < STEPS; i++) {
			instrumentedAlgorithm.step();
		}

		ResultSeries normalSeries = instrumentedAlgorithm.getSeries();
		
		// second, run the algorithm using checkpoints
		File file = TempFiles.createFile();
		PRNG.setSeed(seed);

		for (int i = 0; i < STEPS; i++) {
			algorithm = AlgorithmFactory.getInstance().getAlgorithm(algorithmName, new TypedProperties(), problem);
			
			instrumentedAlgorithm = new InstrumentedAlgorithm<>(algorithm);
			instrumentedAlgorithm.registerExtension(Frequency.ofEvaluations(100));
			instrumentedAlgorithm.addCollector(new IndicatorCollector(new Hypervolume(problem, referenceSet)).attach(algorithm));
			
			algorithm.addExtension(new CheckpointExtension(file, Frequency.ofIterations(1)));
			algorithm.step();
		}
		
		ResultSeries checkpointSeries = instrumentedAlgorithm.getSeries();

		// finally, compare the two series
		Assert.assertEquals(normalSeries.getDefinedProperties(), checkpointSeries.getDefinedProperties());
		Assert.assertEquals(normalSeries.size(), checkpointSeries.size());
		
		for (IndexedResult normalResult : normalSeries) {
			IndexedResult checkpointResult = checkpointSeries.at(normalResult.getIndex());
			Assert.assertEquals(normalResult.getProperties(), checkpointResult.getProperties());
		}
	}
	
	private static class TestAlgorithmFactory extends AlgorithmFactory {

		@Override
		public synchronized Algorithm getAlgorithm(String name, TypedProperties properties, Problem problem) {
			if (name.equalsIgnoreCase("EpsilonProgressContinuation")) {
				Initialization initialization = new RandomInitialization(problem);
	
				NondominatedSortingPopulation population = new NondominatedSortingPopulation(
						new ParetoDominanceComparator());
	
				EpsilonBoxDominanceArchive archive = new EpsilonBoxDominanceArchive(
						DefaultEpsilons.getInstance().getEpsilons(problem));
	
				TournamentSelection selection = new TournamentSelection(2, new ChainedComparator(
						new ParetoDominanceComparator(),
						new CrowdingComparator()));
	
				Variation variation = OperatorFactory.getInstance().getVariation(null, new TypedProperties(), problem);
	
				NSGAII algorithm = new NSGAII(problem, 100, population, archive, selection, variation, initialization);
				algorithm.addExtension(new EpsilonProgressContinuationExtension(100, 100, 4.0, 100, 10000, new UniformSelection(), new UM(1.0)));
				return algorithm;
			} else {
				return super.getAlgorithm(name, properties, problem);
			}
		}
		
	}

}
