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
	public void testInstanceMethod() throws InvocationTargetException {
		MatchedMethod<?> match = MatchedMethod.of(TestReflectionClass.class, new TestReflectionClass(), "publicMethodNoArgs");
		Assert.assertNotNull(match);
		Assert.assertNull(match.invoke());
		
		match = MatchedMethod.of(TestReflectionClass.class, new TestReflectionClass(), "publicMethodInt", 5);
		Assert.assertNotNull(match);
		Assert.assertEquals(5, match.invoke());
		
		match = MatchedMethod.of(TestReflectionClass.class, new TestReflectionClass(), "publicMethodInt", "5");
		Assert.assertNull(match);
		
		match = MatchedMethod.of(TestReflectionClass.class, new TestReflectionClass(), "publicMethodDouble", 5);
		Assert.assertNotNull(match);
		Assert.assertEquals(5.0, match.invoke());
		
		match = MatchedMethod.of(TestReflectionClass.class, new TestReflectionClass(), "publicMethodDouble", 5.0);
		Assert.assertNotNull(match);
		Assert.assertEquals(5.0, match.invoke());
		
		match = MatchedMethod.of(TestReflectionClass.class, new TestReflectionClass(), "publicMethodDouble", "5.0");
		Assert.assertNull(match);
		
		match = MatchedMethod.of(TestReflectionClass.class, new TestReflectionClass(), "publicMethodString", "5");
		Assert.assertNotNull(match);
		Assert.assertEquals("5", match.invoke());
	}
	
	@Test
	public void testProtectedMethod() throws InvocationTargetException {
		MatchedMethod<?> match = MatchedMethod.of(TestReflectionClass.class, new TestReflectionClass(), "protectedMethodInt", 5);
		Assert.assertNotNull(match);
		Assert.assertEquals(5, match.invoke());
	}
	
	@Test
	public void testStaticMethod() throws InvocationTargetException {
		MatchedMethod<?> match = MatchedMethod.of(TestReflectionClass.class, null, "staticMethodInt", 5);
		Assert.assertNotNull(match);
		Assert.assertEquals(5, match.invoke());
	}
	
	@Test
	public void testMainMethod() throws InvocationTargetException {
		MatchedMethod<?> match = MatchedMethod.of(TestReflectionClass.class, null, "main", (Object)new String[0]);
		Assert.assertNotNull(match);
		Assert.assertNull(match.invoke());
	}
	
	@Test
	public void testPrivateMethod() throws InvocationTargetException {
		MatchedMethod<?> match = MatchedMethod.of(TestReflectionClass.class, new TestReflectionClass(), "privateMethodInt", 5);
		Assert.assertNull(match);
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
	public void testDuplicateName() throws InvocationTargetException {
		MatchedMethod<?> match = MatchedMethod.of(TestReflectionClass.class, new TestReflectionClass(), "duplicateName", 5);
		Assert.assertNotNull(match);
		Assert.assertEquals(5, match.invoke());
		
		match = MatchedMethod.of(TestReflectionClass.class, new TestReflectionClass(), "duplicateName", "5");
		Assert.assertNull(match);
		
		match = MatchedMethod.of(TestReflectionClass.class, new TestReflectionClass(), "duplicateName", 5L);
		Assert.assertNotNull(match);
		Assert.assertEquals(5.0, match.invoke());
		
		match = MatchedMethod.of(TestReflectionClass.class, new TestReflectionClass(), "duplicateName", 5.0f);
		Assert.assertNotNull(match);
		Assert.assertEquals(5.0, match.invoke());
		
		match = MatchedMethod.of(TestReflectionClass.class, new TestReflectionClass(), "duplicateName", 5.0);
		Assert.assertNotNull(match);
		Assert.assertEquals(5.0, match.invoke());
		
		match = MatchedMethod.of(TestReflectionClass.class, new TestReflectionClass(), "duplicateName", "5.0");
		Assert.assertNull(match);
	}

	@Test
	public void testPrimitiveOverloadChoice() throws InvocationTargetException {
		MatchedMethod<?> match = MatchedMethod.of(TestReflectionClass.class, new TestReflectionClass(),
				"primitiveChoiceFloat", 5L);
		Assert.assertNotNull(match);
		Assert.assertEquals(float.class, match.getMethod().getParameterTypes()[0]);
		Assert.assertEquals(5.0, match.invoke());

		match = MatchedMethod.of(TestReflectionClass.class, new TestReflectionClass(),
				"primitiveChoiceLong", 5);
		Assert.assertNotNull(match);
		Assert.assertEquals(long.class, match.getMethod().getParameterTypes()[0]);
		Assert.assertEquals(5L, match.invoke());
	}
	
	@Test
	public void testVarArgs() throws InvocationTargetException {
		MatchedMethod<?> match = MatchedMethod.of(TestReflectionClass.class, new TestReflectionClass(), "varArgs", 1, 2, 3);
		Assert.assertNotNull(match);
		Assert.assertEquals(6, match.invoke());
		
		match = MatchedMethod.of(TestReflectionClass.class, new TestReflectionClass(), "varArgs");
		Assert.assertNotNull(match);
		Assert.assertEquals(0, match.invoke());
		
		match = MatchedMethod.of(TestReflectionClass.class, new TestReflectionClass(), "varArgs", "1", "2", "3");
		Assert.assertNull(match);
		
		match = MatchedMethod.of(TestReflectionClass.class, new TestReflectionClass(), "varArgs", "1", "2.5", "3");
		Assert.assertNull(match);
	}
	
}