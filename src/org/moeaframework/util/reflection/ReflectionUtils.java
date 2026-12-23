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
import java.lang.reflect.Method;
import java.util.Arrays;

import org.apache.commons.lang3.reflect.MethodUtils;

/**
 * Invokes constructors and methods using Java reflection with expanded type matching, including:
 * <ol>
 *   <li>Widening for boxed numbers (e.g., Integer => Long or Float => Double)
 *   <li>Floating-point expansion for boxed numbers (e.g., Integer => Float)
 *   <li>Automatic string conversion for classes implementing static {@code valueOf} and {@code toString} methods
 * </ol>
 * Ambiguous matches are rejected rather than selecting a candidate based on declaration order or a numeric heuristic.
 */
public class ReflectionUtils {
	
	private ReflectionUtils() {
		super();
	}
	
	/**
	 * Checks if a method is defined outside of the {@link Object} class, either declared in the referenced class or
	 * any superclass.
	 * 
	 * @param cls the class
	 * @param methodName the method name
	 * @param parameterTypes the parameter types, if any, the method accepts
	 * @return {@code true} if the method is implemented; {@code false} otherwise
	 */
	public static boolean isImplemented(Class<?> cls, String methodName, Class<?>... parameterTypes) {
		Method method = MethodUtils.getMatchingMethod(cls, methodName, parameterTypes);
		
		if (method == null) {
			return false;
		}
		
		return method.getDeclaringClass() != Object.class;
	}

	/**
	 * Invokes the class constructor matching the given arguments.
	 * 
	 * @param <T> the class type
	 * @param cls the class
	 * @param args the arguments passed to the constructor
	 * @return the new instance
	 * @throws NoSuchMethodException if no constructor matched the arguments
	 * @throws InstantiationException if the class could not be instantiated
	 * @throws InvocationTargetException if an exception was thrown by the constructor
	 */
	public static <T> T invokeConstructor(Class<T> cls, Object... args) throws NoSuchMethodException,
	InstantiationException, InvocationTargetException {
		MatchedConstructor<T> constructor = MatchedConstructor.of(cls, args);

		if (constructor == null) {
			throw new NoSuchMethodException("No constructor found in class " +
					cls.getName() + " with parameters matching " + Arrays.toString(args));
		}

		return constructor.invoke();
	}

	/**
	 * Invokes an instance method matching the given arguments.
	 * 
	 * @param instance the instance
	 * @param methodName the method name
	 * @param args the arguments passed to the method
	 * @return the return value of the method, or {@code null} for void
	 * @throws NoSuchMethodException if no method matched the name or arguments
	 * @throws InvocationTargetException if an exception was thrown by the method
	 */
	public static Object invokeMethod(Object instance, String methodName, Object... args) throws NoSuchMethodException,
	InvocationTargetException {
		MatchedMethod<?> method = MatchedMethod.of(instance.getClass(), instance, methodName, args);

		if (method == null) {
			throw new NoSuchMethodException("No method '" + methodName + "' found in class " +
					instance.getClass().getName() + " with parameters matching " + Arrays.toString(args));
		}

		return method.invoke();
	}

	/**
	 * Invokes a static method matching the given arguments.
	 * 
	 * @param cls the class
	 * @param methodName the method name
	 * @param args the arguments passed to the method
	 * @return the return value of the method, or {@code null} for void
	 * @throws NoSuchMethodException if no static method matched the name or arguments
	 * @throws InvocationTargetException if an exception was thrown by the method
	 */
	public static Object invokeStaticMethod(Class<?> cls, String methodName, Object... args) throws
	NoSuchMethodException, InvocationTargetException {
		MatchedMethod<?> method = MatchedMethod.of(cls, null, methodName, args);

		if (method == null) {
			throw new NoSuchMethodException("No static method '" + methodName + "' found in class " +
					cls.getName() + " with parameters matching " + Arrays.toString(args));
		}

		return method.invoke();
	}
						
}