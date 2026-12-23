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
package org.moeaframework.util.reflection;

import org.junit.Test;
import org.moeaframework.Assert;

public class MatchedParameterTest {
	
	@Test
	public void testTypeConversion() {
		test(false, Integer.class, null);
		test(5, Integer.class, 5);
		test(5L, Integer.class, null);
		test(5.0f, Integer.class, null);
		test(5.0, Integer.class, null);
		test("5", Integer.class, null);

		test(false, Long.class, null);
		test(5, Long.class, 5L);
		test(5L, Long.class, 5L);
		test(5.0f, Integer.class, null);
		test(5.0, Integer.class, null);
		test("5", Long.class, null);

		test(false, Float.class, null);
		test(5, Float.class, 5.0f);
		test(5L, Float.class, 5.0f);
		test(5.0f, Float.class, 5.0f);
		test(5.0, Float.class, null);
		test("5", Float.class, null);

		test(false, Double.class, null);
		test(5, Double.class, 5.0);
		test(5L, Double.class, 5.0);
		test(5.0f, Double.class, 5.0);
		test(5.0, Double.class, 5.0);
		test("5", Double.class, null);
		
		test(false, String.class, null);
		test(5, String.class, null);
		test(5L, String.class, null);
		test(5.0f, String.class, null);
		test(5.0, String.class, null);
		test("5", String.class, "5");
		
		test(true, Boolean.class, true);
		test(false, Boolean.class, false);
		test("true", Boolean.class, null);
		test("false", Boolean.class, null);
		test("true", String.class, "true");
		test("false", String.class, "false");
	}
	
	@Test
	public void testUnsupportedTypes() {
		test(5, Byte.class, null);
		test(5, Short.class, null);
		test(5, Character.class, null);
		
		test((byte)5, Byte.class, null);
		test((byte)5, Short.class, null);
		test((byte)5, Character.class, null);
		test((byte)5, Integer.class, null);
		
		test((short)5, Byte.class, null);
		test((short)5, Short.class, null);
		test((short)5, Character.class, null);
		test((short)5, Integer.class, null);
		
		test('5', Byte.class, null);
		test('5', Short.class, null);
		test('5', Character.class, null);
		test('5', Integer.class, null);
	}
	
	@Test
	public void testSpecialCases() {
		test(Float.POSITIVE_INFINITY, Float.class, Float.POSITIVE_INFINITY);
		test(Float.NEGATIVE_INFINITY, Float.class, Float.NEGATIVE_INFINITY);
		test(Double.POSITIVE_INFINITY, Float.class, null);
		test(Double.NEGATIVE_INFINITY, Float.class, null);
		test(Float.POSITIVE_INFINITY, Double.class, Double.POSITIVE_INFINITY);
		test(Float.NEGATIVE_INFINITY, Double.class, Double.NEGATIVE_INFINITY);
		test(Double.POSITIVE_INFINITY, Double.class, Double.POSITIVE_INFINITY);
		test(Double.NEGATIVE_INFINITY, Double.class, Double.NEGATIVE_INFINITY);

		test(Float.NaN, Float.class, Float.NaN);
		test(Double.NaN, Float.class, null);
		test(Float.NaN, Double.class, Double.NaN);
		test(Double.NaN, Double.class, Double.NaN);
	}
	
	@Test
	public void testValueOf() {
		test(false, TestValueOfClass.class, null);
		test(5, TestValueOfClass.class, null);
		test(5L, TestValueOfClass.class, null);
		test(5.0f, TestValueOfClass.class, null);
		test(5.0, TestValueOfClass.class, null);
		test("test", TestValueOfClass.class, new TestValueOfClass("test"));
	}
	
	public <L, R> void test(L originalValue, Class<R> expectedType, R expectedValue) {
		MatchedParameter<L, R> match = MatchedParameter.of(originalValue, expectedType); 
		
		if (expectedValue == null) {
			Assert.assertNull(match);
		} else {
			Assert.assertNotNull(match);
			Assert.assertEquals(originalValue, match.getOriginalValue());
			Assert.assertEquals(expectedValue, match.getCastValue());
		}
	}
	
}