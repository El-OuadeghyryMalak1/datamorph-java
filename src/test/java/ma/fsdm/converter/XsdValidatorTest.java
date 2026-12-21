package ma.fsdm.converter;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class XsdValidatorTest {

    // Réutilisé par ConverterServiceTest
    static final String XSD = """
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
    void validXmlIsAccepted() {
        assertDoesNotThrow(() -> XsdValidator.validate("<livre annee=\"2024\"><titre>Dune</titre></livre>", XSD));
    }

    @Test
    void invalidXmlIsRejectedWithLineAndColumn() {
        var error = assertThrows(IllegalArgumentException.class,
                () -> XsdValidator.validate("<livre annee=\"hier\"><titre>Dune</titre></livre>", XSD));
        assertTrue(error.getMessage().startsWith("XML invalide, ligne 1, colonne"), error.getMessage());
    }

    @Test
    void brokenXsdIsReported() {
        var error = assertThrows(IllegalArgumentException.class,
                () -> XsdValidator.validate("<livre/>", "<xs:schema>pas fini"));
        assertTrue(error.getMessage().startsWith("XSD invalide"), error.getMessage());
    }

    @Test
    void externalFilesCannotBeRead() {
        String xxe = """
                <!DOCTYPE livre [<!ENTITY secret SYSTEM "file:///C:/Windows/win.ini">]>
                <livre annee="2024"><titre>&secret;</titre></livre>
                """;
        assertThrows(IllegalArgumentException.class, () -> XsdValidator.validate(xxe, XSD));
    }
}
