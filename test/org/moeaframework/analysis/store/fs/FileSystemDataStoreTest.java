/* Copyright 2009-2027 David Hadka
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
import java.lang.management.ManagementFactory;
import java.lang.management.OperatingSystemMXBean;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.After;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;
import org.moeaframework.Assert;
import org.moeaframework.TempFiles;
import org.moeaframework.analysis.store.Blob;
import org.moeaframework.analysis.store.BlobNotFoundException;
import org.moeaframework.analysis.store.Container;
import org.moeaframework.analysis.store.DataStoreException;
import org.moeaframework.analysis.store.DataStoreFactory;
import org.moeaframework.analysis.store.Intent;
import org.moeaframework.analysis.store.Reference;

import com.sun.management.UnixOperatingSystemMXBean;

public class FileSystemDataStoreTest {
	
	private File tempDirectory;
	
	private FileSystemDataStore dataStore;
	
	@Before
	public void setUp() throws IOException {
		tempDirectory = TempFiles.createDirectory();
		dataStore = new FileSystemDataStore(tempDirectory);
	}
	
	@After
	public void tearDown() {
		tempDirectory = null;
		dataStore = null;
	}
	
	@Test
	public void test() {
		Reference reference = Reference.of("a", "b");
		Container container = dataStore.getContainer(reference);
		
		Assert.assertNotNull(container);
		Assert.assertFalse(container.exists());
		
		Blob blob = container.getBlob("c");
		
		Assert.assertNotNull(blob);
		Assert.assertFalse(blob.exists());
		
		blob.storeText("foo");
		
		Assert.assertTrue(container.exists());
		Assert.assertTrue(blob.exists());
		
		List<Container> containers = dataStore.listContainers();
		
		Assert.assertSize(1, containers);
		Assert.assertEquals(reference, containers.get(0).getReference());
		
		blob.delete();
		
		Assert.assertTrue(container.exists());
		Assert.assertFalse(blob.exists());
		
		blob.storeText("foo");
		
		Assert.assertTrue(container.exists());
		Assert.assertTrue(blob.exists());
		
		container.delete();
		
		Assert.assertFalse(container.exists());
		Assert.assertFalse(blob.exists());
		
		Assert.assertSize(0, dataStore.listContainers());
	}
	
	@Test
	public void testRootContainer() {
		Container container = dataStore.getRootContainer();
		
		Assert.assertNotNull(container);
		Assert.assertTrue(container.exists());
		
		Blob blob = container.getBlob("c");
		
		Assert.assertNotNull(blob);
		Assert.assertFalse(blob.exists());
		
		blob.storeText("foo");
		
		Assert.assertTrue(container.exists());
		Assert.assertTrue(blob.exists());
		
		blob.delete();
		
		Assert.assertTrue(container.exists());
		Assert.assertFalse(blob.exists());
		
		blob.storeText("foo");
		
		Assert.assertTrue(container.exists());
		Assert.assertTrue(blob.exists());
		
		container.delete();
		
		Assert.assertTrue(container.exists()); // root container always exists even when deleted
		Assert.assertFalse(blob.exists());
	}
	
	@Test
	public void testNestedContainers() {
		Reference reference1 = Reference.of("a", "b");
		
		Container container1 = dataStore.getContainer(reference1);
		container1.create();
		
		Reference reference2 = reference1.with("c", "d");
		
		Container container2 = dataStore.getContainer(reference2);
		container2.create();
		
		Assert.assertSize(2, dataStore.listContainers());
		
		Assert.assertTrue(container1.exists());
		Assert.assertTrue(container2.exists());
		
		dataStore.getRootContainer().delete();
		
		Assert.assertTrue(container1.exists());
		Assert.assertTrue(container2.exists());
		
		container1.delete();
		
		Assert.assertFalse(container1.exists());
		Assert.assertTrue(container2.exists());
		
		container2.delete();
		
		Assert.assertFalse(container1.exists());
		Assert.assertFalse(container2.exists());
		
		Assert.assertSize(0, dataStore.listContainers());
	}
	
	@Test
	public void testURI() {
		Reference reference = Reference.of("foo", "bar").with("hello", "world");
		Container container = dataStore.getContainer(reference);
		Assert.assertStringEndsWith(container.getURI().toString(), "?foo=bar&hello=world");
		
		Blob blob = container.getBlob("baz");
		Assert.assertStringEndsWith(blob.getURI().toString(), "?foo=bar&hello=world&_name=baz");
		
		Blob escapedBlob = container.getBlob("a&b=c?d#e");
		Assert.assertStringEndsWith(escapedBlob.getURI().toString(), "?foo=bar&hello=world&_name=a%26b%3Dc%3Fd%23e");
	}
	
	@Test
	public void testReadOnly() {
		dataStore.setIntent(Intent.READ_ONLY);
		
		Reference reference = Reference.of("a", "b");
		
		Container container = dataStore.getContainer(reference);
		Assert.assertThrows(SecurityException.class, () -> container.create());
		
		Blob blob = container.getBlob("c");
		Assert.assertThrows(SecurityException.class, () -> blob.storeText("foo"));

		Assert.assertThrows(SecurityException.class, () -> blob.delete());
		Assert.assertThrows(SecurityException.class, () -> container.delete());
		Assert.assertThrows(SecurityException.class, () -> dataStore.delete());
		
		dataStore.setIntent(Intent.READ_WRITE);
	}

	@Test
	public void testEscaping() {
		Container container = dataStore.getContainer(Reference.of("a", "b"));
		container.getBlob("a b").storeText("foo");
		
		Assert.assertEquals(Set.of("a b"),
				container.listBlobs().stream().map(Blob::getName).collect(Collectors.toSet()));
		
		Assert.assertTrue(container.getBlob("a b").exists());
		Assert.assertFalse(container.getBlob("a%20b").exists());
		
		container.getBlob("a%20b").storeText("bar");
		
		Assert.assertEquals(Set.of("a b", "a%20b"),
				container.listBlobs().stream().map(Blob::getName).collect(Collectors.toSet()));
		
		Assert.assertTrue(container.getBlob("a b").exists());
		Assert.assertTrue(container.getBlob("a%20b").exists());
		
		Assert.assertEquals("foo", container.getBlob("a b").extractText());
		Assert.assertEquals("bar", container.getBlob("a%20b").extractText());
		
		Assert.assertEquals("foo", DataStoreFactory.getInstance().resolveBlob(container.getBlob("a b").getURI()).extractText());
		Assert.assertEquals("bar", DataStoreFactory.getInstance().resolveBlob(container.getBlob("a%20b").getURI()).extractText());
	}

	@Test
	public void testFileDescriptorLeaks() throws IOException {
		OperatingSystemMXBean os = ManagementFactory.getOperatingSystemMXBean();
		Assume.assumeTrue("Open file descriptor count not available", os instanceof UnixOperatingSystemMXBean);
		UnixOperatingSystemMXBean unixOs = (UnixOperatingSystemMXBean)os;
		
		Reference parent = Reference.of("a", "b");
		
		// warm up so any one-time initialization is not counted
		Container warmup = dataStore.getContainer(parent.with("c", "d"));
		warmup.getBlob("x").storeText("x");
		warmup.delete();
		
		long before = unixOs.getOpenFileDescriptorCount();
		
		Container container = dataStore.getContainer(Reference.of("c", "d"));
		container.getBlob("x").storeText("x");
		container.getBlob("x").extractText();
		container.delete();
		
		Assert.assertThrows(BlobNotFoundException.class, () -> container.getBlob("y").extractText());
		
		for (Blob blob : container.listBlobs()) {
			blob.extractBytes();
		}
		
		Assert.assertThrows(DataStoreException.class, () -> container.getBlob("x").storeFrom(new File("missing")));
		
		dataStore.delete();
		
		long leaked = unixOs.getOpenFileDescriptorCount() - before;
		Assert.assertEquals("Leaked " + leaked + " file descriptors", 0, leaked);
	}

}
