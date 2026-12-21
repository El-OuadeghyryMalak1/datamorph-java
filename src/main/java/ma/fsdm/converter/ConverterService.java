package ma.fsdm.converter;

/**
 * Point d'entrée unique : un mode, un texte, un XSD optionnel.
 * Erreurs : IllegalArgumentException = faute dans les données de l'utilisateur ; IllegalStateException = bug.
 */
public final class ConverterService {

    private ConverterService() {
    }

    public static String convert(String mode, String input, String xsd) {
        if (input == null || input.isBlank()) {
            throw new IllegalArgumentException("Le texte à convertir est vide.");
        }
        return switch (mode) {
            case "xml-to-json" -> XmlTreeConverter.xmlToJson(checkInput(input, xsd));
            case "xml-to-yaml" -> XmlTreeConverter.xmlToYaml(checkInput(input, xsd));
            case "json-to-xml" -> checkOutput(XmlTreeConverter.jsonToXml(input), xsd);
            case "yaml-to-xml" -> checkOutput(XmlTreeConverter.yamlToXml(input), xsd);
            default -> throw new IllegalArgumentException(
                    "Mode inconnu : " + mode + ". Modes possibles : xml-to-json, xml-to-yaml, json-to-xml, yaml-to-xml.");
        };
    }

    /** XML reçu : vérifié AVANT la conversion (si un XSD est fourni). */
    private static String checkInput(String xml, String xsd) {
        if (hasXsd(xsd)) {
            XsdValidator.validate(xml, xsd);
        }
        return xml;
    }

    /** XML produit : vérifié APRÈS la conversion, car on ne peut pas valider du JSON/YAML avec un XSD. */
    private static String checkOutput(String xml, String xsd) {
        if (hasXsd(xsd)) {
            try {
                XsdValidator.validate(xml, xsd);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Le XML produit ne respecte pas le XSD. " + e.getMessage());
            }
        }
        return xml;
    }

    private static boolean hasXsd(String xsd) {
        return xsd != null && !xsd.isBlank();
    }
}
