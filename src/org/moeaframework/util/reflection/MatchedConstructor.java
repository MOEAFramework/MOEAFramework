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

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import org.moeaframework.core.FrameworkException;

class MatchedConstructor<T> {
	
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