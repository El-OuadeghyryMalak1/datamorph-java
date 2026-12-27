package ma.fsdm.converter;

import org.junit.jupiter.api.Test;

import static ma.fsdm.converter.XmlTreeConverterTest.XML;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConverterServiceTest {

    private static String convert(String from, String to, String input) {
        return ConverterService.convert(from, to, input);
    }

    @Test
    void roundTripXmlJsonXmlKeepsTheSameContent() {
        String back = convert("json", "xml", convert("xml", "json", XML));
        assertEquals(convert("xml", "json", XML), convert("xml", "json", back));
    }

    @Test
    void roundTripXmlYamlXmlKeepsTheSameContent() {
        String back = convert("yaml", "xml", convert("xml", "yaml", XML));
        assertEquals(convert("xml", "json", XML), convert("xml", "json", back));
    }

    @Test
    void jsonToYamlAndBack() {
        String json = convert("xml", "json", XML);
        assertEquals(json, convert("yaml", "json", convert("json", "yaml", json)));
    }

    @Test
    void generatedXsdValidatesTheSourceXml() {
        String xsd = convert("xml", "xsd", XML);
        assertTrue(xsd.contains("name=\"livre\" maxOccurs=\"unbounded\""), xsd);
        assertTrue(xsd.contains("name=\"annee\" type=\"xs:integer\" use=\"required\""), xsd);
        assertTrue(xsd.contains("base=\"xs:decimal\""), xsd);
        assertTrue(XsdValidator.validate(XML, xsd).isEmpty());
    }

    @Test
    void elementMissingSometimesBecomesOptional() {
        String yaml = "carnet:\n  contact:\n    - nom: Ali\n      tel: \"0600\"\n    - nom: Sara\n";
        String xsd = convert("yaml", "xsd", yaml);
        assertTrue(xsd.contains("name=\"tel\" minOccurs=\"0\""), xsd);
        assertTrue(XsdValidator.validate(convert("yaml", "xml", yaml), xsd).isEmpty());
    }

    @Test
    void generatedXsdRejectsWrongValues() {
        String xsd = convert("xml", "xsd", XML);
        assertTrue(XsdValidator.validate(XML.replace("1965", "hier"), xsd).get(0).contains("hier"));
    }

    @Test
    void badRequestsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> convert("json", "xml", "{ \"a\": \"1\", \"b\": \"2\" }"));
        assertThrows(IllegalArgumentException.class, () -> convert("xml", "json", "  "));
        assertThrows(IllegalArgumentException.class, () -> convert("xml", "pdf", XML));
        assertThrows(IllegalArgumentException.class, () -> convert(null, "json", XML));
    }
}
