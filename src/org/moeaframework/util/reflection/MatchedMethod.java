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
import java.lang.reflect.Modifier;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import org.moeaframework.core.FrameworkException;

class MatchedMethod<T> {
	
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