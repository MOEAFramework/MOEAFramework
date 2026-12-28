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
package org.moeaframework.analysis.io;

import java.io.Closeable;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.util.Iterator;
import java.util.NoSuchElementException;

import org.moeaframework.analysis.series.ResultEntry;
import org.moeaframework.core.Defined;
import org.moeaframework.core.Settings;
import org.moeaframework.core.Solution;
import org.moeaframework.core.TypedProperties;
import org.moeaframework.core.constraint.Constraint;
import org.moeaframework.core.objective.Objective;
import org.moeaframework.core.population.Population;
import org.moeaframework.core.variable.Variable;
import org.moeaframework.problem.Problem;
import org.moeaframework.problem.ProblemStub;
import org.moeaframework.util.ErrorHandler;
import org.moeaframework.util.io.LineReader;
import org.moeaframework.util.io.Tokenizer;

import static org.moeaframework.analysis.io.ResultFileWriter.ENCODING_WARNING;

/**
 * Reads result files created by {@link ResultFileWriter}.
 * <p>
 * By default, this reader will suppress any errors reading the contents, unless a serious I/O error occurred.
 * Consequently, reading stops when invalid or incomplete data is detected.  Callers should use
 * {@link #getErrorHandler()} to check if any errors occurred or to change the error handling behavior.
 * 
 * @see ResultFileWriter
 */
public class ResultFileReader implements Closeable, Iterator<ResultEntry>, Iterable<ResultEntry> {
	
	/**
	 * The internal stream for reading data from the file.
	 */
	private final LineReader reader;
	
	/**
	 * The tokenizer for parsing lines.
	 */
	private final Tokenizer tokenizer;
	
	/**
	 * The problem.
	 */
	private Problem problem;

	/**
	 * The last line read from the internal stream.
	 */
	private String line;

	/**
	 * The next entry to be returned; or {@code null} if the next entry has not yet been read.
	 */
	private ResultEntry nextEntry;
	
	/**
	 * The version of the file.  This value is written starting in version 5, and will default to {@code 0} otherwise.
	 */
	private int version;
	
	/**
	 * When set, indicates the file is using the legacy, objective-only file format.
	 */
	private boolean legacyFormat;

	/**
	 * The error handler.
	 */
	private final ErrorHandler errorHandler;
		
	/**
	 * Constructs a result file reader for reading the contents of the specified result file.
	 * 
	 * @param file the result file
	 * @throws IOException if an I/O error occurred
	 */
	public ResultFileReader(File file) throws IOException {
		this(null, file);
	}
	
	/**
	 * Constructs a result file reader for reading the contents of the specified result file.
	 * 
	 * @param reader the reader containing the result file
	 * @throws IOException if an I/O error occurred
	 */
	public ResultFileReader(Reader reader) throws IOException {
		this(null, reader);
	}
	
	/**
	 * Constructs a result file reader for reading the contents of the specified result file.
	 * 
	 * @param problem the problem, if {@code null} a problem "stub" will be generated
	 * @param file the result file
	 * @throws IOException if an I/O error occurred
	 */
	public ResultFileReader(Problem problem, File file) throws IOException {
		this(problem, new FileReader(file));
	}
	
	/**
	 * Constructs a result file reader for reading the contents of the specified result file.
	 * 
	 * @param problem the problem, if {@code null} a problem "stub" will be generated
	 * @param reader the reader containing the result file
	 * @throws IOException if an I/O error occurred
	 */
	public ResultFileReader(Problem problem, Reader reader) throws IOException {
		this(problem, reader, false);
	}

	/**
	 * Constructs a result file reader for reading the contents of the specified result file.
	 * 
	 * @param problem the problem, if {@code null} a problem "stub" will be generated
	 * @param reader the reader containing the result file
	 * @param allowLegacyFormat allows reading legacy file formats for backwards compatibility
	 * @throws IOException if an I/O error occurred
	 */
	public ResultFileReader(Problem problem, Reader reader, boolean allowLegacyFormat) throws IOException {
		super();
		this.problem = problem;
		this.reader = LineReader.wrap(reader);
		
		errorHandler = new ErrorHandler();
		errorHandler.setSuppressDuplicates(true);
		
		tokenizer = new Tokenizer();
		
		readHeader(allowLegacyFormat);
	}
	
	/**
	 * Returns the problem instance used by this reader.  This is either the problem instance passed into the
	 * constructor or a {@link ProblemStub} if the problem was reconstructed from the result file.
	 * 
	 * @return the problem instance
	 */
	public Problem getProblem() {
		return problem;
	}
	
	/**
	 * Returns the error handler used by this reader.
	 * 
	 * @return the error handler
	 */
	public ErrorHandler getErrorHandler() {
		return errorHandler;
	}
	
	@Override
	public void close() throws IOException {
		reader.close();
	}

	@Override
	public ResultEntry next() {
		if (!hasNext()) {
			throw new NoSuchElementException();
		}

		ResultEntry result = nextEntry;
		nextEntry = null;
		return result;
	}

	@Override
	public Iterator<ResultEntry> iterator() {
		return this;
	}
	
	private void readHeader(boolean allowLegacyFormat) throws IOException {
		if (line == null) {
			line = reader.readLine();
		}

		// Read the header content
		StringWriter stringBuffer = new StringWriter();
		
		while ((line != null) && line.startsWith("#")) {
			stringBuffer.write(line.substring(1).trim());
			stringBuffer.write('\n');

			line = reader.readLine();
		}

		TypedProperties header = new TypedProperties();
		header.load(new StringReader(stringBuffer.toString()));
		
		// Validate the header content
		version = header.getInt("Version", 0);
		
		if (version > Settings.getMajorVersion()) {
			errorHandler.warn("Result file created with newer version (file: {0}, software: {1})",
					version, Settings.getMajorVersion());
		}
		
		String problemName = header.getString("Problem", "");
		int numberOfVariables = header.getInt("NumberOfVariables", header.getInt("Variables", 0));
		int numberOfObjectives = header.getInt("NumberOfObjectives", header.getInt("Objectives", 0));
		int numberOfConstraints = header.getInt("NumberOfConstraints", header.getInt("Constraints", 0));
		
		if (allowLegacyFormat && version == 0 && numberOfVariables == 0 && numberOfObjectives == 0 && numberOfConstraints == 0) {
			legacyFormat = true;
		}
		
		if (problem == null) {
			ProblemStub stub = new ProblemStub(problemName, numberOfVariables, numberOfObjectives, numberOfConstraints);
			boolean missingObjectiveDefinition = false;
			
			for (int i = 0; i < numberOfVariables; i++) {
				if (header.contains("Variable." + (i+1) + ".Definition")) {
					stub.setVariableDefinition(i, Defined.createInstance(Variable.class,
							header.getString("Variable." + (i+1) + ".Definition")));
				}
			}
			
			for (int i = 0; i < numberOfObjectives; i++) {
				if (header.contains("Objective." + (i+1) + ".Definition")) {
					stub.setObjectiveDefinition(i, Defined.createInstance(Objective.class,
							header.getString("Objective." + (i+1) + ".Definition")));
				} else {
					missingObjectiveDefinition = true;
				}
			}
			
			for (int i = 0; i < numberOfConstraints; i++) {
				if (header.contains("Constraint." + (i+1) + ".Definition")) {
					stub.setConstraintDefinition(i, Defined.createInstance(Constraint.class,
							header.getString("Constraint." + (i+1) + ".Definition")));
				}
			}
			
			if (legacyFormat) {
				errorHandler.warn("Result file uses legacy format that does not specify the objective direction " +
						"(Minimize / Maximize), will assume all objectives are minimized. Specify the problem when " +
						"reading the file to avoid this warning.");
			} else if (missingObjectiveDefinition) {
				errorHandler.warn("Result file does not define the objective direction (Minimize / Maximize) for " +
						"one or more objectives. Operations depending on the direction will fail unless the problem " +
						"is provided when reading the file.");
			}
			
			problem = stub;
		} else {
			if (problemName != null && problem.getName() != null &&
					!problemName.isEmpty() && !problem.getName().isEmpty() &&
					!problemName.equalsIgnoreCase(problem.getName())) {
				errorHandler.warn("Problem defined in result file does not match problem (given: {0}, expected: {1})",
						problemName, problem.getName());
			}
			
			if (numberOfVariables > 0 && numberOfVariables != problem.getNumberOfVariables()) {
				errorHandler.warn("Number of variables in result file does not match problem (given: {0}, expected: {1})",
						numberOfVariables, problem.getNumberOfVariables());
			}
			
			if (numberOfObjectives > 0 && numberOfObjectives != problem.getNumberOfObjectives()) {
				errorHandler.warn("Number of objectives in result file does not match problem (given: {0}, expected: {1})",
						numberOfObjectives, problem.getNumberOfObjectives());
			}
			
			if (numberOfConstraints > 0 && numberOfConstraints != problem.getNumberOfConstraints()) {
				errorHandler.warn("Number of constraints in result file does not match problem (given: {0}, expected: {1})",
						numberOfConstraints, problem.getNumberOfConstraints());
			}
		}
	}

	/**
	 * Returns the next population in the file; or {@code null} if the end of the file is reached.  If the last
	 * entry in the file is incomplete, {@code null} is returned.
	 * 
	 * @return the next population in the file; or {@code null} if the end of the file is reached
	 * @throws NumberFormatException if an error occurred parsing the objectives
	 * @throws IOException if an I/O error occurred
	 */
	private ResultEntry readNextEntry() throws NumberFormatException, IOException {
		Population population = new Population();
		StringWriter stringBuffer = new StringWriter();

		// ignore any comment lines separating entries
		while ((line != null) && line.startsWith("#")) {
			line = reader.readLine();
		}

		// read next entry, terminated by #
		while ((line != null) && !line.startsWith("#")) {
			if (line.startsWith("//")) {
				stringBuffer.write(line.substring(2));
				stringBuffer.write('\n');
			} else {
				Solution solution = parseSolution(line);
				
				if (solution == null) {
					errorHandler.error("Unable to parse solution, ignoring remaining entries in the file");
					return null;
				} else {
					population.add(solution);
				}
			}

			line = reader.readLine();
		}
		
		TypedProperties properties = new TypedProperties();
		properties.load(new StringReader(stringBuffer.toString()));

		// return population only if non-empty and terminated by a #
		if ((line == null) || !line.startsWith("#")) {
			if (legacyFormat && population.size() > 0) {
				return new ResultEntry(population, properties);
			}
			
			return null;
		} else {
			return new ResultEntry(population, properties);
		}
	}
	
	/**
	 * Parses the solution encoded in the specified line from the result file.
	 * 
	 * @param line the line containing the encoded solution
	 * @return the solution
	 * @throws IOException if the solution could not be parsed
	 */
	private Solution parseSolution(String line) throws IOException {
		String[] entries = tokenizer.decodeToArray(line);
		Solution solution = null;
		
		try {
			int index = 0;
			boolean includesVariables = false;
			boolean includesConstraints = false;
			
			if (version >= 5 && entries.length == problem.getNumberOfVariables() + problem.getNumberOfObjectives() + problem.getNumberOfConstraints()) {
				includesVariables = true;
				includesConstraints = true;
			} else if (version >= 5 && entries.length == problem.getNumberOfObjectives() + problem.getNumberOfConstraints()) {
				includesConstraints = true;
			} else if (version < 5 && entries.length == problem.getNumberOfVariables() + problem.getNumberOfObjectives()) {
				includesVariables = true;
			} else if (!legacyFormat && entries.length != problem.getNumberOfObjectives()) {
				errorHandler.error("Unable to parse solution, number of entries ({0}) does not match problem definition", entries.length);
				return null;
			}
			
			Solution prototype = problem.newSolution();
			
			solution = new Solution(
					includesVariables ? problem.getNumberOfVariables() : 0,
					legacyFormat ? entries.length : problem.getNumberOfObjectives(),
					problem.getNumberOfConstraints());
			
			for (int i = 0; i < solution.getNumberOfVariables(); i++) {
				solution.setVariable(i, decode(prototype.getVariable(i), entries[index++]));
			}

			for (int i = 0; i < solution.getNumberOfObjectives(); i++) {
				Objective objective = legacyFormat ? Objective.createDefault() : prototype.getObjective(i);
				objective.setValue(Double.parseDouble(entries[index++]));
				solution.setObjective(i, objective);
			}
			
			for (int i = 0; i < solution.getNumberOfConstraints(); i++) {
				Constraint constraint = prototype.getConstraint(i);
				
				if (includesConstraints) {
					constraint.setValue(Double.parseDouble(entries[index++]));
				}
				
				solution.setConstraint(i, constraint);
			}
		} catch (Exception e) {
			errorHandler.error(e);
			return null;
		}

		return solution;
	}

	@Override
	public boolean hasNext() {
		try {
			if (errorHandler.isError()) {
				return false;
			}

			if (nextEntry == null) {
				nextEntry = readNextEntry();
			}

			return nextEntry != null;
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	@Override
	public void remove() {
		throw new UnsupportedOperationException();
	}
	
	/**
	 * Decodes string representations of decision variables, returning the variable with the decoded value.  Depending
	 * on the implementation and variable type, the same variable as provided in the arguments or a new variable will
	 * be returned.
	 * 
	 * @param variable the decision variable
	 * @param string the string representation of the decision variable
	 * @return the variable with the decoded value
	 * @throws IOException if an error occurred during decoding and the error handler is configured to throw
	 * @see ResultFileWriter#encode(Variable)
	 */
	public Variable decode(Variable variable, String string) throws IOException {
		if (string.equals("-")) {
			errorHandler.warn(ENCODING_WARNING);
		} else {
			variable.decode(string);
		}
		
		return variable;
	}
	
	/**
	 * Opens the result file for reading.
	 * 
	 * @param problem the problem
	 * @param file the file containing the results
	 * @return the result file reader
	 * @throws IOException if an I/O error occurred
	 */
	public static ResultFileReader open(Problem problem, File file) throws IOException {
		return new ResultFileReader(problem, file);
	}
	
	/**
	 * Opens the result file for reading, supporting older legacy file formats.
	 * 
	 * @param problem the problem
	 * @param file the file containing the results
	 * @return the result file reader
	 * @throws IOException if an I/O error occurred
	 */
	public static ResultFileReader openLegacy(Problem problem, File file) throws IOException {
		return new ResultFileReader(problem, new FileReader(file), true);
	}

}
