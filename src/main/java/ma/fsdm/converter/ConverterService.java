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
            throw new IllegalArgumentException("Il faut choisir un format DE et un format VERS.");
        }
        if (input == null || input.isBlank()) {
            throw new IllegalArgumentException("Le texte à convertir est vide.");
        }
        JsonNode tree = XmlTreeConverter.read(from, input);
        // XML et XSD ont besoin d'un seul élément racine : { "bibliotheque": { ... } }
        if (!tree.isObject() || tree.size() != 1 || tree.elements().next().isArray()) {
            throw new IllegalArgumentException("Il faut exactement une clé racine, qui sera l'élément racine du XML.");
        }
        return to.equals("xsd") ? XsdGenerator.generate(tree) : XmlTreeConverter.write(to, tree);
    }
}
