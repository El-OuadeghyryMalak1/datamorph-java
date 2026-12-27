package ma.fsdm.converter;

import org.xml.sax.ErrorHandler;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;

import javax.xml.XMLConstants;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;

/** Vérifie qu'un document XML respecte un schéma XSD, avec le parser XML du JDK. */
public final class XsdValidator {

    private XsdValidator() {
    }

    /**
     * Renvoie la liste des erreurs (vide = le XML respecte le XSD), chacune avec ligne, colonne et raison.
     * Lève IllegalArgumentException si un des deux textes est vide ou si le XSD lui-même est invalide.
     */
    public static List<String> validate(String xml, String xsd) {
        if (xml == null || xml.isBlank()) throw new IllegalArgumentException("The XML document is empty.");
        if (xsd == null || xsd.isBlank()) throw new IllegalArgumentException("The XSD schema is empty.");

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

        List<String> errors = new ArrayList<>();
        try {
            Validator validator = schema.newValidator();
            validator.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            validator.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            validator.setErrorHandler(new ErrorHandler() { // continue après une erreur pour toutes les lister
                public void warning(SAXParseException e) {
                }

                public void error(SAXParseException e) {
                    errors.add(position(e));
                }

                public void fatalError(SAXParseException e) throws SAXParseException {
                    throw e; // XML mal formé : impossible de continuer
                }
            });
            validator.validate(new StreamSource(new StringReader(xml)));
        } catch (SAXException | IOException e) {
            errors.add(readableError("XML", e).getMessage());
        }
        return errors;
    }

    static IllegalArgumentException readableError(String document, Exception e) {
        String detail = e instanceof SAXParseException p ? position(p) : e.getMessage();
        return new IllegalArgumentException("Invalid " + document + ". " + detail);
    }

    private static String position(SAXParseException e) {
        return "Line %d, column %d: %s".formatted(e.getLineNumber(), e.getColumnNumber(), e.getMessage());
    }
}
