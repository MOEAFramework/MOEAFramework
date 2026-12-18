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

import java.io.BufferedOutputStream;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.net.URI;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.Objects;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Predicate;
import java.util.stream.Stream;

import org.apache.commons.io.FileUtils;
import org.apache.commons.io.function.IOFunction;
import org.moeaframework.analysis.store.Blob;
import org.moeaframework.analysis.store.Container;
import org.moeaframework.analysis.store.DataStore;
import org.moeaframework.analysis.store.DataStoreException;
import org.moeaframework.analysis.store.Intent;
import org.moeaframework.analysis.store.Reference;
import org.moeaframework.analysis.store.TransactionalOutputStream;
import org.moeaframework.analysis.store.TransactionalWriter;
import org.moeaframework.core.Defined;
import org.moeaframework.core.Settings;
import org.moeaframework.core.TypedProperties;

/**
 * Data store backed by the local file system.  If the data store already exists, the settings are loaded from a
 * manifest file and arguments passed to the constructor are ignored.
 * <p>
 * The layout of containers and blobs on the file system are managed by a {@link FileMap}, which defaults to
 * {@link HierarchicalFileMap} if not specified.
 */
public class FileSystemDataStore implements DataStore {

	private final Path root;

	private final Lock mkdirLock;

	private FileMap fileMap;

	private Intent intent;

	/**
	 * Constructs a default file system data store at the specified directory.
	 * 
	 * @param root the root directory
	 * @throws DataStoreException if an error occurred accessing the data store
	 */
	public FileSystemDataStore(File root) {
		this(root.toPath());
	}

	/**
	 * Constructs a default file system data store at the specified directory.
	 * 
	 * @param root the root directory
	 * @throws DataStoreException if an error occurred accessing the data store
	 */
	public FileSystemDataStore(Path root) {
		this(root, new HierarchicalFileMap());
	}

	/**
	 * Constructs a default file system data store at the specified directory.
	 * 
	 * @param root the root directory
	 * @param fileMap the file map used when creating a new data store; otherwise the map is read from the manifest
	 * @throws DataStoreException if an error occurred accessing the data store
	 */
	public FileSystemDataStore(File root, FileMap fileMap) {
		this(root.toPath(), fileMap);
	}

	/**
	 * Constructs a hierarchical file system data store at the specified directory.
	 * 
	 * @param root the root directory
	 * @param fileMap the file map used when creating a new data store; otherwise the map is read from the manifest
	 * @throws DataStoreException if an error occurred accessing the data store
	 */
	public FileSystemDataStore(Path root, FileMap fileMap) {
		super();
		this.root = root;
		this.mkdirLock = new ReentrantLock();
		this.fileMap = fileMap;
		this.intent = Intent.READ_WRITE;
		
		tryLoadManifest();
	}

	@Override
	public Container getContainer(Reference key) {
		return new FileSystemContainer(key);
	}

	@Override
	public Stream<Container> streamContainers() throws DataStoreException {
		try {
			if (!Files.exists(root)) {
				return Stream.empty();
			}
			
			return Files.walk(root)
					.skip(1)
					.filter(Files::isDirectory)
					.map(path -> {
						Path referenceFile = path.resolve(FileMap.REFERENCE_FILENAME);

						if (!Files.exists(referenceFile)) {
							return null;
						}

						try (FileReader reader = new FileReader(referenceFile.toFile())) {
							TypedProperties properties = new TypedProperties();
							properties.load(reader);
							return (Container)new FileSystemContainer(Reference.of(properties));
						} catch (FileNotFoundException e) {
							return null;
						} catch (IOException e) {
							throw new DataStoreException("Failed while loading " + referenceFile, e);
						}
					})
					.filter(Objects::nonNull);
		} catch (IOException e) {
			throw new DataStoreException("Failed while listing containers", e);
		}
	}

	@Override
	public URI getURI() {
		return root.toUri();
	}
	
	@Override
	public Intent getIntent() throws DataStoreException {
		return intent;
	}
	
	@Override
	public void setIntent(Intent intent) throws DataStoreException {
		this.intent = intent;
		writeManifest();
	}
	
	@Override
	public boolean exists() throws DataStoreException {
		return Files.exists(root.resolve(FileMap.MANIFEST_FILENAME));
	}
	
	@Override
	public boolean delete() throws DataStoreException {
		checkWriteIntent();
		
		if (!exists()) {
			return false;
		}

		try (Stream<Container> stream = streamContainers()) {
			stream.toList().forEach(Container::delete);
		}
		
		getRootContainer().delete();
		
		try {
			Files.deleteIfExists(root.resolve(FileMap.MANIFEST_FILENAME));
		} catch (IOException e) {
			throw new DataStoreException("Failed to delete the manifest", e);
		}
		
		return true;
		
	}
	
	/**
	 * Creates the underlying, physical data store.  Data stores are automatically created when writing a blob, so
	 * an explicit call to create is not required.
	 * 
	 * @throws DataStoreException if an error occurred accessing the data store
	 */
	public void create() throws DataStoreException {
		if (!exists()) {
			writeManifest();
		}
	}

	/**
	 * Creates all directories, including any missing parents, for the specified path.
	 * 
	 * @param path the directory path
	 * @throws IOException if an I/O error occurred
	 */
	private void mkdirs(Path path) throws IOException {
		if (Files.exists(path)) {
			return;
		}

		// Use lock as concurrent mkdirs on the same path can fail
		try {
			mkdirLock.lock();
			Files.createDirectories(path);
		} finally {
			mkdirLock.unlock();
		}
	}

	/**
	 * Checks if write operations are permitted and, if not, raises a security exception.
	 * 
	 * @throws SecurityException if write operations are not permitted
	 */
	private void checkWriteIntent() {
		if (intent != null && !intent.equals(Intent.READ_WRITE)) {
			throw new SecurityException("Write operation not permitted, data store is read-only");
		}
	}

	/**
	 * Creates a temporary file and passes it to {@code open}, which opens the transactional stream or writer that
	 * later commits or rolls back the temporary file.  If {@code open} fails, the temporary file is deleted since there
	 * is no stream or writer to clean it up.
	 * 
	 * @param <T> the type of stream or writer
	 * @param open function that opens the stream or writer given the temporary file
	 * @return the opened stream or writer
	 * @throws IOException if an I/O error occurred
	 */
	private <T> T openWithTempFile(IOFunction<Path, T> open) throws IOException {
		Path temp = Files.createTempFile("datastore", null);
		
		try {
			return open.apply(temp);
		} catch (IOException | RuntimeException e) {
			try {
				Files.deleteIfExists(temp);
			} catch (IOException | RuntimeException suppressed) {
				e.addSuppressed(suppressed);
			}
			
			throw e;
		}
	}

	private boolean tryLoadManifest() throws DataStoreException {
		try {
			Path path = root.resolve(FileMap.MANIFEST_FILENAME);

			if (Files.exists(path)) {
				TypedProperties manifest = new TypedProperties();

				try (FileReader reader = new FileReader(path.toFile())) {
					manifest.load(reader);
				}

				fileMap = Defined.createInstance(FileMap.class, manifest.getString("fileMap"));
				intent = manifest.getEnum("intent", Intent.class, Intent.READ_WRITE);
				return true;
			} else {
				return false;
			}
		} catch (IOException e) {
			throw new DataStoreException("Failed while loading manifest", e);
		}
	}
	
	private void writeManifest() throws DataStoreException {
		try {
			Path path = root.resolve(FileMap.MANIFEST_FILENAME);
			mkdirs(path.getParent());

			TypedProperties manifest = new TypedProperties();
			manifest.setInt("version", Settings.getMajorVersion());
			manifest.setString("fileMap", fileMap.getDefinition());
			manifest.setEnum("intent", intent);

			try (FileWriter writer = new FileWriter(path.toFile())) {
				manifest.save(writer);
			}
		} catch (IOException e) {
			throw new DataStoreException("Failed while writing manifest", e);
		}
	}

	class FileSystemContainer implements Container {

		private final Reference reference;

		public FileSystemContainer(Reference reference) {
			super();
			this.reference = reference;
		}

		@Override
		public DataStore getDataStore() {
			return FileSystemDataStore.this;
		}

		@Override
		public Reference getReference() {
			return reference;
		}

		@Override
		public Blob getBlob(String name) {
			return new FileSystemBlob(reference, name);
		}

		@Override
		public void create() throws DataStoreException {
			checkWriteIntent();
			
			if (!FileSystemDataStore.this.exists()) {
				FileSystemDataStore.this.create();
			}

			try {
				Path container = fileMap.mapContainer(root, reference);
				mkdirs(container);

				Path dest = container.resolve(FileMap.REFERENCE_FILENAME);

				if (!Files.exists(dest)) {
					try (TransactionalFileWriter writer = openWithTempFile(
							temp -> new TransactionalFileWriter(temp.toFile(), dest.toFile()))) {
						TypedProperties properties = new TypedProperties();

						for (String field : reference.fields()) {
							properties.setString(field, reference.get(field));
						}

						properties.save(writer);
						writer.commit();
					}
				}
			} catch (IOException e) {
				throw DataStoreException.wrap(e, this);
			}
		}

		@Override
		public boolean exists() throws DataStoreException {
			try {
				Path container = fileMap.mapContainer(root, reference);
				Path referenceFile = container.resolve(FileMap.REFERENCE_FILENAME);

				return Files.exists(referenceFile) || reference.isRoot();
			} catch (IOException e) {
				throw DataStoreException.wrap(e, this);
			}
		}

		@Override
		public boolean delete() throws DataStoreException {
			checkWriteIntent();
			
			try {
				Path container = fileMap.mapContainer(root, reference);
				Path referenceFile = container.resolve(FileMap.REFERENCE_FILENAME);

				if (Files.exists(referenceFile) || reference.isRoot()) {
					if (hasSubdirectories(container)) {
						try (Stream<Blob> stream = streamBlobs()) {
							stream.forEach(Blob::delete);
						}

						Files.deleteIfExists(referenceFile);
					} else {
						FileUtils.deleteDirectory(container.toFile());
						cleanTree(container.getParent());
					}

					return true;
				}

				return false;
			} catch (IOException e) {
				throw DataStoreException.wrap(e, this);
			}
		}

		private void cleanTree(Path path) throws IOException {
			while (path != null && path.startsWith(root) && Files.exists(path) && isEmpty(path)) {
				Files.delete(path);
				path = path.getParent();
			}
		}
		
		/**
		 * Returns {@code true} if the directory contains at least one sub-directory.
		 */
		private boolean hasSubdirectories(Path directory) throws IOException {
			try (Stream<Path> stream = Files.list(directory)) {
				return stream.anyMatch(Files::isDirectory);
			}
		}
		
		/**
		 * Returns {@code true} if the directory is empty.
		 */
		private boolean isEmpty(Path directory) throws IOException {
			try (DirectoryStream<Path> stream = Files.newDirectoryStream(directory)) {
				return !stream.iterator().hasNext();
			}
		}

		@Override
		public Stream<Blob> streamBlobs() throws DataStoreException {
			try {
				Path container = fileMap.mapContainer(root, reference);

				if (!Files.exists(container)) {
					return Stream.empty();
				}

				// The file names are the escaped form of the blob names, so convert back to the logical name.  Hidden
				// files, such as the reference file, are filtered first since they are never used to store blobs.
				return Files.list(container)
						.filter(Predicate.not(Files::isDirectory))
						.map(x -> x.getFileName().toString())
						.filter(x -> x.charAt(0) != '.')
						.map(FileMap::unescapeFilename)
						.map(this::getBlob);
			} catch (IOException e) {
				throw DataStoreException.wrap(e, this);
			}
		}

	}

	class FileSystemBlob implements Blob {

		private final Reference reference;

		private final String name;

		public FileSystemBlob(Reference reference, String name) {
			super();
			this.reference = reference;
			this.name = name;
		}

		@Override
		public String getName() {
			return name;
		}

		@Override
		public Container getContainer() {
			return new FileSystemContainer(reference);
		}

		@Override
		public boolean exists() throws DataStoreException {
			try {
				return Files.exists(fileMap.mapBlob(root, reference, name));
			} catch (IOException e) {
				throw DataStoreException.wrap(e, this);
			}
		}

		@Override
		public boolean delete() throws DataStoreException {
			checkWriteIntent();
			
			try {
				return Files.deleteIfExists(fileMap.mapBlob(root, reference, name));
			} catch (IOException e) {
				throw DataStoreException.wrap(e, this);
			}
		}
		
		@Override
		public long size() throws DataStoreException {
			try {
				return Files.size(fileMap.mapBlob(root, reference, name));
			} catch (IOException e) {
				throw DataStoreException.wrap(e, this);
			}
		}

		@Override
		public Instant lastModified() throws DataStoreException {
			try {
				return Files.getLastModifiedTime(fileMap.mapBlob(root, reference, name)).toInstant();
			} catch (IOException e) {
				throw DataStoreException.wrap(e, this);
			}
		}

		@Override
		public Reader openReader() throws DataStoreException {
			try {
				return new FileReader(fileMap.mapBlob(root, reference, name).toFile());
			} catch (IOException e) {
				throw DataStoreException.wrap(e, this);
			}
		}

		@Override
		public InputStream openInputStream() throws DataStoreException {
			try {
				return new FileInputStream(fileMap.mapBlob(root, reference, name).toFile());
			} catch (IOException e) {
				throw DataStoreException.wrap(e, this);
			}
		}

		@Override
		public TransactionalWriter openWriter() throws DataStoreException {
			checkWriteIntent();
			
			try {
				getContainer().create();

				Path dest = fileMap.mapBlob(root, reference, name);
				return openWithTempFile(temp -> new TransactionalFileWriter(temp.toFile(), dest.toFile()));
			} catch (IOException e) {
				throw DataStoreException.wrap(e, this);
			}
		}

		@Override
		public TransactionalOutputStream openOutputStream() throws DataStoreException {
			checkWriteIntent();
			
			try {
				getContainer().create();

				Path dest = fileMap.mapBlob(root, reference, name);
				return openWithTempFile(temp -> new TransactionalFileOutputStream(temp.toFile(), dest.toFile()));
			} catch (IOException e) {
				throw DataStoreException.wrap(e, this);
			}
		}

	}

	class TransactionalFileOutputStream extends TransactionalOutputStream {

		private final File tempFile;

		private final File destFile;

		TransactionalFileOutputStream(File tempFile, File destFile) throws IOException {
			super(new BufferedOutputStream(new FileOutputStream(tempFile)));
			this.tempFile = tempFile;
			this.destFile = destFile;
		}

		@Override
		protected void doCommit() throws IOException {
			Files.move(tempFile.toPath(), destFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
		}

		@Override
		protected void doRollback() throws IOException {
			tempFile.delete();
		}

	}

	class TransactionalFileWriter extends TransactionalWriter {

		private final File tempFile;

		private final File destFile;

		TransactionalFileWriter(File tempFile, File destFile) throws IOException {
			super(new BufferedWriter(new FileWriter(tempFile)));
			this.tempFile = tempFile;
			this.destFile = destFile;
		}

		@Override
		protected void doCommit() throws IOException {
			Files.move(tempFile.toPath(), destFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
		}

		@Override
		protected void doRollback() throws IOException {
			tempFile.delete();
		}

	}

}
