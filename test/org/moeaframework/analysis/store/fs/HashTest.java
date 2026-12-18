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
package org.moeaframework.analysis.store.fs;

import java.io.IOException;
import java.util.regex.Pattern;

import org.junit.Test;
import org.moeaframework.Assert;
import org.moeaframework.analysis.store.Reference;

public class HashTest {
	
	private static final Pattern REGEX = Pattern.compile("[0-9A-F]{64}", Pattern.CASE_INSENSITIVE);
	
	@Test
	public void testString() throws IOException {
		Assert.assertStringMatches(Hash.of("foo").toString(), REGEX);

		Assert.assertEquals(Hash.of("foo"), Hash.of("foo"));
		Assert.assertEquals(Hash.of("foo").toString(), Hash.of("foo").toString());
		Assert.assertEquals(Hash.of("foo").hashCode(), Hash.of("foo").hashCode());
		
		Assert.assertNotEquals(Hash.of("foo"), Hash.of("bar"));
		Assert.assertNotEquals(Hash.of("foo").toString(), Hash.of("bar").toString());
		Assert.assertNotEquals(Hash.of("foo").hashCode(), Hash.of("bar").hashCode());
	}
	
	@Test
	public void testSerializable() throws IOException {
		Assert.assertStringMatches(Hash.of(1).toString(), REGEX);

		Assert.assertEquals(Hash.of(1), Hash.of(1));
		Assert.assertEquals(Hash.of(1).toString(), Hash.of(1).toString());
		Assert.assertEquals(Hash.of(1).hashCode(), Hash.of(1).hashCode());
		
		Assert.assertNotEquals(Hash.of(1), Hash.of(2));
		Assert.assertNotEquals(Hash.of(1).toString(), Hash.of(2).toString());
		Assert.assertNotEquals(Hash.of(1).hashCode(), Hash.of(2).hashCode());
	}
	
	@Test
	public void testReference() throws IOException {
		Assert.assertStringMatches(Hash.of(Reference.of("a", "b")).toString(), REGEX);
		
		Assert.assertEquals(Hash.of(Reference.of("a", "b")), Hash.of(Reference.of("a", "b")));
		Assert.assertEquals(Hash.of(Reference.of("a", "b")).toString(), Hash.of(Reference.of("a", "b")).toString());
		Assert.assertEquals(Hash.of(Reference.of("a", "b")).hashCode(), Hash.of(Reference.of("a", "b")).hashCode());
		
		// case insensitivity
		Assert.assertEquals(Hash.of(Reference.of("a", "b")), Hash.of(Reference.of("A", "B")));
		Assert.assertEquals(Hash.of(Reference.of("a", "b")).toString(), Hash.of(Reference.of("A", "B")).toString());
		Assert.assertEquals(Hash.of(Reference.of("a", "b")).hashCode(), Hash.of(Reference.of("A", "B")).hashCode());
		
		// different value
		Assert.assertNotEquals(Hash.of(Reference.of("a", "b")), Hash.of(Reference.of("a", "c")));
		Assert.assertNotEquals(Hash.of(Reference.of("a", "b")).toString(), Hash.of(Reference.of("a", "c")).toString());
		Assert.assertNotEquals(Hash.of(Reference.of("a", "b")).hashCode(), Hash.of(Reference.of("a", "c")).hashCode());
		
		// different key
		Assert.assertNotEquals(Hash.of(Reference.of("a", "b")), Hash.of(Reference.of("c", "b")));
		Assert.assertNotEquals(Hash.of(Reference.of("a", "b")).toString(), Hash.of(Reference.of("c", "b")).toString());
		Assert.assertNotEquals(Hash.of(Reference.of("a", "b")).hashCode(), Hash.of(Reference.of("c", "b")).hashCode());
		
		// key boundaries
		Assert.assertNotEquals(Hash.of(Reference.of("a", "bc")), Hash.of(Reference.of("ab", "c")));
		Assert.assertNotEquals(Hash.of(Reference.of("a", "b").with("c",  "d")), Hash.of(Reference.of("ab", "cd")));
		Assert.assertNotEquals(Hash.of(Reference.of("a", "b").with("c",  "d")), Hash.of(Reference.of("a", "bcd")));
		Assert.assertNotEquals(Hash.of(Reference.of("a", "")), Hash.of(Reference.of("", "a")));
		Assert.assertNotEquals(Hash.of(Reference.of("a", "").with("b", "c")), Hash.of(Reference.of("a", "b").with("c", "")));
		Assert.assertNotEquals(Hash.of(Reference.of("a", "b")), Hash.of(Reference.of("ab", "")));
		
		// delimiter-like characters
		Assert.assertNotEquals(Hash.of(Reference.of("a", "b=c")), Hash.of(Reference.of("a=b", "c")));
		Assert.assertNotEquals(Hash.of(Reference.of("a", "b,c")), Hash.of(Reference.of("a,b", "c")));
		Assert.assertNotEquals(Hash.of(Reference.of("a", "b\u0000c")), Hash.of(Reference.of("a\u0000b", "c")));
		Assert.assertNotEquals(Hash.of(Reference.of("a", "b").with("c", "d")), Hash.of(Reference.of("a", "b\nc=d")));
	}

	@Test
	public void testHashIsStable() {
		Assert.assertEquals("b534ce16ac9c8b36823f39a395ce8e0e3c7ad9605b82b5444f18cadacd217a5d",
				Hash.of(Reference.of("a", "bc")).toString());
		Assert.assertEquals("7be8d4127e9b160043118146271592c84b54a7f88f2ce870c7b951dbbf86b710",
				Hash.of(Reference.of("seed", "5").with("populationSize", "100")).toString());
	}
	
}
