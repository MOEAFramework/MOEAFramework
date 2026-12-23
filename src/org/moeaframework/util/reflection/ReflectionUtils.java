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

import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Executable;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Parameter;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import org.apache.commons.lang3.ClassUtils;
import org.apache.commons.lang3.reflect.MethodUtils;
import org.moeaframework.core.FrameworkException;

/**
 * Collection of utility methods using Java's reflection API to provide dynamic type conversion and method invocation.
 * <p>
 * <strong>Caution:</strong> this allows numeric widening and {@code valueOf} conversions beyond exact Java
 * reflection matching.
 * <p>
 * Specifically, this allows:
 * <ol>
 *   <li>Widening numbers (e.g., Integer => Long or Float => Double)
 *   <li>Floating-point expansion (e.g., Integer => Double)
 *   <li>ValueOf conversion for classes implementing a static {@code valueOf} method
 * </ol>
 * <p>
 * This can result in ambiguity regarding which method or constructor matches a given set of arguments.  For instance,
 * a custom conversion may match several overloads.  Ambiguous matches are rejected rather than selecting a candidate
 * based on declaration order or a numeric heuristic.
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
	 * @return {@code true} if the method is implemented; {@code false} otherwise
	 */
	public static boolean isImplemented(Class<?> cls, String methodName) {
		return MethodUtils.getMatchingMethod(cls, methodName).getDeclaringClass() != Object.class;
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
	
	static class MatchedConstructor<T> {
		
		private final Class<T> cls;
				
		private final Constructor<?> constructor;
		
		private final MatchedParameter<?, ?>[] parameters;
		
		public MatchedConstructor(Class<T> cls, Constructor<?> constructor, MatchedParameter<?, ?>[] parameters) {
			super();
			this.cls = cls;
			this.constructor = constructor;
			this.parameters = parameters;
		}

		public Constructor<?> getConstructor() {
			return constructor;
		}
		
		public MatchedParameter.ConversionPhase getConversionPhase() {
			return Stream.of(parameters).map(MatchedParameter::getConversionPhase)
					.max(Comparator.naturalOrder()).orElse(MatchedParameter.ConversionPhase.EXACT_REFERENCE);
		}

		public int getWideningRank() {
			return Stream.of(parameters).mapToInt(MatchedParameter::getWideningRank).sum();
		}
		
		public T invoke() throws InstantiationException, InvocationTargetException {
			try {
				return cls.cast(constructor.newInstance(Stream.of(parameters).map(p -> p.getCastValue()).toArray()));
			} catch (IllegalAccessException e) {
				// Should not occur since we filter by accessibility?
				throw new FrameworkException("Unable to reflexively access constructor", e);
			}
		}
		
		private static <T> MatchedConstructor<T> tryMatch(Class<T> cls, Constructor<?> constructor, Object... args) {
			MatchedParameter<?, ?>[] matchedParameters = MatchedParameter.tryMatchParameters(constructor, args);
			return matchedParameters != null ? new MatchedConstructor<>(cls, constructor, matchedParameters) : null;
		}
		
		public static <T> MatchedConstructor<T> of(Class<T> cls, Object... args) {
			// Typing here is a bit odd since getDeclaredConstructors() returns the generic type ? instead of T.  We
			// thus track the class and perform a cast before returning the new instance.
			List<MatchedConstructor<T>> matches = Stream.of(cls.getDeclaredConstructors())
					.filter(constructor -> constructor.canAccess(null))
					.map(constructor -> tryMatch(cls, constructor, args))
					.filter(Objects::nonNull)
					.toList();

			if (matches.isEmpty()) {
				return null;
			}

			MatchedParameter.ConversionPhase conversionPhase = matches.stream()
					.map(MatchedConstructor::getConversionPhase)
					.min(Comparator.naturalOrder())
					.orElse(MatchedParameter.ConversionPhase.EXACT_REFERENCE);
			matches = matches.stream()
					.filter(match -> match.getConversionPhase() == conversionPhase)
					.toList();

			int wideningRank = matches.stream().mapToInt(MatchedConstructor::getWideningRank).min().orElse(0);
			matches = matches.stream()
					.filter(match -> match.getWideningRank() == wideningRank)
					.toList();

			if (matches.size() != 1) {
				return null;
			}

			return matches.get(0);
		}
		
	}
	
	static class MatchedMethod<T> {
		
		private final T instance;
		
		private final Method method;
		
		private final MatchedParameter<?, ?>[] parameters;
		
		public MatchedMethod(T instance, Method method, MatchedParameter<?, ?>[] parameters) {
			super();
			this.instance = instance;
			this.method = method;
			this.parameters = parameters;
		}
		
		public T getInstance() {
			return instance;
		}
		
		public Method getMethod() {
			return method;
		}
		
		public MatchedParameter.ConversionPhase getConversionPhase() {
			return Stream.of(parameters).map(MatchedParameter::getConversionPhase)
					.max(Comparator.naturalOrder()).orElse(MatchedParameter.ConversionPhase.EXACT_REFERENCE);
		}

		public int getWideningRank() {
			return Stream.of(parameters).mapToInt(MatchedParameter::getWideningRank).sum();
		}
		
		public Object invoke() throws InvocationTargetException {
			try {
				return method.invoke(instance, Stream.of(parameters).map(p -> p.getCastValue()).toArray());
			} catch (IllegalAccessException e) {
				// Should not occur since we filter by accessibility?
				throw new FrameworkException("Unable to reflexively access method", e);
			}
		}
		
		private static <T> MatchedMethod<T> tryMatch(T instance, Method method, Object... args) {
			MatchedParameter<?, ?>[] matchedParameters = MatchedParameter.tryMatchParameters(method, args);
			return matchedParameters != null ? new MatchedMethod<>(instance, method, matchedParameters) : null;
		}
		
		public static <T> MatchedMethod<T> of(Class<?> cls, T instance, String methodName, Object... args) {
			List<MatchedMethod<T>> matches = Stream.of(cls.getDeclaredMethods())
					.filter(method -> method.getName().equals(methodName))
					.filter(method -> instance == null ^ !Modifier.isStatic(method.getModifiers()))
					.filter(method -> method.canAccess(instance))
					.map(method -> tryMatch(instance, method, args))
					.filter(Objects::nonNull)
					.toList();

			if (matches.isEmpty()) {
				if (cls.getSuperclass() == null) {
					return null;
				} else {
					return of(cls.getSuperclass(), instance, methodName, args);
				}
			}

			MatchedParameter.ConversionPhase conversionPhase = matches.stream()
					.map(MatchedMethod::getConversionPhase)
					.min(Comparator.naturalOrder())
					.orElse(MatchedParameter.ConversionPhase.EXACT_REFERENCE);
			matches = matches.stream()
					.filter(match -> match.getConversionPhase() == conversionPhase)
					.toList();

			int wideningRank = matches.stream().mapToInt(MatchedMethod::getWideningRank).min().orElse(0);
			matches = matches.stream()
					.filter(match -> match.getWideningRank() == wideningRank)
					.toList();

			if (matches.size() != 1) {
				return null;
			}

			return matches.get(0);
		}
		
	}
	
	static class MatchedParameter<T, R> {

		enum ConversionPhase {
			EXACT_REFERENCE,
			EXACT_PRIMITIVE,
			WIDENING,
			VALUEOF
		}

		private final T originalValue;

		private final R castValue;

		private final ConversionPhase conversionPhase;

		private final int wideningRank;

		private MatchedParameter(T originalValue, R castValue, ConversionPhase conversionPhase, int wideningRank) {
			super();
			this.originalValue = originalValue;
			this.castValue = castValue;
			this.conversionPhase = conversionPhase;
			this.wideningRank = wideningRank;
		}

		public T getOriginalValue() {
			return originalValue;
		}

		public R getCastValue() {
			return castValue;
		}

		public ConversionPhase getConversionPhase() {
			return conversionPhase;
		}

		public int getWideningRank() {
			return wideningRank;
		}

		private MatchedParameter<T, R> withConversion(ConversionPhase conversionPhase) {
			return new MatchedParameter<T, R>(originalValue, castValue, conversionPhase, wideningRank);
		}

		@Override
		public String toString() {
			StringBuilder sb = new StringBuilder();
			sb.append(getClass().getSimpleName());
			sb.append("(");

			if (originalValue instanceof String) {
				sb.append("\"");
				sb.append(originalValue);
				sb.append("\"");
			} else {
				sb.append(originalValue);
			}

			sb.append(")");
			return sb.toString();
		}

		public static MatchedParameter<?, ?>[] tryMatchParameters(Executable executable, Object... args) {
			Parameter[] parameters = executable.getParameters();
			MatchedParameter<?, ?>[] matchedParameters = new MatchedParameter<?, ?>[parameters.length];
			boolean isVarArgs = executable.isVarArgs();

			if ((isVarArgs && args.length < parameters.length - 1) || (!isVarArgs && args.length != parameters.length)) {
				return null;
			}

			for (int i = 0; i < parameters.length; i++) {
				Parameter parameter = parameters[i];

				if (parameter.getType().isPrimitive() && i < args.length &&
						(i != parameters.length - 1 || !isVarArgs) && args[i] == null) {
					return null;
				}

				if (isVarArgs && i == parameters.length - 1) {
					Object array = Array.newInstance(parameters[i].getType().getComponentType(), args.length - i);
					ConversionPhase conversionPhase = ConversionPhase.EXACT_REFERENCE;

					for (int j = i; j < args.length; j++) {
						if (parameter.getType().getComponentType().isPrimitive() && args[j] == null) {
							return null;
						}

						MatchedParameter<?, ?> matchedVarArgsParameter = of(args[j],
								ClassUtils.primitiveToWrapper(parameter.getType().getComponentType()));

						if (matchedVarArgsParameter == null) {
							return null;
						}

						if (matchedVarArgsParameter.getConversionPhase().compareTo(conversionPhase) > 0) {
							conversionPhase = matchedVarArgsParameter.getConversionPhase();
						}
						Array.set(array, j - i, matchedVarArgsParameter.getCastValue());
					}

					matchedParameters[i] = new MatchedParameter<>(array, array, conversionPhase, 0);
				} else {
					MatchedParameter<?, ?> matchedParameter = of(args[i],
							ClassUtils.primitiveToWrapper(parameter.getType()));

					if (matchedParameter == null) {
						return null;
					}

					if (parameter.getType().isPrimitive() &&
							matchedParameter.getConversionPhase() == ConversionPhase.EXACT_REFERENCE) {
						matchedParameter = matchedParameter.withConversion(ConversionPhase.EXACT_PRIMITIVE);
					}

					matchedParameters[i] = matchedParameter;
				}
			}

			return matchedParameters;
		}

		public static <T, R> MatchedParameter<T, R> of(T originalValue, Class<R> toClass) {
			if (toClass == null || originalValue == null) {
				if (toClass != null && originalValue == null && !toClass.isPrimitive()) {
					return new MatchedParameter<T, R>(null, null, ConversionPhase.EXACT_REFERENCE, 0);
				}

				return null;
			}

			if (originalValue instanceof Byte || originalValue instanceof Short) {
				return null;
			}

			if (toClass.equals(Byte.class) || toClass.equals(Short.class) || toClass.equals(Character.class)) {
				return null;
			}

			Object castValue = originalValue;
			ConversionPhase conversionPhase = ConversionPhase.EXACT_REFERENCE;
			int wideningRank = 0;

			try {
				if (toClass.isInstance(castValue)) {
					// Exact type match.
				} else if (Double.class.equals(toClass) && castValue instanceof Number value) {
					double doubleValue = value.doubleValue();
					conversionPhase = ConversionPhase.WIDENING;
					castValue = doubleValue;
					wideningRank = value instanceof Integer ? 3 : value instanceof Long ? 2 : 1;
				} else if (Float.class.equals(toClass) && castValue instanceof Number value &&
						!(castValue instanceof Double)) {
					float floatValue = value.floatValue();
					conversionPhase = ConversionPhase.WIDENING;
					castValue = floatValue;
					wideningRank = value instanceof Integer ? 2 : 1;
				} else if (Long.class.equals(toClass) &&
						castValue instanceof Integer value) {
					long longValue = value.longValue();
					castValue = longValue;
					conversionPhase = ConversionPhase.WIDENING;
					wideningRank = 1;
				} else if (castValue instanceof String && isPrimitiveWrapperType(toClass)) {
					return null;
				} else if (castValue instanceof String string) {
					try {
						castValue = MethodUtils.invokeStaticMethod(toClass, "valueOf", string);
						conversionPhase = ConversionPhase.VALUEOF;
					} catch (IllegalAccessException | IllegalArgumentException | InvocationTargetException |
							NoSuchMethodException | SecurityException e) {
						return null;
					}
				} else {
					return null;
				}
			} catch (NumberFormatException e) {
				return null;
			}

			try {
				return new MatchedParameter<T, R>(originalValue, toClass.cast(castValue),
						conversionPhase, wideningRank);
			} catch (ClassCastException e) {
				return null;
			}
		}

		private static boolean isPrimitiveWrapperType(Class<?> type) {
			return Integer.class.equals(type) || Long.class.equals(type) ||
					Float.class.equals(type) || Double.class.equals(type) ||
					Boolean.class.equals(type);
		}
	}
						
}