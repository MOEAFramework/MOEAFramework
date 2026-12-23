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

import java.util.stream.IntStream;

@SuppressWarnings("unused")
public class TestReflectionClass {
	
	public TestReflectionClass() {
		super();
	}
	
	public TestReflectionClass(int x) {
		
	}
	
	public void publicMethodNoArgs() {
		
	}
	
	public int publicMethodInt(int x) {
		return x;
	}
	
	public double publicMethodDouble(double x) {
		return x;
	}
	
	public String publicMethodString(String x) {
		return x;
	}
	
	protected int protectedMethodInt(int x) {
		return x;
	}
	
	private int privateMethodInt(int x) {
		return x;
	}
	
	public static int staticMethodInt(int x) {
		return x;
	}
	
	public int duplicateName(int x) {
		return x;
	}
	
	public double duplicateName(double x) {
		return x;
	}

	public double primitiveChoiceFloat(float x) {
		return x;
	}

	public double primitiveChoiceFloat(double x) {
		return x;
	}

	public long primitiveChoiceLong(long x) {
		return x;
	}

	public long primitiveChoiceLong(float x) {
		return (long)x;
	}
	
	public int varArgs(int... xs) {
		return IntStream.of(xs).sum();
	}
	
}