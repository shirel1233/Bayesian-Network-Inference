import java.io.*;
import java.util.*;
import javax.xml.parsers.*;
import org.w3c.dom.*;
import org.xml.sax.SAXException;

// Responsible for parsing the input file and constructing the Bayesian Network
class InputParser {

    // Parses the input file (which contains the XML filename and queries) and builds the network
    public static Network parseInput(String inputFileName) throws IOException, ParserConfigurationException, SAXException {
        BufferedReader reader = new BufferedReader(new FileReader(inputFileName));
        String xmlFileName = reader.readLine();  // First line is the XML file name

        // Parse the XML file to create the network structure
        Network network = parseXML(xmlFileName);

        // Read the rest of the file (queries), ignoring empty lines
        String line;
        while ((line = reader.readLine()) != null) {
            if (!line.trim().isEmpty()) {
                network.addQuery(line);
            }
        }

        reader.close();
        return network;
    }

    // Parses the XML file and constructs the Network object with its variables and CPTs
    private static Network parseXML(String xmlFileName) throws ParserConfigurationException, SAXException, IOException {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        DocumentBuilder builder = factory.newDocumentBuilder();
        Document doc = builder.parse(new File(xmlFileName));
        doc.getDocumentElement().normalize();

        Network network = new Network();

        // Step 1: Parse all variables and add them to the network
        NodeList variableNodes = doc.getElementsByTagName("VARIABLE");
        for (int i = 0; i < variableNodes.getLength(); i++) {
            Element variableElement = (Element) variableNodes.item(i);
            String name = variableElement.getElementsByTagName("NAME").item(0).getTextContent();

            // Parse the possible outcomes for this variable
            List<String> outcomes = new ArrayList<>();
            NodeList outcomeNodes = variableElement.getElementsByTagName("OUTCOME");
            for (int j = 0; j < outcomeNodes.getLength(); j++) {
                outcomes.add(outcomeNodes.item(j).getTextContent());
            }

            network.addVariable(new Variable(name, outcomes));
        }

        // Step 2: Parse all definitions (CPTs) after all variables are known
        NodeList definitionNodes = doc.getElementsByTagName("DEFINITION");
        for (int i = 0; i < definitionNodes.getLength(); i++) {
            Element definitionElement = (Element) definitionNodes.item(i);

            // Get the variable for which this CPT is defined
            String forVarName = definitionElement.getElementsByTagName("FOR").item(0).getTextContent();
            Variable forVar = network.getVariable(forVarName);

            // Get the list of parent variables (GIVEN)
            List<Variable> givenVars = new ArrayList<>();
            NodeList givenNodes = definitionElement.getElementsByTagName("GIVEN");
            for (int j = 0; j < givenNodes.getLength(); j++) {
                String givenVarName = givenNodes.item(j).getTextContent();
                givenVars.add(network.getVariable(givenVarName));
            }

            // Parse the probability table values
            String tableText = definitionElement.getElementsByTagName("TABLE").item(0).getTextContent();
            String[] probStrings = tableText.trim().split("\\s+");
            double[] probabilities = new double[probStrings.length];
            for (int j = 0; j < probStrings.length; j++) {
                probabilities[j] = Double.parseDouble(probStrings[j]);
            }

            // Create and add the CPT to the network
            CPT cpt = new CPT(forVar, givenVars, probabilities);
            network.addCPT(cpt);

            /*
            // Debug printing of CPTs — can be uncommented for debugging purposes
            System.out.println("CPT for variable: " + forVar.getName());
            System.out.print("Parents: ");
            for (Variable parent : givenVars) {
                System.out.print(parent.getName() + " ");
            }
            System.out.println();

            int numParents = givenVars.size();
            int idx = 0;

            if (numParents == 0) {
                System.out.println("No parents.");
                System.out.println("P(" + forVar.getName() + "=true) = " + probabilities[0] + " , P(" + forVar.getName() + "=false) = " + probabilities[1]);
            } else {
                int numParentCombinations = (int) Math.pow(2, numParents); // Assuming binary outcomes
                for (int m = 0; m < numParentCombinations; m++) {
                    String binary = String.format("%" + numParents + "s", Integer.toBinaryString(m)).replace(' ', '0');
                    System.out.print("Parents assignment: ");
                    for (int j = 0; j < numParents; j++) {
                        System.out.print(givenVars.get(j).getName() + "=" + (binary.charAt(j) == '0' ? "true" : "false") + " ");
                    }

                    System.out.println("| P(" + forVar.getName() + "=true) = " + probabilities[idx] + " , P(" + forVar.getName() + "=false) = " + probabilities[idx + 1]);
                    idx += 2;
                }
            }
            System.out.println("--------------------------------------------------");
            */

            // Add parent-child relationships to the graph structure
            for (Variable parent : givenVars) {
                network.addEdge(parent, forVar);
            }
        }

        return network;
    }
}
