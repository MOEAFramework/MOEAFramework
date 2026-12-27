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
package org.moeaframework.util.statistics;

import org.junit.Test;
import org.moeaframework.Assert;
import org.moeaframework.TestEnvironment;
import org.moeaframework.core.PRNG;

public class MannWhitneyUTestTest {

	/**
	 * Test from Sheskin (2004) in Chapter 12.
	 */
	@Test
	public void testExample1() {
		MannWhitneyUTest test = new MannWhitneyUTest();
		test.addAll(new double[] { 11, 1, 0, 2, 0 }, 0);
		test.addAll(new double[] { 11, 11, 5, 8, 4 }, 1);

		Assert.assertFalse(test.test(0.05));
	}

	/**
	 * This is the Tortoise vs. Hare example from
	 * <a href="http://en.wikipedia.org/wiki/Mann%E2%80%93Whitney_U"> Wikipedia</a>
	 */
	@Test
	public void testExample2() {
		MannWhitneyUTest test = new MannWhitneyUTest();

		for (int i = 0; i <= 8; i++) {
			test.add(i, 0);
		}

		for (int i = 9; i <= 18; i++) {
			test.add(i, 1);
		}

		for (int i = 19; i <= 28; i++) {
			test.add(i, 0);
		}

		for (int i = 29; i <= 37; i++) {
			test.add(i, 1);
		}

		Assert.assertTrue(test.test(0.05));
		Assert.assertEquals(100, test.lastU, TestEnvironment.LOW_PRECISION);
	}
	
	/**
	 * Commons Math 3.0 introduced their own MannWhitneyUTest class.  The Commons Math implementation only supports the
	 * normal approximation for the U statistic, and will be inaccurate with small sample sizes.
	 */
	@Test
	public void testCommonsMath() {
		double[] d1 = new double[100];
		double[] d2 = new double[100];
		
		for (int i = 0; i < 100; i++) {
			d1[i] = PRNG.nextGaussian(10.0, 5.0);
			d2[i] = PRNG.nextGaussian(11.0, 6.0);
		}
		
		MannWhitneyUTest test1 = new MannWhitneyUTest();
		test1.addAll(d1, 0);
		test1.addAll(d2, 1);
		test1.test(0.05);
		double u1 = test1.lastU;
		
		org.apache.commons.math3.stat.inference.MannWhitneyUTest test2 =
				new org.apache.commons.math3.stat.inference.MannWhitneyUTest();
		double u2 = test2.mannWhitneyU(d1, d2);
		
		Assert.assertEquals(100*100 - u2, u1, TestEnvironment.HIGH_PRECISION);
	}
	
	@Test
	public void testAllEqual() {
		MannWhitneyUTest test = new MannWhitneyUTest();
		test.addAll(new double[] { 10, 10, 10, 10, 10 }, 0);
		test.addAll(new double[] { 10, 10, 10, 10, 10 }, 1);

		Assert.assertFalse(test.test(0.05));
		Assert.assertFalse(test.test(0.01));
	}

	/**
	 * With more than 20 samples, the normal approximation must be two-tailed, the same as the tables used for smaller
	 * samples.  The two-tailed critical value for alpha=0.05 is 1.96 and for alpha=0.10 is 1.645.
	 */
	@Test
	public void testNormalApproximationIsTwoTailed() {
		// U = 325, z = -1.85, p = 0.065
		MannWhitneyUTest test1 = createShiftedSamples(30, 4.5);
		Assert.assertFalse(test1.test(0.05));
		Assert.assertEquals(325, test1.lastU, TestEnvironment.HIGH_PRECISION);
		Assert.assertTrue(test1.test(0.10));

		// U = 300, z = -2.22, p = 0.027
		MannWhitneyUTest test2 = createShiftedSamples(30, 5.5);
		Assert.assertTrue(test2.test(0.05));
		Assert.assertEquals(300, test2.lastU, TestEnvironment.HIGH_PRECISION);
		Assert.assertFalse(test2.test(0.01));
	}

	private MannWhitneyUTest createShiftedSamples(int n, double shift) {
		MannWhitneyUTest test = new MannWhitneyUTest();

		for (int i = 0; i < n; i++) {
			test.add(i, 0);
			test.add(i + shift, 1);
		}

		return test;
	}

}
