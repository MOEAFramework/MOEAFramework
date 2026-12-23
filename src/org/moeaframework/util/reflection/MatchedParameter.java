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
import java.lang.reflect.Executable;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Parameter;

import org.apache.commons.lang3.ClassUtils;
import org.apache.commons.lang3.reflect.MethodUtils;

class MatchedParameter<T, R> {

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