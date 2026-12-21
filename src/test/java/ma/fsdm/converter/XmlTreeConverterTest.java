package ma.fsdm.converter;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class XmlTreeConverterTest {

    private static final String XML = """
            <bibliotheque>
              <livre annee="1965">
                <titre>Dune</titre>
                <prix devise="MAD">120.50</prix>
              </livre>
              <livre annee="1943">
                <titre>Le Petit Prince</titre>
                <prix devise="EUR">8</prix>
              </livre>
            </bibliotheque>
            """;

    private static final String JSON = """
            { "bibliotheque": { "livre": [
                { "@annee": "1965", "titre": "Dune", "prix": { "@devise": "MAD", "#text": "120.50" } },
                { "@annee": "1943", "titre": "Le Petit Prince", "prix": { "@devise": "EUR", "#text": "8" } }
            ] } }
            """;

    @Test
    void xmlToJson() throws Exception {
        var mapper = new ObjectMapper();
        assertEquals(mapper.readTree(JSON), mapper.readTree(XmlTreeConverter.xmlToJson(XML)));
    }

    @Test
    void jsonToXml() {
        String xml = XmlTreeConverter.jsonToXml(JSON);
        assertTrue(xml.startsWith("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<bibliotheque>"), xml);
        assertTrue(xml.contains("<prix devise=\"MAD\">120.50</prix>"), xml);
    }

    @Test
    void xmlToYamlAndBack() {
        String yaml = XmlTreeConverter.xmlToYaml(XML);
        assertTrue(yaml.contains("titre: Dune"), yaml);
        assertEquals(XmlTreeConverter.xmlToJson(XML), XmlTreeConverter.xmlToJson(XmlTreeConverter.yamlToXml(yaml)));
    }

    @Test
    void roundTripKeepsTheSameContent() {
        String back = XmlTreeConverter.jsonToXml(XmlTreeConverter.xmlToJson(XML));
        assertEquals(XmlTreeConverter.xmlToJson(XML), XmlTreeConverter.xmlToJson(back));
    }

    @Test
    void malformedXmlGivesLineAndColumn() {
        var error = assertThrows(IllegalArgumentException.class,
                () -> XmlTreeConverter.xmlToJson("<livre>\n<titre>Dune</livre>"));
        assertTrue(error.getMessage().startsWith("XML invalide, ligne 2"), error.getMessage());
    }

    @Test
    void malformedJsonGivesLineAndColumn() {
        var error = assertThrows(IllegalArgumentException.class,
                () -> XmlTreeConverter.jsonToXml("{ \"livre\": "));
        assertTrue(error.getMessage().startsWith("JSON invalide, ligne 1"), error.getMessage());
    }

    @Test
    void jsonNeedsExactlyOneRoot() {
        assertThrows(IllegalArgumentException.class, () -> XmlTreeConverter.jsonToXml("{ \"a\": 1, \"b\": 2 }"));
    }

    @Test
    void doctypeIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> XmlTreeConverter.xmlToJson(
                "<!DOCTYPE a [<!ENTITY x SYSTEM \"file:///C:/Windows/win.ini\">]><a>&x;</a>"));
    }
}
