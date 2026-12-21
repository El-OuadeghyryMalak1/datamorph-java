package ma.fsdm.etml;

import org.junit.jupiter.api.Test;
import org.xml.sax.SAXParseException;

import javax.xml.XMLConstants;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import java.io.File;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Vérifie les fichiers de la phase 1 avec le validateur XSD intégré au JDK (sans JAXB).
class EtmlSchemaTest {

    private static Validator validator() throws Exception {
        return SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI)
                .newSchema(new File("src/main/resources/xsd/etml.xsd"))
                .newValidator();
    }

    @Test
    void validJournalIsAccepted() throws Exception {
        validator().validate(new StreamSource(new File("exemples/journal.xml")));
    }

    @Test
    void invalidJournalIsRejected() {
        SAXParseException error = assertThrows(SAXParseException.class,
                () -> validator().validate(new StreamSource(new File("exemples/journal-invalide.xml"))));
        System.out.println("Ligne " + error.getLineNumber() + ", colonne " + error.getColumnNumber() + " : " + error.getMessage());
        assertTrue(error.getMessage().contains("natation"));
    }
}
