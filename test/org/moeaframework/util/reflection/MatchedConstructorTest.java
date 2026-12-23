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

public class MatchedConstructorTest {
	
	@Test
	public void test() throws NoSuchMethodException, InstantiationException, InvocationTargetException {
		MatchedConstructor<TestReflectionClass> match = MatchedConstructor.of(TestReflectionClass.class);
		Assert.assertNotNull(match);
		Assert.assertEquals(TestReflectionClass.class.getDeclaredConstructor(), match.getConstructor());
		Assert.assertInstanceOf(TestReflectionClass.class, match.invoke());
		
		match = MatchedConstructor.of(TestReflectionClass.class, 5);
		Assert.assertNotNull(match);
		Assert.assertEquals(TestReflectionClass.class.getDeclaredConstructor(int.class), match.getConstructor());
		Assert.assertInstanceOf(TestReflectionClass.class, match.invoke());
		
		match = MatchedConstructor.of(TestReflectionClass.class, "5");
		Assert.assertNull(match);
	}
	
}