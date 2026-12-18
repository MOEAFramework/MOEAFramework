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
import java.nio.file.Path;

import org.junit.Test;
import org.moeaframework.Assert;
import org.moeaframework.TempFiles;
import org.moeaframework.analysis.store.Container;
import org.moeaframework.analysis.store.Reference;

public class HashFileMapTest {
	
	@Test
	public void testCaseSensitivity() throws IOException {
		File tempDirectory = TempFiles.createDirectory();
		HashFileMap fileMap = new HashFileMap(2);
		
		Reference reference1 = Reference.of("a", "b");
		Path blobPath1 = fileMap.mapBlob(tempDirectory.toPath(), reference1, "c");
		
		Files.createDirectories(blobPath1.getParent());
		Files.createFile(blobPath1);
		
		Reference reference2 = Reference.of("A", "B");
		Path blobPath2 = fileMap.mapBlob(tempDirectory.toPath(), reference2, "C");
		
		Assert.assertEquals(blobPath1, blobPath2);
	}

	@Test
	public void testDistinctReferencesMapToDistinctContainers() throws IOException {
		Path path = TempFiles.createDirectory().toPath();
		HashFileMap fileMap = new HashFileMap(2);
		
		Assert.assertNotEquals(
				fileMap.mapContainer(path, Reference.of("a", "bc")),
				fileMap.mapContainer(path, Reference.of("ab", "c")));
	}
	
	@Test
	public void testDistinctReferencesDoNotShareData() throws IOException {
		FileSystemDataStore dataStore = new FileSystemDataStore(TempFiles.createDirectory(), new HashFileMap(2));
		
		Container container1 = dataStore.getContainer(Reference.of("a", "bc"));
		Container container2 = dataStore.getContainer(Reference.of("ab", "c"));
		
		container1.getBlob("x").storeText("first");
		Assert.assertFalse(container2.exists());
		Assert.assertFalse(container2.getBlob("x").exists());
		
		container2.getBlob("x").storeText("second");
		
		Assert.assertEquals("first", container1.getBlob("x").extractText());
		Assert.assertEquals("second", container2.getBlob("x").extractText());
		Assert.assertSize(2, dataStore.listContainers());
	}

}
