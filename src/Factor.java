import java.util.*;
import java.util.stream.Collectors;

// Represents a factor in variable elimination
class Factor {
    private List<Variable> variables; // List of variables this factor depends on
    private Map<List<String>, Double> values; // Mapping from variable assignments to probabilities
    private int additionCount = 0; // Track number of additions performed
    private int multiplicationCount = 0; // Track number of multiplications performed

    // Constructor: builds a factor for a variable given its CPT and current evidence
    public Factor(Variable var, CPT cpt, Map<Variable, String> evidence) {
        this.variables = new ArrayList<>();
        this.values = new LinkedHashMap<>();

        // Get ordered list of variables from the CPT (parents first, then the variable itself)
        List<Variable> orderedVars = cpt.getOrderedVariables();

        // Add only variables not fixed by the evidence
        for (Variable v : orderedVars) {
            if (!evidence.containsKey(v)) {
                variables.add(v);
            }
        }

        // Generate all combinations of values for these variables
        List<Map<Variable, String>> assignments = generateAllAssignments(variables, cpt);

        for (Map<Variable, String> assignment : assignments) {
            // Complete assignment with evidence
            Map<Variable, String> fullAssignment = new HashMap<>(assignment);
            fullAssignment.putAll(evidence);

            // Skip inconsistent assignments (that contradict the evidence)
            boolean consistent = true;
            for (Map.Entry<Variable, String> entry : evidence.entrySet()) {
                if (assignment.containsKey(entry.getKey())) {
                    String assigned = assignment.get(entry.getKey());
                    if (!assigned.equals(entry.getValue())) {
                        consistent = false;
                        break;
                    }
                }
            }
            if (!consistent) continue;

            // Get the probability from the CPT for the full assignment
            double prob = cpt.getProbability(fullAssignment);

            // Convert assignment to key and store the probability
            List<String> key = assignmentToKey(assignment);
            values.put(key, prob);
        }
    }

    // Constructor used when creating a new factor from operations like multiply or sumOut
    public Factor(List<Variable> variables, Map<List<String>, Double> values,
                  int addCount, int multCount) {
        this.variables = new ArrayList<>(variables);
        this.values = new LinkedHashMap<>(values);
        this.additionCount = addCount;
        this.multiplicationCount = multCount;
    }

    // Generate all assignments of the variables in this factor
    private List<Map<Variable, String>> generateAllAssignments(List<Variable> vars, CPT cpt) {
        List<Map<Variable, String>> assignments = new ArrayList<>();

        // If this is a CPT-based factor, use the CPT variable order
        if (cpt != null && vars.size() > 0 && vars.get(vars.size() - 1).equals(cpt.getVariable())) {
            List<Variable> cptVars = cpt.getOrderedVariables();
            List<Variable> relevantVars = new ArrayList<>();
            for (Variable v : cptVars) {
                if (vars.contains(v)) {
                    relevantVars.add(v);
                }
            }
            generateAssignmentsInCPTOrder(relevantVars, 0, new HashMap<>(), assignments);
        } else {
            generateCombinations(vars, 0, new HashMap<>(), assignments);
        }

        return assignments;
    }

    // Recursively generate assignments in CPT variable order
    private void generateAssignmentsInCPTOrder(List<Variable> vars, int index,
                                               Map<Variable, String> current,
                                               List<Map<Variable, String>> result) {
        if (index == vars.size()) {
            result.add(new HashMap<>(current));
            return;
        }

        Variable var = vars.get(index);
        for (int i = 0; i < var.getOutcomeCount(); i++) {
            String value = var.getOutcomeByIndex(i);
            current.put(var, value);
            generateAssignmentsInCPTOrder(vars, index + 1, current, result);
        }
    }

    // Recursively generate all combinations of variable values
    private void generateCombinations(List<Variable> vars, int index,
                                      Map<Variable, String> current,
                                      List<Map<Variable, String>> result) {
        if (index == vars.size()) {
            result.add(new HashMap<>(current));
            return;
        }

        Variable var = vars.get(index);
        for (String value : var.getOutcomes()) {
            current.put(var, value);
            generateCombinations(vars, index + 1, current, result);
        }
    }

    // Alternative version used by multiply/sumOut operations
    private List<Map<Variable, String>> generateAllAssignments(List<Variable> variables) {
        List<Map<Variable, String>> assignments = new ArrayList<>();
        generateCombinations(variables, 0, new HashMap<>(), assignments);
        return assignments;
    }

    // Convert variable assignment to list of strings (used as key in values map)
    public List<String> assignmentToKey(Map<Variable, String> assignment) {
        List<String> key = new ArrayList<>();
        for (Variable var : variables) {
            key.add(assignment.get(var));
        }
        return key;
    }

    public List<String> assignmentToKey(Map<Variable, String> assignment, List<Variable> orderedVars) {
        List<String> key = new ArrayList<>();
        for (Variable var : orderedVars) {
            key.add(assignment.get(var));
        }
        return key;
    }

    public List<Variable> getVariables() {
        return variables;
    }

    // Get probability value for a given assignment
    public double getValue(Map<Variable, String> assignment) {
        List<String> key = new ArrayList<>();
        for (Variable var : this.variables) {
            key.add(assignment.get(var));
        }
        return values.getOrDefault(key, 0.0);
    }

    // Multiply this factor with another factor
    public Factor multiply(Factor other) {
        // Create union of all variables
        List<Variable> newVariables = new ArrayList<>(this.variables);
        for (Variable var : other.variables) {
            if (!newVariables.contains(var)) {
                newVariables.add(var);
            }
        }

        // Generate all combinations for the new factor
        List<Map<Variable, String>> newAssignments = generateAllAssignments(newVariables);
        Map<List<String>, Double> newValues = new LinkedHashMap<>();
        int multCount = 0;

        for (Map<Variable, String> assignment : newAssignments) {
            // Project assignment to each factor
            Map<Variable, String> thisAssignment = new HashMap<>();
            Map<Variable, String> otherAssignment = new HashMap<>();

            for (Variable var : this.variables) {
                thisAssignment.put(var, assignment.get(var));
            }
            for (Variable var : other.variables) {
                otherAssignment.put(var, assignment.get(var));
            }

            // Get and multiply the probabilities
            List<String> thisKey = assignmentToKey(thisAssignment);
            List<String> otherKey = other.assignmentToKey(otherAssignment);

            double value1 = this.values.getOrDefault(thisKey, 0.0);
            double value2 = other.values.getOrDefault(otherKey, 0.0);
            double product = value1 * value2;
            multCount++;

            // Store result
            List<String> newKey = assignmentToKey(assignment, newVariables);
            newValues.put(newKey, product);
        }

        return new Factor(newVariables, newValues,
                this.additionCount + other.additionCount,
                this.multiplicationCount + other.multiplicationCount + multCount);
    }

    // Sum out a variable from this factor
    public Factor sumOut(Variable var) {
        if (!variables.contains(var)) {
            return this;
        }

        List<Variable> newVariables = new ArrayList<>(variables);
        newVariables.remove(var);

        if (newVariables.isEmpty()) {
            // Return a constant factor
            double sum = 0.0;
            int addCount = values.size() - 1;
            for (double value : values.values()) {
                sum += value;
            }

            Map<List<String>, Double> newValues = new HashMap<>();
            newValues.put(new ArrayList<>(), sum);

            return new Factor(newVariables, newValues,
                    this.additionCount + addCount,
                    this.multiplicationCount);
        }

        // Generate all reduced assignments (excluding the variable to eliminate)
        List<Map<Variable, String>> newAssignments = generateAllAssignments(newVariables);
        Map<List<String>, Double> newValues = new HashMap<>();
        int addCount = 0;

        for (Map<Variable, String> assignment : newAssignments) {
            double sum = 0.0;
            int valueCount = 0;

            for (String value : var.getOutcomes()) {
                // Extend assignment to include the eliminated variable
                Map<Variable, String> fullAssignment = new HashMap<>(assignment);
                fullAssignment.put(var, value);

                // Build key and sum over values
                List<String> key = assignmentToKey(fullAssignment, variables);
                sum += values.getOrDefault(key, 0.0);
                if (valueCount > 0) {
                    addCount++;
                }
                valueCount++;
            }

            List<String> newKey = assignmentToKey(assignment, newVariables);
            newValues.put(newKey, sum);
        }

        return new Factor(newVariables, newValues,
                this.additionCount + addCount,
                this.multiplicationCount);
    }

    // Return the list of all assignments in this factor
    public List<Map<Variable, String>> getAssignments() {
        List<Map<Variable, String>> assignments = new ArrayList<>();
        for (List<String> key : values.keySet()) {
            Map<Variable, String> assignment = new HashMap<>();
            for (int i = 0; i < variables.size(); i++) {
                assignment.put(variables.get(i), key.get(i));
            }
            assignments.add(assignment);
        }
        return assignments;
    }

    public int getAdditionCount() {
        return additionCount;
    }

    public int getMultiplicationCount() {
        return multiplicationCount;
    }

    // Print factor for debugging
    public void printFactor() {
        System.out.print("Factor over: ");
        for (Variable var : variables) {
            System.out.print(var.getName() + " ");
        }
        System.out.println();

        for (Map.Entry<List<String>, Double> entry : values.entrySet()) {
            List<String> assignment = entry.getKey();
            Double prob = entry.getValue();

            for (int i = 0; i < variables.size(); i++) {
                System.out.print(variables.get(i).getName() + "=" + assignment.get(i) + " ");
            }
            System.out.println("=> " + prob);
        }

        System.out.println("Additions so far: " + additionCount);
        System.out.println("Multiplications so far: " + multiplicationCount);
        System.out.println("-----------------------------");
    }
}
