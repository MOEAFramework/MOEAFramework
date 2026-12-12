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

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;

import org.moeaframework.analysis.sample.Sample;
import org.moeaframework.core.Settings;
import org.moeaframework.util.io.Tokenizer;
import org.moeaframework.util.validate.Validate;

/**
 * Parameter representing a {@link Double} value.
 */
public class SampledDouble extends AbstractParameter<Double> implements SampledParameter<Double>,
NumericParameter<Double> {
	
	private static final DecimalFormat PRECISION_FORMAT;
	
	static {
		int digits = (int)-Math.log10(Settings.EPS);
		PRECISION_FORMAT = new DecimalFormat("0.0" + (digits > 1 ? "#".repeat(digits-1) : ""),
				DecimalFormatSymbols.getInstance(Locale.ROOT));
	}
	
	private final double lowerBound;
	
	private final double upperBound;

	/**
	 * Constructs a new double parameter with the given sampling bounds.
	 * 
	 * @param name the parameter name
	 * @param lowerBound the lower bound
	 * @param upperBound the upper bound
	 * @throws IllegalArgumentException if the lower bound is greater than the upper bound or not finite
	 */
	public SampledDouble(String name, double lowerBound, double upperBound) {
		super(name);
		this.lowerBound = lowerBound;
		this.upperBound = upperBound;
		
		Validate.that("lowerBound", lowerBound).isFinite();
		Validate.that("upperBound", upperBound).isFinite();
		Validate.that("lowerBound", lowerBound).isLessThanOrEqualTo("upperBound", upperBound);
	}

	@Override
	public Double getLowerBound() {
		return lowerBound;
	}

	@Override
	public Double getUpperBound() {
		return upperBound;
	}
	
	@Override
	public Double parse(String str) {
		try {
			double value = Double.parseDouble(str);
			
			if (value < lowerBound || value > upperBound) {
				throw new InvalidParameterException(getName(), "double value expected in range [" + lowerBound +
						", " + upperBound + "], but given " + value);
			}
			
			return value;
		} catch (NumberFormatException e) {
			throw new InvalidParameterException(getName(), "value is not a double, given '" + str + "'");
		}
	}
	
	@Override
	public void sample(Sample sample, double scale) {
		Validate.that("scale", scale).isBetween(0.0, 1.0);
		
		double value = (1.0 - scale) * lowerBound + scale * upperBound;
		value = Math.max(lowerBound, Math.min(upperBound, value));
		sample.setString(getName(), applyPrecision(value));
	}
	
	@Override
	public String encode(Tokenizer tokenizer) {
		return tokenizer.encode(List.of(getName(), "double", Double.toString(getLowerBound()),
				Double.toString(getUpperBound())));
	}
	
	/**
	 * Decodes the string representation of this parameter.
	 * 
	 * @param tokenizer the tokenizer
	 * @param line the string representation
	 * @return the decoded parameter
	 * @throws InvalidParameterException if the string representation is not a valid parameter
	 */
	public static SampledDouble decode(Tokenizer tokenizer, String line) {
		String[] tokens = tokenizer.decodeToArray(line);
		
		if (tokens.length < 1) {
			throw new InvalidParameterException("<unnamed>", "missing name and type");
		}
		
		if (tokens.length < 2) {
			throw new InvalidParameterException(tokens[0], "missing type");
		}
		
		if (!tokens[1].equalsIgnoreCase("double") && !tokens[1].equalsIgnoreCase("decimal")) {
			throw new InvalidParameterException(tokens[0], "type does not match 'double' or 'decimal'");
		}
		
		if (tokens.length != 4) {
			throw new InvalidParameterException(tokens[0], "ranges require a lower and upper bound");
		}
		
		return new SampledDouble(tokens[0], Double.parseDouble(tokens[2]), Double.parseDouble(tokens[3]));
	}
	
	/**
	 * Rounds the value using the same precision as {@link Settings#EPS}.  This prevents small errors in the
	 * floating-point representation / arithmetic from manifesting as different parameter values.
	 * 
	 * @param value the original value
	 * @return the rounded value stored as a string
	 */
	String applyPrecision(double value) {
		String result = PRECISION_FORMAT.format(value);
		double roundedValue = Double.parseDouble(result);
		
		if ((roundedValue < lowerBound) || (roundedValue > upperBound)) {
			result = Double.toString(value);
		}
		
		return result;
	}

}
