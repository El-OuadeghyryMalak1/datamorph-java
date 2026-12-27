package ma.fsdm.converter;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class XsdValidatorTest {

    private static final String XSD = """
            <xs:schema xmlns:xs="http://www.w3.org/2001/XMLSchema">
              <xs:element name="livre">
                <xs:complexType>
                  <xs:sequence>
                    <xs:element name="titre" type="xs:string"/>
                  </xs:sequence>
                  <xs:attribute name="annee" type="xs:gYear" use="required"/>
                </xs:complexType>
              </xs:element>
            </xs:schema>
            """;

    @Test
    void validXmlHasNoErrors() {
        assertEquals(List.of(), XsdValidator.validate("<livre annee=\"2024\"><titre>Dune</titre></livre>", XSD));
    }

    @Test
    void invalidXmlGivesLineAndColumn() {
        List<String> errors = XsdValidator.validate("<livre annee=\"hier\"><titre>Dune</titre></livre>", XSD);
        assertFalse(errors.isEmpty());
        assertTrue(errors.get(0).startsWith("Ligne 1, colonne"), errors.get(0));
    }

    @Test
    void allErrorsAreListed() {
        List<String> errors = XsdValidator.validate("<livre annee=\"hier\"><auteur>X</auteur></livre>", XSD);
        assertTrue(errors.size() >= 2, errors.toString());
    }

    @Test
    void brokenOrEmptyXsdIsRejected() {
        var error = assertThrows(IllegalArgumentException.class, () -> XsdValidator.validate("<livre/>", "<xs:schema>pas fini"));
        assertTrue(error.getMessage().startsWith("XSD invalide"), error.getMessage());
        assertThrows(IllegalArgumentException.class, () -> XsdValidator.validate("<livre/>", " "));
    }

    @Test
    void externalFilesCannotBeRead() {
        String xxe = """
                <!DOCTYPE livre [<!ENTITY secret SYSTEM "file:///C:/Windows/win.ini">]>
                <livre annee="2024"><titre>&secret;</titre></livre>
                """;
        assertFalse(XsdValidator.validate(xxe, XSD).isEmpty());
    }
}
