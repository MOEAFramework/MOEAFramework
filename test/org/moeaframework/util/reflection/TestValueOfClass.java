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

import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;

public class TestValueOfClass {
	
	private final String value;
	
	public TestValueOfClass(String value) {
		super();
		this.value = value;
	}
	
	public String getValue() {
		return value;
	}
	
	public static TestValueOfClass valueOf(String value) {
		return new TestValueOfClass(value);
	}
	
	@Override
	public int hashCode() {
		return new HashCodeBuilder()
				.append(value)
				.toHashCode();
	}

	@Override
	public boolean equals(Object obj) {
		if (obj == this) {
			return true;
		} else if ((obj == null) || (obj.getClass() != getClass())) {
			return false;
		} else {
			TestValueOfClass rhs = (TestValueOfClass)obj;
			
			return new EqualsBuilder()
					.append(value, rhs.value)
					.isEquals();
		}
	}
	
}