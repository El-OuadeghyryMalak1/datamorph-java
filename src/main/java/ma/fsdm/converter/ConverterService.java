package ma.fsdm.converter;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * Conversion d'un format vers un autre, en passant par un arbre :
 * texte (DE : xml | json | yaml) -> arbre -> texte (VERS : xml | json | yaml | xsd).
 * Erreurs : IllegalArgumentException = faute dans les données de l'utilisateur ; IllegalStateException = bug.
 */
public final class ConverterService {

    private ConverterService() {
    }

    public static String convert(String from, String to, String input) {
        if (from == null || to == null) {
            throw new IllegalArgumentException("Choose a source format and a target format.");
        }
        if (input == null || input.isBlank()) {
            throw new IllegalArgumentException("The input is empty.");
        }
        JsonNode tree = XmlTreeConverter.read(from, input);
        // XML et XSD ont besoin d'un seul élément racine : { "bibliotheque": { ... } }
        if (!tree.isObject() || tree.size() != 1 || tree.elements().next().isArray()) {
            throw new IllegalArgumentException("Exactly one root key is required: it becomes the root element of the XML.");
        }
        return to.equals("xsd") ? XsdGenerator.generate(tree) : XmlTreeConverter.write(to, tree);
    }
}
