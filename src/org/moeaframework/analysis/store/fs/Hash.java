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

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;

import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;
import org.moeaframework.analysis.store.Reference;
import org.moeaframework.core.FrameworkException;

class Hash {
		
	private static final HexFormat HEX = HexFormat.of();
	
	private final String hashValue;
		
	Hash(MessageDigest messageDigest) {
		super();
		this.hashValue = HEX.formatHex(messageDigest.digest());
	}
	
	@Override
	public String toString() {
		return hashValue;
	}

	@Override
	public int hashCode() {
		return new HashCodeBuilder()
				.append(hashValue)
				.toHashCode();
	}

	@Override
	public boolean equals(Object obj) {
		if (obj == null) {
			return false;
		}

		if (obj == this) {
			return true;
		}

		if (obj.getClass() != getClass()) {
			return false;
		}

		Hash rhs = (Hash)obj;
		return new EqualsBuilder()
				.append(hashValue, rhs.hashValue)
				.isEquals();
	}
	
	private static MessageDigest newMessageDigest() {
		try {
			return MessageDigest.getInstance("SHA-256");
		} catch (NoSuchAlgorithmException e) {
			// This should never fail given SHA-256 is required in all Java implementations...
			throw new FrameworkException("Failed to create SHA-256 message digest", e);
		}
	}
	
	public static Hash of(byte[] data) {
		MessageDigest digest = newMessageDigest();
		digest.update(data);
		return new Hash(digest);
	}
	
	public static Hash of(String data) {
		return of(data.getBytes(StandardCharsets.UTF_8));
	}
	
	public static Hash of(Reference reference) {
		Map<String, String> fields = new TreeMap<>();
		
		for (String field : reference.fields()) {
			fields.put(Reference.normalize(field), Reference.normalize(reference.get(field)));
		}
		
		MessageDigest digest = newMessageDigest();
		
		for (Map.Entry<String, String> entry : fields.entrySet()) {
			update(digest, entry.getKey());
			update(digest, entry.getValue());
		}
		
		return new Hash(digest);
	}
	
	public static Hash of(Serializable serializable) throws IOException {
		try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
			try (ObjectOutputStream oos = new ObjectOutputStream(baos)) {
				oos.writeObject(serializable);
			}
			
			return of(baos.toByteArray());
		}
	}
	
	/**
	 * Incorporates the length of the string, as a fixed-length integer, as part of the digest. This is safer
	 * than using a delimiter to identify boundaries, since a collision could occur if the string contains the
	 * delimiter.
	 */
	private static void update(MessageDigest digest, String str) {
		byte[] bytes = str.getBytes(StandardCharsets.UTF_8);
		digest.update(ByteBuffer.allocate(Integer.BYTES).putInt(bytes.length).array());
		digest.update(bytes);
	}
	
}