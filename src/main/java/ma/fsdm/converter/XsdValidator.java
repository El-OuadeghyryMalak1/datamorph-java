package ma.fsdm.converter;

import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;

import javax.xml.XMLConstants;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import java.io.IOException;
import java.io.StringReader;

/** Vérifie qu'un document XML respecte un schéma XSD, avec le parser XML du JDK. */
public final class XsdValidator {

    private XsdValidator() {
    }

    /** Ne renvoie rien si le XML est valide ; sinon lève IllegalArgumentException avec ligne, colonne et raison. */
    public static void validate(String xml, String xsd) {
        Schema schema;
        try {
            SchemaFactory factory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
            // Sécurité (XXE) : le texte vient de l'utilisateur, on interdit la lecture de fichiers ou d'URL qu'il citerait
            factory.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            schema = factory.newSchema(new StreamSource(new StringReader(xsd)));
        } catch (SAXException e) {
            throw readableError("XSD", e);
        }

        try {
            Validator validator = schema.newValidator();
            validator.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            validator.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            validator.validate(new StreamSource(new StringReader(xml)));
        } catch (SAXException | IOException e) {
            throw readableError("XML", e);
        }
    }

    static IllegalArgumentException readableError(String document, Exception e) {
        if (e instanceof SAXParseException p) {
            return new IllegalArgumentException("%s invalide, ligne %d, colonne %d : %s"
                    .formatted(document, p.getLineNumber(), p.getColumnNumber(), p.getMessage()));
        }
        return new IllegalArgumentException(document + " invalide : " + e.getMessage());
    }
}
