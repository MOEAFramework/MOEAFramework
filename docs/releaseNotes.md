# Release Notes

This page documents notable changes introduced in each chronological release of the MOEA Framework.


## Version 5.3 (In Development)

  * Updates `RealVariable#decode` to check if the value is within bounds, throwing an `IllegalArgumentException` if not.

  * Replaces `AdaptiveTimeContinuationExtension`'s use of `UM(1.0)` with random initialization.  The former would only
    mutate real-valued variables whereas random initialization handles all types.
    
  * Fixes `Permutation` and `Grammar` to handle length 1 arrays.  Previously operators would fail with
    `IndexOutOfBoundsException` or similar.

  * Removes support for problem-specific `idealpt` and `refpt` settings in the `.properties` file.  Switch to the newer
    `minimum` and `maximum` settings as they are direction-aware (minimize vs maximize).
    
  * Fixes the `updateUtility()` method in MOEA/D-DRA to recompute the fitness of the previous solution using the updated
    ideal point.

  * Reverses `BinaryVariable`'s string representation so the most significant bit is shown on the left.
  
  * Updates `WilcoxonSignedRankTest` and `MannWhitneyUTest` to use the two-sided `alpha` instead of one-sided when
    estimating the p-value using the normal distribution approximation method.
    
  * Updates MSOPS to translate by the ideal point when computing scores with min-max and vector angle distance scaling.
  
  * Adds a warning when loading Pareto front or result files from previous releases, 4.5 or earlier, as they only
    supported minimized objectives.


## Version 5.2 (15 Dec 2026)

  * Adds a default implementation for `Problem#close()` that no-ops.  Most implementations do not need to close any
    resources and will no longer need to provide their own override.
    
  * Fixes deadlock in `DistributedProblem` that occurred when reading an objective or constraint from within the
    evaluate method.

  * Fixes `BinaryVariable#copy()` not copying the variable name.
  
  * Fixes `NondominatedPopulation#copy()` not retaining the duplicate mode setting.  The copy would revert to the default.
  
  * Fixes constraints falling exactly on the boundary of `Outside` returning a constraint violation magnitude of `0.0`,
    whereas a non-zero value is expected on the boundary.
    
  * Adds `PRNG#nextLong` methods for sampling 64-bit long values.  Also guards against overflow when sampling integers
    and longs.
    
  * Fixes `Subset#decode` to handle empty sets.  It will either result in an empty subset or throw an
    `IllegalArgumentException` if below the subset's minimum size.
    
  * Constructing the algorithm `"MOEA/D-DRA"` now defaults `updateUtility = 50`; previously this required the user to
    explicitly configure the property in order to construct the DRA variant.

  * Removes the `Plot` class that was deprecated in the previous release (5.1).  Switch to one of the new plot builder
    classes, such as `XYPlotBuilder`.
  
  * Cleanup code used for testing, including moving some internal tools out of the `src/` folder.


## Version 5.1 (24 June 2025)

  * Fixes `ResultFileViewer` tool, which wasn't starting the viewer when invoking the CLI.
  
  * Adds `distributeAll` to `Samples` to evaluate each sample in parallel.
  
  * Redesigns the data store interfaces to avoid "ambiguous method" errors, simplify the available methods, and wraps
    errors in `DataStoreException`.  Also adds a CLI tool for managing data stores.
  
  * Deprecates the `Plot` class and splits its functionality into builder classes, including `XYPlotBuilder`,
    `HeatMapBuilder`, `SensitivityPlotBuilder`, etc.  


## Version 5.0 (17 January 2025)

Version 5.0 includes substantial changes over previous versions.  While we encourage users to upgrade to this new
version to access the latest features, please be aware you will likely need to update your code.
  
  * Adds `Objective` and `Constraint` classes.  This includes, for example, being able to specify an objective as either
    `Minimize` or `Maximize`.
    [Example](../examples/org/moeaframework/examples/srinivas/Srinivas.java#L63-L76)
    
  * Adds an optional `name` parameter to `Variable`, `Objective`, and `Constraint`.  When provided, this name is used
    when displaying or saving results, providing a way to store additional context or self-documentation.
    
  * Variables no longer have a constructor for setting the value.  Instead, the value must be set in a separate call.
    This helps avoid any ambiguity regarding the ordering of arguments.
    ```
    // old version
    RealVariable variable = new RealVariable(0.5, 0.0, 1.0);
    
    // new version
    RealVariable variable = new RealVariable(0.0, 1.0);
    variable.setValue(0.5);
    ```
    
  * Updated "result file" format.  Namely, information about the new objective and constraint types is stored in the
    header, allowing it to interpret the data correctly.
    
  * Removes `Executor` and `Analyzer`.  Instead, algorithms should be created using their constructors and analysis
    performed using `IndicatorStatistics`.
    [Example](../examples/org/moeaframework/examples/indicators/IndicatorStatisticsExample.java)
  
  * Reorganized class and package structure.  For instance, `Population` and its subclasses were moved to
    `org.moeaframework.core.population`.  If you see import errors, try updating the import.
    
  * Replaces `EncodingUtils` with static methods on each variable type:
    ```
    // old version
    double[] values = EncodingUtils.getReal(solution);
    
    // new version
    double[] values = RealVariable.getReal(solution);
    ```
    
  * Updated command line tools:
  
    * Several of the command line tools are removed or renamed.  For example, `Evaluator` is now `EndOfRunEvaluator`.
    
    * Adds main entry point for all command line tools via the `cli` script:
      ```
      ./cli --help
      ./cli solve --problem DTLZ2 --algorithm NSGAII --numberOfEvaluations 10000 --output NSGAII_DTLZ2_Runtime.txt
      ./cli calc --problem DTLZ2 --indicator hypervolume NSGAII_DTLZ2_Runtime.txt
      ```
       
  * New parameter definitions and sampling package.
    [Example](../examples/org/moeaframework/examples/experiment/ParameterSampleExample.java#L44-L50)
    
  * Streams API.  This simplifies common data manipulation and aggregation procedures, such as grouping samples and
    computing the average hypervolume.
    [Example](../examples/org/moeaframework/examples/experiment/ParameterSampleExample.java#L65-L69)
  
  * New data store package.  This provides a means to store a large number of output files without needing to manage
    or organize the data.
    [Example](../examples/org/moeaframework/examples/experiment/DataStoreExample.java#L55-L74)
 
  * Adds example for Generalized Decomposition.
    [Example](../examples/org/moeaframework/examples/generalizedDecomposition/GeneralizedDecompositionExample.java)
