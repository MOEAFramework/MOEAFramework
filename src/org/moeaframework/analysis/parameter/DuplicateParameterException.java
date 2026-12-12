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
package org.moeaframework.analysis.parameter;

/**
 * An exception indicating the parameter already exists in the parameter set.
 */
public class DuplicateParameterException extends InvalidParameterException {

	private static final long serialVersionUID = -6839401452844041881L;

	/**
	 * Constructs a new exception indicating the parameter already exists.
	 * 
	 * @param parameterName the name of the parameter
	 */
	public DuplicateParameterException(String parameterName) {
		super(parameterName, "a parameter with the same name already exists");
	}

}
