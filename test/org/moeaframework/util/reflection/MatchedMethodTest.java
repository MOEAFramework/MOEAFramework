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

public class MatchedMethodTest {
	
	@Test
	public void testNoArgs() throws NoSuchMethodException, InvocationTargetException {
		final String methodName = "publicMethodNoArgs";
		final Class<?> classType = TestReflectionClass.class;
		final Object classInstance = new TestReflectionClass();
		
		MatchedMethod<?> match = MatchedMethod.of(classType, classInstance, methodName);
		assertMethod(match, "publicMethodNoArgs");
		Assert.assertNull(match.invoke());
		
		match = MatchedMethod.of(classType, classInstance, methodName, 5);
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, (Object)null);
		Assert.assertNull(match);
	}
	
	@Test
	public void testPublicMethodInt() throws NoSuchMethodException, InvocationTargetException {
		final String methodName = "publicMethodInt";
		final Class<?> classType = TestReflectionClass.class;
		final Object classInstance = new TestReflectionClass();
		
		MatchedMethod<?> match = MatchedMethod.of(classType, classInstance, methodName);
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, (byte)5);
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, (short)5);
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, 5);
		assertMethod(match, methodName, int.class);
		Assert.assertEquals(5, match.invoke());
		
		match = MatchedMethod.of(classType, classInstance, methodName, 5L);
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, 5.0f);
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, 5.0);
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, "");
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, "5");
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, '5');
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, false);
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, (Object)null);
		Assert.assertNull(match);
	}
		
	@Test
	public void testPublicMethodDouble() throws NoSuchMethodException, InvocationTargetException {
		final String methodName = "publicMethodDouble";
		final Class<?> classType = TestReflectionClass.class;
		final Object classInstance = new TestReflectionClass();
		
		MatchedMethod<?> match = MatchedMethod.of(classType, classInstance, methodName);
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, (byte)5);
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, (short)5);
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, 5);
		assertMethod(match, methodName, double.class);
		Assert.assertEquals(5.0, match.invoke());
		
		match = MatchedMethod.of(classType, classInstance, methodName, 5L);
		assertMethod(match, methodName, double.class);
		Assert.assertEquals(5.0, match.invoke());
		
		match = MatchedMethod.of(classType, classInstance, methodName, 5.0f);
		assertMethod(match, methodName, double.class);
		Assert.assertEquals(5.0, match.invoke());
		
		match = MatchedMethod.of(classType, classInstance, methodName, 5.0);
		assertMethod(match, methodName, double.class);
		Assert.assertEquals(5.0, match.invoke());
		
		match = MatchedMethod.of(classType, classInstance, methodName, "");
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, "5");
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, '5');
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, false);
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, (Object)null);
		Assert.assertNull(match);
	}
	
	@Test
	public void testPublicMethodString() throws NoSuchMethodException, InvocationTargetException {
		final String methodName = "publicMethodString";
		final Class<?> classType = TestReflectionClass.class;
		final Object classInstance = new TestReflectionClass();
		
		MatchedMethod<?> match = MatchedMethod.of(classType, classInstance, methodName);
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, (byte)5);
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, (short)5);
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, 5);
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, 5L);
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, 5.0f);
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, 5.0);
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, "");
		assertMethod(match, methodName, String.class);
		Assert.assertEquals("", match.invoke());
		
		match = MatchedMethod.of(classType, classInstance, methodName, "5");
		assertMethod(match, methodName, String.class);
		Assert.assertEquals("5", match.invoke());
		
		match = MatchedMethod.of(classType, classInstance, methodName, '5');
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, false);
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, (Object)null);
		assertMethod(match, methodName, String.class);
		Assert.assertEquals(null, match.invoke());
	}
	
	@Test
	public void testProtectedMethod() throws NoSuchMethodException, InvocationTargetException {
		MatchedMethod<?> match = MatchedMethod.of(TestReflectionClass.class, new TestReflectionClass(), "protectedMethodInt", 5);
		assertMethod(match, "protectedMethodInt", int.class);
		Assert.assertEquals(5, match.invoke());
	}
	
	@Test
	public void testPrivateMethod() throws NoSuchMethodException, InvocationTargetException {
		MatchedMethod<?> match = MatchedMethod.of(TestReflectionClass.class, new TestReflectionClass(), "privateMethodInt", 5);
		assertMethod(match, "privateMethodInt", int.class);
		Assert.assertEquals(5, match.invoke());
	}
	
	@Test
	public void testStaticMethod() throws NoSuchMethodException, InvocationTargetException {
		MatchedMethod<?> match = MatchedMethod.of(TestReflectionClass.class, null, "staticMethodInt", 5);
		assertMethod(match, "staticMethodInt", int.class);
		Assert.assertEquals(5, match.invoke());
	}
	
	@Test
	public void testMainMethod() throws NoSuchMethodException, InvocationTargetException {
		MatchedMethod<?> match = MatchedMethod.of(TestReflectionClass.class, null, "main", (Object)new String[0]);
		assertMethod(match, "main", String[].class);
		Assert.assertNull(match.invoke());
	}
	
	@Test
	public void testNoMatchingName() throws InvocationTargetException {
		MatchedMethod<?> match = MatchedMethod.of(TestReflectionClass.class, new TestReflectionClass(), "foo", 5);
		Assert.assertNull(match);
	}
	
	@Test
	public void testIncorrectModifier() throws InvocationTargetException {
		MatchedMethod<?> match = MatchedMethod.of(TestReflectionClass.class, null, "publicMethodInt", 5);
		Assert.assertNull(match);
		
		match = MatchedMethod.of(TestReflectionClass.class, new TestReflectionClass(), "staticMethodInt", 5);
		Assert.assertNull(match);
	}
	
	@Test
	public void testOverloadedMethod() throws NoSuchMethodException, InvocationTargetException {
		final String methodName = "overloadedMethod";
		final Class<?> classType = TestReflectionClass.class;
		final Object classInstance = new TestReflectionClass();
		
		MatchedMethod<?> match = MatchedMethod.of(classType, classInstance, methodName);
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, (byte)5);
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, (short)5);
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, 5);
		assertMethod(match, methodName, int.class);
		Assert.assertEquals(5, match.invoke());
		
		match = MatchedMethod.of(classType, classInstance, methodName, 5L);
		assertMethod(match, methodName, double.class);
		Assert.assertEquals(5.0, match.invoke());
		
		match = MatchedMethod.of(classType, classInstance, methodName, 5.0f);
		assertMethod(match, methodName, double.class);
		Assert.assertEquals(5.0, match.invoke());
		
		match = MatchedMethod.of(classType, classInstance, methodName, 5.0);
		assertMethod(match, methodName, double.class);
		Assert.assertEquals(5.0, match.invoke());
		
		match = MatchedMethod.of(classType, classInstance, methodName, "");
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, "5");
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, '5');
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, false);
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, (Object)null);
		Assert.assertNull(match);
	}
	
	@Test
	public void testVarArgs() throws NoSuchMethodException, InvocationTargetException {
		final String methodName = "varArgs";
		final Class<?> classType = TestReflectionClass.class;
		final Object classInstance = new TestReflectionClass();
		
		MatchedMethod<?> match = MatchedMethod.of(classType, classInstance, methodName);
		assertMethod(match, "varArgs", int[].class);
		Assert.assertEquals(0, match.invoke());
		
		match = MatchedMethod.of(classType, classInstance, methodName, 1, 2, 3);
		assertMethod(match, "varArgs", int[].class);
		Assert.assertEquals(6, match.invoke());
		
		match = MatchedMethod.of(classType, classInstance, methodName, 1L, 2L, 3L);
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, "1", "2", "3");
		Assert.assertNull(match);
		
		match = MatchedMethod.of(classType, classInstance, methodName, (Object)null);
		Assert.assertNull(match);
	}
	
	private static void assertMethod(MatchedMethod<?> match, String name, Class<?>... parameterTypes)
			throws NoSuchMethodException {
		Assert.assertNotNull(match);
		Assert.assertEquals(TestReflectionClass.class.getDeclaredMethod(name, parameterTypes), match.getMethod());
	}
	
}