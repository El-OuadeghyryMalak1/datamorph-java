package ma.fsdm.converter;

import org.junit.jupiter.api.Test;

import static ma.fsdm.converter.XsdValidatorTest.XSD;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConverterServiceTest {

    private static final String VALID_XML = "<livre annee=\"2024\"><titre>Dune</titre></livre>";

    @Test
    void xsdIsOptional() {
        String json = ConverterService.convert("xml-to-json", "<catalogue><produit>Stylo</produit></catalogue>", null);
        assertTrue(json.contains("\"produit\" : \"Stylo\""), json);
    }

    @Test
    void validXmlWithXsdIsConverted() {
        String yaml = ConverterService.convert("xml-to-yaml", VALID_XML, XSD);
        assertTrue(yaml.contains("titre: Dune"), yaml);
    }

    @Test
    void inputXmlIsCheckedBeforeConversion() {
        var error = assertThrows(IllegalArgumentException.class,
                () -> ConverterService.convert("xml-to-json", "<livre><titre>Dune</titre></livre>", XSD));
        assertTrue(error.getMessage().startsWith("XML invalide, ligne 1"), error.getMessage());
    }

    @Test
    void producedXmlIsCheckedAfterConversion() {
        var error = assertThrows(IllegalArgumentException.class,
                () -> ConverterService.convert("json-to-xml", "{ \"livre\": { \"titre\": \"Dune\" } }", XSD));
        assertTrue(error.getMessage().startsWith("Le XML produit ne respecte pas le XSD."), error.getMessage());
    }

    @Test
    void yamlToXmlWithXsd() {
        String xml = ConverterService.convert("yaml-to-xml", "livre:\n  '@annee': '2024'\n  titre: Dune\n", XSD);
        assertTrue(xml.contains("<livre annee=\"2024\">"), xml);
    }

    @Test
    void emptyInputAndUnknownModeAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> ConverterService.convert("xml-to-json", "  ", null));
        assertThrows(IllegalArgumentException.class, () -> ConverterService.convert("xml-to-pdf", VALID_XML, null));
    }
}
