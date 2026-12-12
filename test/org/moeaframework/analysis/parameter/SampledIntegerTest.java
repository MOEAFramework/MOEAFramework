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

import org.apache.commons.math3.stat.descriptive.DescriptiveStatistics;
import org.junit.Test;
import org.moeaframework.Assert;
import org.moeaframework.TestEnvironment;
import org.moeaframework.analysis.sample.Sample;
import org.moeaframework.core.PRNG;
import org.moeaframework.util.io.Tokenizer;

public class SampledIntegerTest {
	
	@Test
	public void testParse() {
		SampledInteger parameter = new SampledInteger("foo", 100, 1000);
		Assert.assertEquals(500, parameter.parse("500"));
	}
	
	@Test
	public void testParseOutOfBounds() {
		SampledInteger parameter = new SampledInteger("foo", 100, 1000);
		
		Assert.assertThrows(InvalidParameterException.class, () -> parameter.parse("99"));
		Assert.assertThrows(InvalidParameterException.class, () -> parameter.parse("1001"));
		Assert.assertThrows(InvalidParameterException.class, () -> parameter.parse("555.5"));
		Assert.assertThrows(InvalidParameterException.class, () -> parameter.parse(Long.toString(Long.MAX_VALUE)));
		Assert.assertThrows(InvalidParameterException.class, () -> parameter.parse("foo"));
	}

	@Test
	public void testSample() {
		Sample sample = new Sample();
		SampledInteger parameter = new SampledInteger("foo", 100, 1000);
		
		parameter.sample(sample, 0.0);
		Assert.assertEquals(100, parameter.readValue(sample));
		
		parameter.sample(sample, 1.0);
		Assert.assertEquals(1000, parameter.readValue(sample));
		
		parameter.sample(sample, 0.5);
		Assert.assertEquals(550, parameter.readValue(sample));
	}
	
	@Test
	public void testSampleDistribution() {
		DescriptiveStatistics statistics = new DescriptiveStatistics();

		Sample sample = new Sample();
		SampledInteger parameter = new SampledInteger("foo", 0, 10);
		
		for (int i = 0; i < TestEnvironment.SAMPLES; i++) {
			parameter.sample(sample, PRNG.nextDouble());
			statistics.addValue(parameter.readValue(sample));
		}

		Assert.assertUniformDistribution(0, 10, statistics);
	}
	
	@Test
	public void testSampleNegativeBounds() {
		Sample sample = new Sample();
		SampledInteger parameter = new SampledInteger("foo", -10, -5);
		
		parameter.sample(sample, 0.0);
		Assert.assertEquals(-10, parameter.readValue(sample));
		
		parameter.sample(sample, 1.0);
		Assert.assertEquals(-5, parameter.readValue(sample));
		
		parameter.sample(sample, 0.5);
		Assert.assertEquals(-7, parameter.readValue(sample));
		
		for (int i = 0; i < TestEnvironment.SAMPLES; i++) {
			parameter.sample(sample, PRNG.nextDouble());
			Assert.assertBetween(-10, -5, parameter.readValue(sample));
		}
	}
	
	@Test
	public void testSampleNegativeDistribution() {
		DescriptiveStatistics statistics = new DescriptiveStatistics();

		Sample sample = new Sample();
		SampledInteger parameter = new SampledInteger("foo", -5, 5);
		
		for (int i = 0; i < TestEnvironment.SAMPLES; i++) {
			parameter.sample(sample, PRNG.nextDouble());
			statistics.addValue(parameter.readValue(sample));
		}

		Assert.assertUniformDistribution(-5, 5, statistics);
	}
	
	@Test
	public void testSampleFullRange() {
		Sample sample = new Sample();
		SampledInteger parameter = new SampledInteger("foo", Integer.MIN_VALUE, Integer.MAX_VALUE);
		
		parameter.sample(sample, 0.0);
		Assert.assertEquals(Integer.MIN_VALUE, parameter.readValue(sample));
		
		parameter.sample(sample, 1.0);
		Assert.assertEquals(Integer.MAX_VALUE, parameter.readValue(sample));
	}
	
	@Test
	public void testInvalidArguments() {
		Assert.assertThrows(IllegalArgumentException.class, () -> new SampledInteger(null, 5, 10));
		Assert.assertThrows(IllegalArgumentException.class, () -> new SampledInteger("", 5, 10));
		Assert.assertThrows(IllegalArgumentException.class, () -> new SampledInteger("foo", 10, 5));
	}
	
	@Test
	public void testSampleOutOfBounds() {
		Sample sample = new Sample();
		SampledInteger parameter = new SampledInteger("foo", 100, 1000);
		
		Assert.assertThrows(IllegalArgumentException.class, () -> parameter.sample(sample, -0.001));
		Assert.assertThrows(IllegalArgumentException.class, () -> parameter.sample(sample, 1.001));
	}
	
	@Test
	public void testDecode() {
		Tokenizer tokenizer = new Tokenizer();
		SampledInteger parameter = SampledInteger.decode(tokenizer, "foo int 100 1000");
		
		Assert.assertEquals("foo", parameter.getName());
		Assert.assertEquals(100, parameter.getLowerBound());
		Assert.assertEquals(1000, parameter.getUpperBound());
	}
	
	@Test
	public void testDecodeInvalid() {
		Tokenizer tokenizer = new Tokenizer();
		
		Assert.assertThrows(InvalidParameterException.class, () -> SampledInteger.decode(tokenizer, ""));
		Assert.assertThrows(InvalidParameterException.class, () -> SampledInteger.decode(tokenizer, "foo"));
		Assert.assertThrows(InvalidParameterException.class, () -> SampledInteger.decode(tokenizer, "foo int"));
		Assert.assertThrows(InvalidParameterException.class, () -> SampledInteger.decode(tokenizer, "foo int 100"));
		Assert.assertThrows(InvalidParameterException.class, () -> SampledInteger.decode(tokenizer, "foo int 100 1000 10"));
		Assert.assertThrows(InvalidParameterException.class, () -> SampledInteger.decode(tokenizer, "foo unexpected 100 1000"));
	}
	
	@Test
	public void testEncode() {
		Tokenizer tokenizer = new Tokenizer();
		SampledInteger parameter = new SampledInteger("foo", 100, 1000);
		
		Assert.assertEquals("foo int 100 1000", parameter.encode(tokenizer));
	}
	
	

}
