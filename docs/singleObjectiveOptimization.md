# Single-Objective Optimization

While the MOEA Framework, by it's name, is intended for multi-objective optimization, it does support single-objective
optimization.  

## Defining the Problem

A single-objective problem is defined the same way as their multi-objective variants, except we specify only one
objective.  Here, we create a class for the Rosenbrock problem:

$$ \text{Minimize } f(x,y) = 100(y-x^2)^2 + (1-x)^2 $$

<!-- :code: src=examples/org/moeaframework/examples/singleObjective/Rosenbrock.java lines=27:49 -->

```java
public class Rosenbrock extends AbstractProblem {

    public Rosenbrock() {
        super(2, 1);
    }

    @Override
    public void evaluate(Solution solution) {
        double x = RealVariable.getReal(solution.getVariable(0));
        double y = RealVariable.getReal(solution.getVariable(1));

        solution.setObjectiveValue(0, 100*(y - x*x)*(y - x*x) + (1 - x)*(1 - x));
    }

    @Override
    public Solution newSolution() {
        Solution solution = new Solution(2, 1);
        solution.setVariable(0, new RealVariable(-10, 10));
        solution.setVariable(1, new RealVariable(-10, 10));
        return solution;
    }

}
```

## Solving with a Genetic Algorithm

Next, we can solve the Rosenbrock problem using a genetic algorithm:

<!-- :code: src=examples/org/moeaframework/examples/singleObjective/SingleObjectiveExample.java lines=31:36 -->

```java
Problem problem = new Rosenbrock();

GeneticAlgorithm algorithm = new GeneticAlgorithm(problem);
algorithm.run(100000);

algorithm.getResult().display();
```

This should produce a solution near the optimum of $(x, y) = (1, 1)$ with a fitness value of $f(x, y) = 0$:

<!-- :exec: src=examples/org/moeaframework/examples/singleObjective/SingleObjectiveExample.java -->

```
Var1     Var2     Obj1
-------- -------- --------
1.006126 1.012287 0.000038
```

## Using Weights to Solve Multi-Objective Problems

We can also use these single-objective optimizers to solve multi-objective problems.  This works by calculating a
weighted aggregate fitness value.  Two supported approaches are "linear" and "min-max".  Here, we solve the 2-objective
DTLZ2 problem:

<!-- :code: src=examples/org/moeaframework/examples/singleObjective/MultiObjectiveWithWeightsExample.java lines=36:50 -->

```java
Problem problem = new DTLZ2(2);

System.out.println("Linear weights:");
GeneticAlgorithm algorithm1 = new GeneticAlgorithm(problem);
algorithm1.setComparator(new LinearDominanceComparator(0.75, 0.25));
algorithm1.run(100000);
algorithm1.getResult().display();

System.out.println();

System.out.println("Min-Max weights:");
GeneticAlgorithm algorithm2 = new GeneticAlgorithm(problem);
algorithm2.setComparator(new MinMaxDominanceComparator(0.75, 0.25));
algorithm2.run(100000);
algorithm2.getResult().display();
```

Note how linear weights tend to find solutions near the boundaries, whereas min-max weights are often
better at finding intermediate solutions:

<!-- :exec: src=examples/org/moeaframework/examples/singleObjective/MultiObjectiveWithWeightsExample.java -->

```
Linear weights:
Var1     Var2     Var3     Var4     Var5     Var6     Var7     Var8     Var9     Var10    Var11    Obj1     Obj2
-------- -------- -------- -------- -------- -------- -------- -------- -------- -------- -------- -------- --------
1.000000 0.501318 0.499486 0.500479 0.500013 0.499872 0.500399 0.499489 0.499410 0.499346 0.499755 0.000000 1.000004

Min-Max weights:
Var1     Var2     Var3     Var4     Var5     Var6     Var7     Var8     Var9     Var10    Var11    Obj1     Obj2
-------- -------- -------- -------- -------- -------- -------- -------- -------- -------- -------- -------- --------
0.795165 0.499168 0.500785 0.499686 0.501572 0.500629 0.499436 0.500051 0.498400 0.500782 0.500000 0.316234 0.948690
```

## Repeated Single Objective

Observe above that each weight vector will typically produce a single solution.  The Repeated Single Objective (RSO)
algorithm extends this idea to produce a Pareto front by solving the problems with multiple weights.

<!-- :code: src=examples/org/moeaframework/examples/singleObjective/RepeatedSingleObjectiveExample.java lines=36:46 -->

```java
Problem problem = new DTLZ2(2);

RepeatedSingleObjective algorithm = new RepeatedSingleObjective(problem, 50,
        (p, w) -> {
            GeneticAlgorithm weightedInstance = new GeneticAlgorithm(p);
            weightedInstance.setComparator(new MinMaxDominanceComparator(w));
            return weightedInstance;
        });

algorithm.run(100000);
algorithm.getResult().display();
```

Since this essentially is solving the problem using `50` genetic algorithms with different weights, we expect to
get `50` Pareto optimal solutions:

<!-- :exec: src=examples/org/moeaframework/examples/singleObjective/RepeatedSingleObjectiveExample.java lines=:7 showEllipsis -->

```
Var1     Var2     Var3     Var4     Var5     Var6     Var7     Var8     Var9     Var10    Var11    Obj1     Obj2
-------- -------- -------- -------- -------- -------- -------- -------- -------- -------- -------- -------- --------
0.999978 0.625642 0.570670 0.429488 0.431180 0.484371 0.410764 0.478723 0.497765 0.635531 0.329377 0.000037 1.086634
0.000057 0.402592 0.427452 0.638735 0.667183 0.430757 0.333590 0.397543 0.413502 0.371867 0.508342 1.128903 0.000101
0.001835 0.491186 0.493531 0.535163 0.527842 0.558147 0.429513 0.496160 0.524134 0.571322 0.505527 1.016191 0.002929
0.010624 0.472237 0.516030 0.513716 0.487736 0.475805 0.474544 0.498095 0.493553 0.487661 0.550658 1.005223 0.016778
0.097911 0.508904 0.479594 0.473664 0.521376 0.528647 0.446685 0.505755 0.535271 0.530763 0.436094 0.999676 0.154973
...
```
