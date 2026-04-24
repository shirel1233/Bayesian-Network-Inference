import java.util.*;

/**
 * QueryProcessor class - processes probability queries in a Bayesian network
 * Handles different types of queries (joint probabilities, conditional probabilities)
 * and implements multiple inference algorithms
 */
class QueryProcessor {
    private Network network;                // The Bayesian network
    private String queryString;             // Original query string
    private Variable queryVar;              // Query variable (for conditional queries)
    private String queryValue;              // Value for the query variable
    private Map<Variable, String> evidence = new HashMap<>();  // Evidence variables and their values
    private int algorithm = 1;              // Default algorithm (1: Simple inference, 2: VE with alphabetical, 3: VE with heuristic)

    // Operation counters for performance measurement
    private int additionCount = 0;
    private int multiplicationCount = 0;


    /**
     * Constructor for QueryProcessor
     * @param network The Bayesian network
     * @param queryString The query string to process
     */
    public QueryProcessor(Network network, String queryString) {
        this.network = network;
        this.queryString = queryString;
        parseQuery();  // Parse the query string
    }
    /**
     * Parse the query string to extract query variable, evidence, and algorithm
     * Handles both joint and conditional probability queries
     */
    private void parseQuery() {
        // Joint probability query (format: P(A=a,B=b,...))
        if (queryString.contains("P(") && !queryString.contains("|")) {
            int openParenIdx = queryString.indexOf("(");
            int closeParenIdx = queryString.lastIndexOf(")");

            if (openParenIdx != -1 && closeParenIdx != -1 && closeParenIdx > openParenIdx) {
                String content = queryString.substring(openParenIdx + 1, closeParenIdx);
                String[] assignments = content.split(",");

                // Extract variable assignments
                for (String assignment : assignments) {
                    String[] parts = assignment.trim().split("=");
                    if (parts.length == 2) {
                        String varName = parts[0].trim();
                        String value = parts[1].trim();
                        Variable var = network.getVariable(varName);
                        if (var != null) {
                            evidence.put(var, value);
                        }
                    }
                }
            } else {
                // Invalid query format
            }
        }
        // Conditional probability query (format: P(Q=q|E1=e1,E2=e2,...), algorithm)
        else if (queryString.contains("P(") && queryString.contains("|")) {
            int openParenIdx = queryString.indexOf("(");
            int closeParenIdx = queryString.indexOf(")");

            if (openParenIdx != -1 && closeParenIdx != -1 && closeParenIdx > openParenIdx) {
                String content = queryString.substring(openParenIdx + 1, closeParenIdx);

                // Check if algorithm number is specified after the query
                String afterParentheses = queryString.substring(closeParenIdx + 1);
                if (afterParentheses.startsWith(",")) {
                    algorithm = Integer.parseInt(afterParentheses.substring(1).trim());
                }

                // Split into query and evidence parts
                String[] sections = content.split("\\|");

                // Parse query variable (left of | symbol)
                String queryPart = sections[0].trim();
                String[] queryAssignment = queryPart.split("=");
                if (queryAssignment.length == 2) {
                    queryVar = network.getVariable(queryAssignment[0].trim());
                    queryValue = queryAssignment[1].trim();
                }

                // Parse evidence variables (right of | symbol)
                if (sections.length > 1) {
                    String evidencePart = sections[1].trim();
                    String[] evidenceAssignments = evidencePart.split(",");

                    for (String assignment : evidenceAssignments) {
                        String[] assignmentParts = assignment.trim().split("=");
                        if (assignmentParts.length == 2) {
                            String varName = assignmentParts[0].trim();
                            String value = assignmentParts[1].trim();
                            Variable var = network.getVariable(varName);
                            if (var != null) {
                                evidence.put(var, value);
                            }
                        }
                    }
                }
            } else {
                // Invalid query format: missing parentheses
            }
        }
    }

    /**
     * Main method to process the query using the selected algorithm
     * @return Result object containing probability and operation counts
     */
    public Result processQuery() {
        // Case 1: Joint probability query
        if (queryVar == null) {
            return calculateJointProbability();
        }

        // Check if query is directly available in a CPT
        Result directResult = checkDirectCPT();
        if (directResult != null) {
            return directResult;
        }

        // Use the specified algorithm
        switch (algorithm) {
            case 1:
                return simpleInference();             // Simple enumeration
            case 2:
                return variableElimination("abc");    // Variable elimination with alphabetical ordering
            case 3:
                return variableElimination("heuristic"); // Variable elimination with min-degree heuristic
            default:
                return simpleInference();             // Default to simple enumeration
        }
    }

    /**
     * Calculate joint probability P(X₁, X₂, ..., Xₙ) = ∏ᵢ P(Xᵢ | parents(Xᵢ))
     * Used when query has no conditional part
     * @return Result with joint probability and operation counts
     */
    private Result calculateJointProbability() {
        double jointProb = 1.0;
        int multiplications = 0;

        // Multiply all CPT probabilities according to the chain rule
        for (Variable var : network.variables.values()) {
            CPT cpt = network.getCPT(var.getName());
            double prob = cpt.getProbability(evidence);

            if (multiplications > 0) {
                multiplications++;
            }



            jointProb *= prob;
        }

        // For n factors, we need n-1 multiplications
        if (network.variables.size() > 1) {
            multiplications = network.variables.size() - 1;
        }

        return new Result(jointProb, 0, multiplications);
    }

    /**
     * Check if the conditional probability is directly available in a CPT
     * This is a special case optimization when query variable with all its parents are in evidence
     * @return Result object if direct lookup is possible, null otherwise
     */
    private Result checkDirectCPT() {
        // Check if the query variable is defined
        if (queryVar != null) {
            // Get the CPT for the query variable
            CPT cpt = network.getCPT(queryVar.getName());
            List<Variable> parents = cpt.getParents();

            // Check if all parents of the query variable are in the evidence
            boolean allParentsInEvidence = true;
            for (Variable parent : parents) {
                if (!evidence.containsKey(parent)) {
                    allParentsInEvidence = false;
                    break;
                }
            }

            // Check that the evidence contains ONLY the parents of the queryVar
            if (allParentsInEvidence && evidence.size() == parents.size()) {
                // Create a temporary evidence map including the queryVar's value
                Map<Variable, String> tempEvidence = new HashMap<>(evidence);
                tempEvidence.put(queryVar, queryValue);

                // Extract the probability directly from the CPT
                double prob = cpt.getProbability(tempEvidence);
                return new Result(prob, 0, 0);  // No calculations needed
            }
        }

        // If not directly available in CPT, return null
        return null;
    }

    /**
     * Implements the simple inference algorithm (enumeration)
     * P(query | evidence) = P(query, evidence) / P(evidence)
     * @return Result with conditional probability and operation counts
     */
    private Result simpleInference() {
        // Reset operation counters
        additionCount = 0;
        multiplicationCount = 0;

        // Calculate P(query, evidence) (numerator)
        Map<Variable, String> queryEvidence = new HashMap<>(evidence);
        queryEvidence.put(queryVar, queryValue);
        double numerator = enumerateAll(queryEvidence);

        // Calculate P(evidence) = ∑_query P(query, evidence) (denominator)
        double denominator = numerator;
        for (String value : queryVar.getOutcomes()) {
            if (!value.equals(queryValue)) {
                Map<Variable, String> altEvidence = new HashMap<>(evidence);
                altEvidence.put(queryVar, value);
                denominator += enumerateAll(altEvidence);
                additionCount++;
            }
        }

        // Return the final result
        return new Result(numerator / denominator, additionCount, multiplicationCount);
    }


    /**
     * Helper method for simple inference - recursively enumerates over all variables
     * @param assignments Current variable assignments
     * @return Joint probability of the given assignments
     */
    private double enumerateAll(Map<Variable, String> assignments) {
        // Find unassigned variables
        List<Variable> unassignedVars = new ArrayList<>();
        for (Variable var : network.variables.values()) {
            if (!assignments.containsKey(var)) {
                unassignedVars.add(var);
            }
        }

        // Base case: all variables are assigned
        if (unassignedVars.isEmpty()) {
            // Calculate the joint probability for this complete assignment
            double product = 1.0;
            for (Variable var : network.variables.values()) {
                CPT cpt = network.getCPT(var.getName());
                double prob = cpt.getProbability(assignments);
                product *= prob;

                if (product != 1.0) { // Avoid counting the first multiplication
                    multiplicationCount++;
                }
            }

            // Correction: for n probabilities, we need n-1 multiplications
            if (multiplicationCount > 0) {
                multiplicationCount--;
            }

            return product;
        } else {
            // Recursive case: pick a variable and enumerate its values
            Variable var = unassignedVars.get(0);
            unassignedVars.remove(0);

            double sum = 0.0;
            boolean firstValue = true;

            // Sum over all possible values for this variable
            for (String value : var.getOutcomes()) {
                // Create new assignment with this value
                Map<Variable, String> newAssignments = new HashMap<>(assignments);
                newAssignments.put(var, value);

                // Recursive call
                double prob = enumerateAll(newAssignments);
                sum += prob;

                // Count additions (don't count first addition)
                if (!firstValue) {
                    additionCount++;
                }
                firstValue = false;
            }

            return sum;
        }
    }

    /**
     * Helper method to calculate the ASCII sum of variable names in a factor
     * Used for tie-breaking in sorting factors
     * @param factor The factor whose variable names are summed
     * @return Sum of ASCII values
     */
    private int calculateAsciiSum(Factor factor) {
        int sum = 0;
        for (Variable var : factor.getVariables()) {
            String name = var.getName();
            for (int i = 0; i < name.length(); i++) {
                sum += (int) name.charAt(i);
            }
        }
        return sum;
    }

    /**
     * Identify all ancestors of a set of variables in the Bayesian network
     * Used to determine relevant variables for a query
     * @param targetVars Set of target variables
     * @return Set containing the target variables and all their ancestors
     */
    private Set<Variable> findAncestors(Set<Variable> targetVars) {
        Set<Variable> ancestors = new HashSet<>(targetVars);
        Queue<Variable> queue = new LinkedList<>(targetVars);

        // Breadth-first search to find all ancestors
        while (!queue.isEmpty()) {
            Variable current = queue.poll();
            List<Variable> parents = current.getParents();

            for (Variable parent : parents) {
                if (!ancestors.contains(parent)) {
                    ancestors.add(parent);
                    queue.add(parent);
                }
            }
        }

        return ancestors;
    }

    /**
     * Implements variable elimination algorithm
     * @param eliminationOrder Type of elimination order to use ("abc" for alphabetical, "heuristic" for min-degree)
     * @return Result with conditional probability and operation counts
     */
    private Result variableElimination(String eliminationOrder) {
        // Reset operation counters
        additionCount = 0;
        multiplicationCount = 0;

        // Step 1: Identify relevant variables (query + evidence + ancestors)
        Set<Variable> relevantVars = new HashSet<>();
        if (queryVar != null) {
            relevantVars.add(queryVar);
        }
        relevantVars.addAll(evidence.keySet());
        relevantVars = findAncestors(relevantVars);



        // Step 2: Create a list of hidden variables (not query and not evidence)
        List<Variable> hiddenVars = new ArrayList<>();
        for (Variable var : network.variables.values()) {
            if (var != queryVar && !evidence.containsKey(var)) {
                hiddenVars.add(var);
            }
        }

        // Step 3: Determine elimination order
        List<Variable> eliminationSequence;
        if (eliminationOrder.equals("abc")) {
            // Sort alphabetically
            eliminationSequence = new ArrayList<>(hiddenVars);
            eliminationSequence.sort(Comparator.comparing(Variable::getName));
        } else {
            // Min-degree ordering heuristic
            eliminationSequence = getMinDegreeOrder(hiddenVars);
        }

        // Step 4: Initialize factors from CPTs
        List<Factor> factors = new ArrayList<>();
        for (Variable var : network.variables.values()) {
            // Skip variables that are not relevant to the query
            if (!relevantVars.contains(var)) {
                continue;
            }

            CPT cpt = network.getCPT(var.getName());

            // Create factor considering evidence (contradicting rows will be removed in constructor)
            Factor factor = new Factor(var, cpt, evidence);

            // Add the factor if it's not empty and has more than one row (or it's not simple evidence)
            if (!factor.getAssignments().isEmpty() &&
                    (factor.getAssignments().size() > 1 || !evidence.containsKey(var))) {
                factors.add(factor);
            }
        }

        // Step 5: Eliminate each hidden variable in the elimination order
        for (Variable var : eliminationSequence) {
            // Find all factors that contain this variable
            List<Factor> relevantFactors = new ArrayList<>();
            List<Factor> irrelevantFactors = new ArrayList<>();

            for (Factor factor : factors) {
                if (factor.getVariables().contains(var)) {
                    relevantFactors.add(factor);
                } else {
                    irrelevantFactors.add(factor);
                }
            }

            // If no relevant factors, continue
            if (relevantFactors.isEmpty()) {
                continue;
            }

            // Sort relevant factors by size (number of variables), then by ASCII sum if sizes are equal
            relevantFactors.sort(Comparator
                    .comparingInt((Factor f) -> f.getVariables().size())
                    .thenComparingInt(this::calculateAsciiSum));



            // Multiply all relevant factors
            Factor product = relevantFactors.get(0);
            for (int i = 1; i < relevantFactors.size(); i++) {
                Factor f1 = product;
                Factor f2 = relevantFactors.get(i);

                // Track multiplication counts before and after
                product = f1.multiply(f2);
                multiplicationCount += product.getMultiplicationCount() - f1.getMultiplicationCount() - f2.getMultiplicationCount();
            }

            // Sum out the variable

            Factor result = product.sumOut(var);
            additionCount += result.getAdditionCount() - product.getAdditionCount();

            // Update the list of factors
            factors = irrelevantFactors;
            if (!result.getVariables().isEmpty()) {
                factors.add(result);
            }
        }

        // Step 6: For the final multiplication, sort remaining factors
        if (factors.size() > 1) {
            factors.sort(Comparator
                    .comparingInt((Factor f) -> f.getVariables().size())
                    .thenComparingInt(this::calculateAsciiSum));


        }

        // Step 7: Multiply remaining factors
        Factor finalFactor = null;
        if (!factors.isEmpty()) {
            finalFactor = factors.get(0);
            for (int i = 1; i < factors.size(); i++) {

                Factor newFinal = finalFactor.multiply(factors.get(i));
                // Correct way to count new multiplications only
                multiplicationCount += newFinal.getMultiplicationCount() - finalFactor.getMultiplicationCount() - factors.get(i).getMultiplicationCount();
                finalFactor = newFinal;
            }
        }

        // Step 8: Calculate final probability P(query | evidence)
        double numerator = 0.0;
        double denominator = 0.0;

        if (finalFactor != null) {
            // Check if the query variable is in the final factor
            if (finalFactor.getVariables().contains(queryVar)) {
                // Calculate P(query = value, evidence)
                Map<Variable, String> queryAssignment = new HashMap<>();
                queryAssignment.put(queryVar, queryValue);
                numerator = finalFactor.getValue(queryAssignment);

                // Calculate P(evidence) = ∑_query P(query, evidence)
                denominator = numerator;

                // For normalization, count additions but not multiplications
                int normalizationAdditions = 0;
                for (String value : queryVar.getOutcomes()) {
                    if (!value.equals(queryValue)) {
                        Map<Variable, String> altAssignment = new HashMap<>();
                        altAssignment.put(queryVar, value);
                        denominator += finalFactor.getValue(altAssignment);
                        normalizationAdditions++;
                    }
                }
                additionCount += normalizationAdditions;
            } else {
                // The query variable was somehow eliminated (error case)
                numerator = 0.0;
                denominator = 1.0;
            }
        } else {
            // No factors left (error case)
            numerator = 0.0;
            denominator = 1.0;
        }

        return new Result(numerator / denominator, additionCount, multiplicationCount);
    }

    /**
     * Implements the min-degree heuristic for variable elimination order
     * Returns variables ordered by their degree in the moral graph
     * @param hiddenVars List of hidden variables to order
     * @return Ordered list of variables according to min-degree heuristic
     */
    private List<Variable> getMinDegreeOrder(List<Variable> hiddenVars) {
        List<Variable> order = new ArrayList<>();
        Set<Variable> remaining = new HashSet<>(hiddenVars);

        // Step 1: Create moral graph of the network
        Map<Variable, Set<Variable>> adjacencyMap = createMoralGraph();

        // Step 2: Remove non-hidden variables from the graph
        adjacencyMap.keySet().removeIf(var -> !hiddenVars.contains(var));
        for (Set<Variable> neighbors : adjacencyMap.values()) {
            neighbors.removeIf(var -> !hiddenVars.contains(var));
        }

        // Step 3: Iteratively select variables with minimum degree
        while (!remaining.isEmpty()) {
            // Find variable with minimum degree
            Variable minVar = null;
            int minDegree = Integer.MAX_VALUE;

            for (Variable var : remaining) {
                int degree = adjacencyMap.getOrDefault(var, Collections.emptySet()).size();
                if (degree < minDegree) {
                    minDegree = degree;
                    minVar = var;
                }
            }

            if (minVar == null) {
                break; // Should not happen, safety check
            }

            // Add to order and remove from remaining
            order.add(minVar);
            remaining.remove(minVar);

            // Connect all neighbors of the eliminated variable (triangulation)
            Set<Variable> neighbors = new HashSet<>(adjacencyMap.getOrDefault(minVar, Collections.emptySet()));
            adjacencyMap.remove(minVar);

            // Update the graph - connect all neighbors to each other
            for (Variable v1 : neighbors) {
                adjacencyMap.getOrDefault(v1, new HashSet<>()).remove(minVar);
                for (Variable v2 : neighbors) {
                    if (!v1.equals(v2)) {
                        adjacencyMap.computeIfAbsent(v1, k -> new HashSet<>()).add(v2);
                    }
                }
            }
        }

        return order;
    }

    /**
     * Create moral graph for the Bayesian network
     * Connects all parents of each node and removes direction from edges
     * @return Adjacency map representing the moral graph
     */
    private Map<Variable, Set<Variable>> createMoralGraph() {
        Map<Variable, Set<Variable>> adjacencyMap = new HashMap<>();

        // Step 1: Add all directed edges as undirected (both directions)
        for (Variable var : network.variables.values()) {
            for (Variable parent : var.getParents()) {
                adjacencyMap.computeIfAbsent(var, k -> new HashSet<>()).add(parent);
                adjacencyMap.computeIfAbsent(parent, k -> new HashSet<>()).add(var);
            }
        }

        // Step 2: Connect parents (moralization)
        for (Variable var : network.variables.values()) {
            List<Variable> parents = var.getParents();
            // Connect each pair of parents
            for (int i = 0; i < parents.size(); i++) {
                for (int j = i + 1; j < parents.size(); j++) {
                    Variable parent1 = parents.get(i);
                    Variable parent2 = parents.get(j);
                    adjacencyMap.computeIfAbsent(parent1, k -> new HashSet<>()).add(parent2);
                    adjacencyMap.computeIfAbsent(parent2, k -> new HashSet<>()).add(parent1);
                }
            }
        }

        return adjacencyMap;
    }
}
