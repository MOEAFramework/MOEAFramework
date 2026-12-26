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
package org.moeaframework.core.objective;

import org.junit.Test;
import org.moeaframework.Assert;
import org.moeaframework.TestEnvironment;

public class NormalizedObjectiveTest {
	
	@Test
	public void testCopy() {
		NormalizedObjective expected = new NormalizedObjective(null, 0.25);
		NormalizedObjective actual = expected.copy();
		
		Assert.assertNotSame(expected, actual);
		Assert.assertNull(actual.getName());
		Assert.assertEquals(expected.getValue(), actual.getValue(), TestEnvironment.HIGH_PRECISION);
	}
	
	@Test
	public void testCopyWithName() {
		NormalizedObjective expected = new NormalizedObjective("foo", 0.25);
		NormalizedObjective actual = expected.copy();
		
		Assert.assertNotSame(expected, actual);
		Assert.assertEquals(expected.getName(), actual.getName());
		Assert.assertEquals(expected.getValue(), actual.getValue(), TestEnvironment.HIGH_PRECISION);
	}
	
	@Test
	public void testEquals() {
		NormalizedObjective expected = new NormalizedObjective();
		Assert.assertEquals(expected, expected);
		
		NormalizedObjective copy = expected.copy();
		Assert.assertEquals(expected, copy);
		
		copy.setValue(5.0);
		Assert.assertNotEquals(expected, copy);
		
		Assert.assertEquals(new NormalizedObjective("foo"), new NormalizedObjective("foo"));
		Assert.assertNotEquals(new NormalizedObjective("foo"), new NormalizedObjective("bar"));
	}
	
	@Test
	public void testGetCanonicalValue() {
		Assert.assertEquals(1.0, new NormalizedObjective().withValue(1.0).getCanonicalValue());
		Assert.assertEquals(-1.0, new NormalizedObjective().withValue(-1.0).getCanonicalValue());
	}
	
	@Test
	public void testCompareTo() {
		Assert.assertEquals(-1, new NormalizedObjective().withValue(1.0).compareTo(new NormalizedObjective().withValue(2.0)));
		Assert.assertEquals(0, new NormalizedObjective().withValue(1.0).compareTo(new NormalizedObjective().withValue(1.0)));
		Assert.assertEquals(1, new NormalizedObjective().withValue(2.0).compareTo(new NormalizedObjective().withValue(1.0)));
	}
	
	@Test(expected = IllegalArgumentException.class)
	public void testCompareToDifferentType() {
		new NormalizedObjective().withValue(1.0).compareTo(Minimize.value().withValue(2.0));
	}
	
	@Test(expected = UnsupportedOperationException.class)
	public void testNormalize() {
		new NormalizedObjective().normalize(0.0, 1.0);
	}
	
	@Test(expected = UnsupportedOperationException.class)
	public void testGetEpsilonIndex() {
		new NormalizedObjective().withValue(0.0).getEpsilonIndex(0.5);
	}
	
	@Test(expected = UnsupportedOperationException.class)
	public void testGetEpsilonDistance() {
		new NormalizedObjective().withValue(0.0).getEpsilonDistance(0.5);
	}
	
	@Test
	public void testDistanceTo() {
		Assert.assertEquals(0.0, new NormalizedObjective().withValue(0.0).distanceTo(0.0));
		Assert.assertEquals(0.5, new NormalizedObjective().withValue(0.0).distanceTo(0.5));
		Assert.assertEquals(0.5, new NormalizedObjective().withValue(0.0).distanceTo(-0.5));
	}
	
	@Test
	public void testIdeal() {
		Assert.assertEquals(0.0, Objective.ideal(new NormalizedObjective().withValue(0.0), new NormalizedObjective().withValue(0.0)).getValue());
		Assert.assertEquals(0.0, Objective.ideal(new NormalizedObjective().withValue(0.0), new NormalizedObjective().withValue(0.5)).getValue());
		Assert.assertEquals(0.0, Objective.ideal(new NormalizedObjective().withValue(0.5), new NormalizedObjective().withValue(0.0)).getValue());
	}
	
	@Test
	public void testDefinition() {
		Assert.assertEquals("NormalizedObjective", new NormalizedObjective().getDefinition());
		Assert.assertEquals("NormalizedObjective(\"foo\")", new NormalizedObjective("foo").getDefinition());
	}

}
