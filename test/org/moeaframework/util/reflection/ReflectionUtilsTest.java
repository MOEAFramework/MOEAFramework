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

import java.lang.reflect.InvocationTargetException;

import org.junit.Test;
import org.moeaframework.Assert;

public class ReflectionUtilsTest {
	
	public static class TestOverridesToStringClass extends TestValueOfClass {
		
		public TestOverridesToStringClass() {
			super("overridden");
		}
		
		@Override
		public String toString() {
			return getValue();
		}
		
	}
	
	@Test
	public void testIsImplemented() {
		Assert.assertFalse(ReflectionUtils.isImplemented(TestValueOfClass.class, "valueOf", Integer.class));
		Assert.assertFalse(ReflectionUtils.isImplemented(TestOverridesToStringClass.class, "valueOf", Integer.class));
		Assert.assertTrue(ReflectionUtils.isImplemented(TestValueOfClass.class, "valueOf", String.class));
		Assert.assertTrue(ReflectionUtils.isImplemented(TestOverridesToStringClass.class, "valueOf", String.class));
		Assert.assertFalse(ReflectionUtils.isImplemented(TestValueOfClass.class, "toString"));
		Assert.assertTrue(ReflectionUtils.isImplemented(TestOverridesToStringClass.class, "toString"));
	}
	
	@Test(expected = NoSuchMethodException.class)
	public void testInvokeConstructorMissing() throws NoSuchMethodException, InvocationTargetException, InstantiationException {
		ReflectionUtils.invokeConstructor(TestReflectionClass.class, 1, 2, 3);
	}
	
	@Test(expected = NoSuchMethodException.class)
	public void testInvokeMethodMissing() throws NoSuchMethodException, InvocationTargetException {
		ReflectionUtils.invokeMethod(new TestReflectionClass(), "missing");
	}
	
	@Test(expected = NoSuchMethodException.class)
	public void testInvokeStaticMethodMissing() throws NoSuchMethodException, InvocationTargetException {
		ReflectionUtils.invokeStaticMethod(TestReflectionClass.class, "missing");
	}
	
}