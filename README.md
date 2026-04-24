# Bayesian Network Inference Engine

A Java-based implementation of an inference engine for **Bayesian Networks**, focusing on exact inference algorithms.

## Features
* **Variable Elimination (VE):** Efficiently calculates marginal and conditional probabilities.
* **Heuristic Optimization:** Uses the **Min-Degree heuristic** to determine a better elimination order, reducing the size of generated factors.
* **XML Parsing:** Automatically constructs the network structure and CPTs from standard XML formats.
* **Performance Tracking:** Measures the number of additions and multiplications performed during each query.

## How it Works
The engine reads a network definition and a set of queries from an `input.txt` file. For each query, it:
1. Identifies the relevant variables.
2. Builds Factors from the Conditional Probability Tables (CPTs).
3. Eliminates irrelevant variables using the chosen heuristic.
4. Returns the normalized probability along with the operation count.

## Project Structure
* `src/`: Contains the Java source code (Core logic, Factors, Variables, and Parsers).
* `resources/`: Contains Bayesian Network examples in XML format.
* `input.txt`: The entry point for defining the network to use and the queries to run.

## Requirements
* Java JDK 8 or higher.
* No external dependencies (pure Java).
