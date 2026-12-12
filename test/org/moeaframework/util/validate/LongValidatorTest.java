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
package org.moeaframework.util.validate;

import org.junit.Test;
import org.moeaframework.Assert;

public class LongValidatorTest {
	
	@Test
	public void testValidatorType() {
		Assert.assertInstanceOf(LongValidator.class, Validate.that("foo", 1L));
	}

	@Test
	public void testGreaterThan() {
		Validate.that("foo", 2L).isGreaterThan(1L);
		Assert.assertThrows(IllegalArgumentException.class, () -> Validate.that("foo", 1L).isGreaterThan(1L));
		Assert.assertThrows(IllegalArgumentException.class, () -> Validate.that("foo", 0L).isGreaterThan(1L));
	}
	
	@Test
	public void testGreaterThanOrEqualTo() {
		Validate.that("foo", 1L).isGreaterThanOrEqualTo(1L);
		Validate.that("foo", 2L).isGreaterThanOrEqualTo(1L);
		Assert.assertThrows(IllegalArgumentException.class, () -> Validate.that("foo", 0L).isGreaterThanOrEqualTo(1L));
	}
	
	@Test
	public void testLessThan() {
		Validate.that("foo", 0L).isLessThan(1L);
		Assert.assertThrows(IllegalArgumentException.class, () -> Validate.that("foo", 1L).isLessThan(1L));
		Assert.assertThrows(IllegalArgumentException.class, () -> Validate.that("foo", 2L).isLessThan(1L));
	}
	
	@Test
	public void testLessThanOrEqualTo() {
		Validate.that("foo", 0L).isLessThanOrEqualTo(1L);
		Validate.that("foo", 1L).isLessThanOrEqualTo(1L);
		Assert.assertThrows(IllegalArgumentException.class, () -> Validate.that("foo", 2L).isLessThanOrEqualTo(1L));
	}
	
	@Test
	public void testEqualTo() {
		Validate.that("foo", 0L).isEqualTo(0L);
		Assert.assertThrows(IllegalArgumentException.class, () -> Validate.that("foo", 0L).isEqualTo(1L));
		Assert.assertThrows(IllegalArgumentException.class, () -> Validate.that("foo", 0L).isEqualTo(-1L));
	}
	
	@Test
	public void testNotEqualTo() {
		Validate.that("foo", 0L).isNotEqualTo(1L);
		Validate.that("foo", 0L).isNotEqualTo(-1L);
		Assert.assertThrows(IllegalArgumentException.class, () -> Validate.that("foo", 0L).isNotEqualTo(0L));
	}
	
	@Test
	public void testBetween() {
		Validate.that("foo", 5L).isBetween(5L, 10L);
		Validate.that("foo", 7L).isBetween(5L, 10L);
		Validate.that("foo", 10L).isBetween(5L, 10L);
		Assert.assertThrows(IllegalArgumentException.class, () -> Validate.that("foo", 4L).isBetween(5L, 10L));
		Assert.assertThrows(IllegalArgumentException.class, () -> Validate.that("foo", 11L).isBetween(5L, 10L));
	}
	
	@Test
	public void testDivisibleBy() {
		Validate.that("foo", 10L).isDivisibleBy(5L);
		Assert.assertThrows(IllegalArgumentException.class, () -> Validate.that("foo", 10L).isDivisibleBy(3L));
	}
	
}
