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
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import org.apache.commons.text.translate.AggregateTranslator;
import org.apache.commons.text.translate.CharSequenceTranslator;
import org.apache.commons.text.translate.LookupTranslator;
import org.moeaframework.analysis.store.Reference;
import org.moeaframework.core.Defined;

/**
 * Defines how containers and blobs are mapped to paths on a file system.
 * <p>
 * Since arbitrary names can be used, certain characters are escaped:
 * <ol>
 *   <li>Invalid or reserved characters are escaped by their hex value (e.g., {@code "/"} becomes {@code "%2F"}).  This
 *       also includes whitespace characters.
 *   <li>The character {@code "%"}, if not being used to escape a value, is represented by {@code "%%"}.
 *   <li>Filenames prefixed by {@code "."} or {@code "~"} are escaped.  This prevents file names being interpreted as
 *       hidden or relative file paths.
 * </ol>
 */
public abstract class FileMap implements Defined {
	
	/**
	 * The name of the manifest file, which will be located in the root directory of the data store.
	 */
	public static final String MANIFEST_FILENAME = ".manifest";

	/**
	 * The name of the reference file, which will be located in each container.
	 */
	public static final String REFERENCE_FILENAME = ".reference";
	
	/**
	 * Comparator for case-insensitive matching of paths.
	 */
	static final Comparator<Path> CASE_INSENSITIVE_ORDER = new CaseInsensitivePathComparator();
			
	private static final CharSequenceTranslator FILENAME_TRANSLATOR;
		
	static {
		final Map<String, String> filenameEscapeMap = new HashMap<>();
		filenameEscapeMap.put("%",  "%%");
		filenameEscapeMap.put("\t", "%09");
		filenameEscapeMap.put("\n", "%0A");
		filenameEscapeMap.put("\r", "%0D");
		filenameEscapeMap.put(" ",  "%20");
		filenameEscapeMap.put("\"", "%22");
		filenameEscapeMap.put("*",  "%2A");
		filenameEscapeMap.put("/",  "%2F");
		filenameEscapeMap.put(":",  "%3A");
		filenameEscapeMap.put("<",  "%3C");
		filenameEscapeMap.put(">",  "%3E");
		filenameEscapeMap.put("?",  "%3F");
		filenameEscapeMap.put("\\", "%5C");
		filenameEscapeMap.put("|",  "%7C");
		
		final CharSequenceTranslator prefixTranslator = new CharSequenceTranslator() {

			@Override
			public int translate(CharSequence input, int index, Writer writer) throws IOException {
				if (index != 0) {
					return 0;
				}
				
				if (input.charAt(0) == '.') {
					writer.write("%2E");
					return 1;
				} else if (input.charAt(0) == '~') {
					writer.write("%7E");
					return 1;
				}
				
				return 0;
			}
			
		};
		
		FILENAME_TRANSLATOR = new AggregateTranslator(
				prefixTranslator,
				new LookupTranslator(Collections.unmodifiableMap(filenameEscapeMap)));
	}
	
	/**
	 * Constructs a file map.
	 */
	public FileMap() {
		super();
	}
	
	/**
	 * Returns the path to the container associated with the given reference.
	 * 
	 * @param root the root directory
	 * @param reference the container reference
	 * @return the container path
	 * @throws IOException if an I/O error occurred
	 */
	abstract Path mapContainer(Path root, Reference reference) throws IOException;
	
	/**
	 * Returns the path to the blob associated with the given reference and name.  The default implementation places
	 * the blobs directly inside the container mapped by {@link #mapContainer(Path, Reference)}.
	 * 
	 * @param root the root directory
	 * @param reference the container reference
	 * @param name the blob name
	 * @return the blob path
	 * @throws IOException if an I/O error occurred
	 */
	public Path mapBlob(Path root, Reference reference, String name) throws IOException {
		Path escapedName = Path.of(escapeFilename(name));
		Path containerPath = mapContainer(root, reference);
		Optional<Path> matchingFile = Optional.empty();
		
		if (Files.exists(containerPath)) {
			try (Stream<Path> stream = Files.list(containerPath)) {
				matchingFile = stream
						.map(Path::getFileName)
						.filter(x -> CASE_INSENSITIVE_ORDER.compare(x, escapedName) == 0)
						.findFirst();
			}
		}
		
		return containerPath.resolve(matchingFile.orElse(escapedName));
	}
	
	/**
	 * Returns an escaped file name that is safe on supported systems.
	 * 
	 * @param filename the file name
	 * @return the escaped file name
	 */
	public static String escapeFilename(String filename) {
		return FILENAME_TRANSLATOR.translate(filename);
	}
	
	/**
	 * Inverse of {@link #escapeFilename(String)}, restoring the original filename.
	 * 
	 * @param filename the escaped file name
	 * @return the original file name
	 */
	public static String unescapeFilename(String filename) {
		StringBuilder sb = new StringBuilder(filename.length());
		int i = 0;
		
		while (i < filename.length()) {
			char c = filename.charAt(i);
			
			if (c == '%' && i + 1 < filename.length() && filename.charAt(i + 1) == '%') {
				sb.append('%');
				i += 2;
			} else if (c == '%' && i + 2 < filename.length() && isHexDigit(filename.charAt(i + 1)) &&
					isHexDigit(filename.charAt(i + 2))) {
				sb.append((char)Integer.parseInt(filename.substring(i + 1, i + 3), 16));
				i += 3;
			} else {
				sb.append(c);
				i++;
			}
		}
		
		return sb.toString();
	}
	
	private static boolean isHexDigit(char c) {
		return Character.digit(c, 16) >= 0 && c < 128;
	}

}
