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

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.stream.IntStream;

import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.Test;
import org.moeaframework.Assume;
import org.moeaframework.TempFiles;
import org.moeaframework.util.Iterators;

public class FileMapTest {
	
	private static File tempDirectory;
	
	@BeforeClass
	public static void setUpClass() throws IOException {
		tempDirectory = TempFiles.createDirectory();
	}
	
	@Test
	public void testPrefix() throws IOException {
		Assert.assertEquals("%2E", FileMap.escapeFilename("."));
		Assert.assertEquals("%2E.", FileMap.escapeFilename(".."));
		Assert.assertEquals("%7E", FileMap.escapeFilename("~"));
		Assert.assertEquals("%2Efoo", FileMap.escapeFilename(".foo"));
		Assert.assertEquals("%2E.foo", FileMap.escapeFilename("..foo"));
		Assert.assertEquals("%7Efoo", FileMap.escapeFilename("~foo"));
	}
	
	@Test
	public void testSpecialCases() {
		Assert.assertEquals("a b", FileMap.unescapeFilename("a%20b"));
		Assert.assertEquals("a%20b", FileMap.unescapeFilename("a%%20b"));
		Assert.assertEquals(".foo", FileMap.unescapeFilename("%2Efoo"));
		Assert.assertEquals(".foo", FileMap.unescapeFilename("%2efoo"));
		Assert.assertEquals("..foo", FileMap.unescapeFilename("%2E.foo"));
		Assert.assertEquals("~foo", FileMap.unescapeFilename("%7Efoo"));
		Assert.assertEquals("Foo", FileMap.unescapeFilename("Foo"));
		Assert.assertEquals("%46", FileMap.unescapeFilename("%%46"));
		Assert.assertEquals("%2E", FileMap.unescapeFilename("%%2E"));
		Assert.assertEquals("a/b", FileMap.unescapeFilename("a%2Fb"));
		Assert.assertEquals("a/b", FileMap.unescapeFilename("a%2fb"));
		Assert.assertEquals("", FileMap.unescapeFilename(""));
		
		// anything that is not a valid escape sequence is left alone
		Assert.assertEquals("%", FileMap.unescapeFilename("%"));
		Assert.assertEquals("100%", FileMap.unescapeFilename("100%"));
		Assert.assertEquals("%2", FileMap.unescapeFilename("%2"));
		Assert.assertEquals("%G0", FileMap.unescapeFilename("%G0"));
	}

	@Test
	public void testFilenameOrder() {
		Assert.assertEquals(0, FileMap.CASE_INSENSITIVE_ORDER.compare(Path.of("%2Efoo"), Path.of(FileMap.escapeFilename(".foo"))));
		Assert.assertEquals(0, FileMap.CASE_INSENSITIVE_ORDER.compare(Path.of("%2EFOO"), Path.of(FileMap.escapeFilename(".foo"))));
		Assert.assertEquals(0, FileMap.CASE_INSENSITIVE_ORDER.compare(Path.of("%2efoo"), Path.of(FileMap.escapeFilename(".foo"))));
		Assert.assertEquals(0, FileMap.CASE_INSENSITIVE_ORDER.compare(Path.of("%2efoo"), Path.of("%2Efoo")));
		Assert.assertEquals(0, FileMap.CASE_INSENSITIVE_ORDER.compare(Path.of("%2E"), Path.of(FileMap.escapeFilename("."))));
		Assert.assertEquals(0, FileMap.CASE_INSENSITIVE_ORDER.compare(Path.of("foo"), Path.of("FOO")));
		
		Assert.assertNotEquals(0, FileMap.CASE_INSENSITIVE_ORDER.compare(Path.of("%2Efoo"), Path.of(FileMap.escapeFilename(".bar"))));
		Assert.assertNotEquals(0, FileMap.CASE_INSENSITIVE_ORDER.compare(Path.of("%2Efoo"), Path.of(FileMap.escapeFilename("%2Efoo"))));
		Assert.assertNotEquals(0, FileMap.CASE_INSENSITIVE_ORDER.compare(Path.of("a%2Efoo"), Path.of(FileMap.escapeFilename("a.foo"))));
	}
	
	@Test
	public void testEscaping() throws IOException {
		Iterator<String> it = Iterators.join(
				Iterators.map(IntStream.range(32, 128).iterator(), (c) -> "" + c),
				Iterators.map(IntStream.of(9, 10, 13).iterator(), (c) -> "" + c),
				Iterators.of("%", "%%", "%%%", "%20", "%%20", "a%20b", "100%", "50%%", "%46", "%7E", "%2F", "% 20", "%2", "%G0", "a b%20c", ".%2E", "~%7E"),
				Iterators.of(".", "..", ".foo", "..foo", "~", "~foo", "a.b", "a~b"));
		
		while (it.hasNext()) {
			String filename = it.next();
			assertValidEscaping(filename);
		}
	}
	
	@Test
	public void testEscapingNonAscii() throws IOException {
		String filename = "caf\u00e9";
		
		try {
			Path.of(filename);
		} catch (InvalidPathException e) {
			Assume.assumeNoException("Non-ASCII file names are not supported by this platform", e);
		}
		
		assertValidEscaping(filename);
	}
	
	private void assertValidEscaping(String filename) throws IOException {
		// escaping and unescaping produces the original filename
		Assert.assertEquals(filename, FileMap.unescapeFilename(FileMap.escapeFilename(filename)));
		
		// escaped filename is a valid path
		Path.of(FileMap.escapeFilename(filename));
		
		// escaped filename is a valid file
		Files.writeString(new File(tempDirectory, FileMap.escapeFilename(filename)).toPath(), "test");
	}

}
