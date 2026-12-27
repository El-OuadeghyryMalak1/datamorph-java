package ma.fsdm.converter;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class XmlTreeConverterTest {

    static final String XML = """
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
    void xmlBecomesTreeWithAtAndTextRules() throws Exception {
        assertEquals(new ObjectMapper().readTree(JSON), XmlTreeConverter.read("xml", XML));
    }

    @Test
    void treeBecomesIndentedXml() {
        String xml = XmlTreeConverter.write("xml", XmlTreeConverter.read("json", JSON));
        assertTrue(xml.startsWith("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<bibliotheque>"), xml);
        assertTrue(xml.contains("<prix devise=\"MAD\">120.50</prix>"), xml);
    }

    @Test
    void yamlKeepsNumberLikeTextsExact() {
        String yaml = XmlTreeConverter.write("yaml", XmlTreeConverter.read("xml", XML));
        assertTrue(yaml.contains("\"120.50\""), yaml); // sans guillemets, relu comme 120.5
        assertEquals(XmlTreeConverter.read("xml", XML), XmlTreeConverter.read("yaml", yaml));
    }

    @Test
    void malformedTextsGiveLineAndColumn() {
        var xml = assertThrows(IllegalArgumentException.class, () -> XmlTreeConverter.read("xml", "<livre>\n<titre>Dune</livre>"));
        assertTrue(xml.getMessage().startsWith("XML invalide. Ligne 2"), xml.getMessage());
        var json = assertThrows(IllegalArgumentException.class, () -> XmlTreeConverter.read("json", "{ \"livre\": "));
        assertTrue(json.getMessage().startsWith("JSON invalide. Ligne 1"), json.getMessage());
    }

    @Test
    void doctypeIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> XmlTreeConverter.read("xml",
                "<!DOCTYPE a [<!ENTITY x SYSTEM \"file:///C:/Windows/win.ini\">]><a>&x;</a>"));
    }
}
