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
package org.moeaframework.core;

import java.lang.reflect.InvocationTargetException;

import org.moeaframework.util.io.Tokenizer;
import org.moeaframework.util.reflection.ReflectionUtils;

/**
 * Interface for objects that can be defined and reconstructed using a string representation.  The string
 * representation mimics a Java constructor call, such as:
 * <pre>
 *   "Minimize"
 *   "org.moeaframework.core.objective.Minimize"
 *   "LessThan(2.0)"
 *   "org.moeaframework.core.constraint.LessThan(2.0)"
 * </pre>
 * There are a few key differences, including:
 * <ol>
 *   <li>Either the class' simple name or fully-qualified name that includes the package is permitted.  The class
 *       must reside in the same package as the return type in order to use the shorter simple name.
 *   <li>Parenthesis can be omitted if using the no-arg constructor.
 *   <li>Strings must be enclosed in quotes.
 *   <li>Numbers are represented as numeric literals and are widened to match the constructor parameter type.  Note
 *       that byte, short, and char are not supported since those types are not common in this library.
 *   <li>Non-primitive type parsing is supported using the {@code valueOf} and {@code toString} methods.
 * </ol>
 * While we recommend only using primitive types for the constructor arguments, other types may be specified using
 * a quoted string and a static {@code valueOf(String)} method.  These types should throw
 * {@link IllegalArgumentException} if the supplied string is not compatible with the type.
 */
public interface Defined {

	/**
	 * Returns the string representation, or definition, of this object.
	 * 
	 * @return the definition
	 */
	public String getDefinition();
	
	/**
	 * Trims off the package name if the instance is contained within the same package as the parent.
	 * 
	 * @param <T> the type
	 * @param parentType the parent type, which if {@code null} will always produce a fully-qualified class name
	 * @param instanceType the instance type
	 * @return the relative class name
	 */
	private static <T> String toClassName(Class<T> parentType, Class<? extends T> instanceType) {
		String name = instanceType.getName();
		String prefix = parentType == null ? "" : parentType.getPackageName() + ".";
		
		if (name.startsWith(prefix)) {
			name = name.substring(prefix.length());
		}
				
		return name;
	}
	
	/**
	 * Creates a string representation the displays the type but indicates it is not supported.
	 * 
	 * @param instanceType the instance type
	 * @return the string representation
	 */
	public static String createUnsupportedDefinition(Class<?> instanceType) {
		return createUnsupportedDefinition(null, instanceType);
	}
	
	/**
	 * Creates a string representation the displays the type but indicates it is not supported.
	 * 
	 * @param <T> the type
	 * @param parentType the parent type, which if {@code null} will always produce a fully-qualified class name
	 * @param instanceType the instance type
	 * @return the string representation
	 */
	public static <T> String createUnsupportedDefinition(Class<T> parentType, Class<? extends T> instanceType) {
		return "!" + toClassName(parentType, instanceType);
	}
	
	/**
	 * Creates a string representation based on the given parent and instance type along with the constructor
	 * arguments.
	 * 
	 * @param instanceType the instance type
	 * @param arguments the arguments, if any, passed to the constructor
	 * @return the string representation
	 */
	public static String createDefinition(Class<?> instanceType, Object... arguments) {
		return createDefinition(null, instanceType, arguments);
	}
	
	/**
	 * Creates a string representation based on the given parent and instance type along with the constructor
	 * arguments.
	 * 
	 * @param <T> the type
	 * @param parentType the parent type, which if {@code null} will always produce a fully-qualified class name
	 * @param instanceType the instance type
	 * @param arguments the arguments, if any, passed to the constructor
	 * @return the string representation
	 */
	public static <T> String createDefinition(Class<T> parentType, Class<? extends T> instanceType,
			Object... arguments) {
		StringBuilder sb = new StringBuilder();
		
		Tokenizer tokenizer = new Tokenizer();
		tokenizer.setDelimiter(',');
		
		sb.append(toClassName(parentType, instanceType));
		
		if (arguments != null && arguments.length > 0) {			
			sb.append("(");
			
			for (int i = 0; i < arguments.length; i++) {
				if (i > 0) {
					sb.append(tokenizer.getDelimiter());
				}
				
				if (arguments[i] == null) {
					sb.append("null");
					continue;
				}

				if (Settings.isVerbose() && !ReflectionUtils.isImplemented(arguments[i].getClass(), "toString")) {
					System.err.println("WARNING: " + arguments[i].getClass() + " does not implement toString()");
				}
				
				String token = tokenizer.escape(arguments[i].toString());
				
				if (arguments[i] instanceof String || isValueOfType(arguments[i].getClass())) {
					token = "\"" + token + "\"";
				}
				
				sb.append(token);
			}
			
			sb.append(")");
		}
		
		return sb.toString();
	}

	private static boolean isValueOfType(Class<?> type) {
		return type != null && !type.isPrimitive() && !(type.equals(String.class)) &&
				!(type.equals(Boolean.class)) && !(type.equals(Character.class)) && !(type.equals(Byte.class)) &&
				!(type.equals(Short.class)) && !(type.equals(Integer.class)) && !(type.equals(Long.class)) &&
				!(type.equals(Float.class)) && !(type.equals(Double.class));
	}
			
	/**
	 * Parses an argument using Java-like literal syntax.
	 * 
	 * @param argument the argument text
	 * @return the parsed value
	 * @throws IllegalArgumentException if the argument is not a supported literal
	 */
	static Object parseArgument(String argument) {
		if (argument.isEmpty()) {
			throw new IllegalArgumentException("Empty arguments are not valid literals");
		}
		
		if (argument.length() >= 2 && argument.startsWith("\"") && argument.endsWith("\"")) {
			return argument.substring(1, argument.length() - 1);
		}

		if (argument.startsWith("\"") || argument.endsWith("\"")) {
			throw new IllegalArgumentException("Strings must be enclosed in quotes");
		}
		
		if ("null".equals(argument)) {
			return null;
		}

		if ("true".equals(argument)) {
			return Boolean.TRUE;
		}

		if ("false".equals(argument)) {
			return Boolean.FALSE;
		}

		if ("NaN".equals(argument)) {
			return Double.NaN;
		}

		if ("Infinity".equals(argument)) {
			return Double.POSITIVE_INFINITY;
		}

		if ("-Infinity".equals(argument)) {
			return Double.NEGATIVE_INFINITY;
		}

		char suffix = Character.toLowerCase(argument.charAt(argument.length() - 1));

		if (suffix == 'f') {
			try {
				return Float.valueOf(argument.substring(0, argument.length() - 1));
			} catch (NumberFormatException e) {
				throw new IllegalArgumentException("Invalid floating-point literal", e);
			}
		}

		if (suffix == 'd') {
			try {
				return Double.valueOf(argument.substring(0, argument.length() - 1));
			} catch (NumberFormatException e) {
				throw new IllegalArgumentException("Invalid floating-point literal", e);
			}
		}

		if (suffix == 'l') {
			try {
				return parseInteger(argument.substring(0, argument.length() - 1), true);
			} catch (NumberFormatException e) {
				throw new IllegalArgumentException("Invalid integer literal", e);
			}
		}

		if (argument.indexOf('.') >= 0 || argument.indexOf('e') >= 0 || argument.indexOf('E') >= 0) {
			try {
				return Double.valueOf(argument);
			} catch (NumberFormatException e) {
				throw new IllegalArgumentException("Invalid floating-point literal", e);
			}
		}

		try {
			return parseInteger(argument, false);
		} catch (NumberFormatException e) {
			throw new IllegalArgumentException("Strings must be enclosed in quotes");
		}
	}

	private static Number parseInteger(String argument, boolean forceLong) {
		int radix = 10;
		String digits = argument;

		if (argument.startsWith("0x") || argument.startsWith("0X")) {
			radix = 16;
			digits = argument.substring(2);
		} else if (argument.startsWith("0b") || argument.startsWith("0B")) {
			radix = 2;
			digits = argument.substring(2);
		} else if (argument.length() > 1 && argument.startsWith("0") && !argument.startsWith("0.") &&
				!argument.startsWith("0e") && !argument.startsWith("0E")) {
			radix = 8;
		}

		long value;

		if (radix == 10) {
			value = Long.parseLong(digits, radix);
		} else {
			value = Long.parseUnsignedLong(digits, radix);
		}

		if (!forceLong && value >= Integer.MIN_VALUE && value <= Integer.MAX_VALUE) {
			return Integer.valueOf((int)value);
		}

		return Long.valueOf(value);
	}

	/**
	 * Reconstructs the object using its string representation produced by {@link #getDefinition()}.
	 * 
	 * @param <T> the type
	 * @param returnType the return type
	 * @param definition the string representation of the object
	 * @return the reconstructed object, or {@code null} if reconstruction is not supported
	 */
	public static <T> T createInstance(Class<T> returnType, String definition) {
		// return if definition is not supported
		if (definition.startsWith("!")) {
			return null;
		}
		
		// split out arguments
		Object[] arguments = new Object[0];
		int startIndex = definition.indexOf('(');
		int endIndex = definition.lastIndexOf(')');
		
		if (startIndex > 0 && endIndex > startIndex) {
			Tokenizer tokenizer = new Tokenizer();
			tokenizer.setDelimiter(',');
			
			String[] tokens = tokenizer.decodeToArray(definition.substring(startIndex + 1, endIndex));
			arguments = new Object[tokens.length];
			
			for (int i = 0; i < tokens.length; i++) {
				try {
					arguments[i] = parseArgument(tokens[i]);
				} catch (IllegalArgumentException e) {
					throw new FrameworkException("Invalid argument '" + tokens[i] + "' in " + definition, e);
				}
			}
			
			definition = definition.substring(0, startIndex);
		}
		
		// convert to a fully-qualified class name
		if (!definition.contains(".")) {
			definition = returnType.getPackageName() + "." + definition;
		}
		
		// locate and instantiate the class
		try {
			Class<?> definitionClass = Class.forName(definition);
			return returnType.cast(ReflectionUtils.invokeConstructor(definitionClass, (Object[])arguments));
		} catch (ClassNotFoundException | NoSuchMethodException | InstantiationException | InvocationTargetException e) {
			throw new FrameworkException("Failed to create " + definition, e);
		}
	}

}