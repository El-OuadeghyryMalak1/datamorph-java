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

public final class XsdValidator {

    private XsdValidator() {
    }

    public static List<String> validate(String xml, String xsd) {
        if (xml == null || xml.isBlank()) throw new IllegalArgumentException("The XML document is empty.");
        if (xsd == null || xsd.isBlank()) throw new IllegalArgumentException("The XSD schema is empty.");

        Schema schema;
        try {
            SchemaFactory factory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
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
            validator.setErrorHandler(new ErrorHandler() {
                public void warning(SAXParseException e) {
                }

                public void error(SAXParseException e) {
                    errors.add(position(e));
                }

                public void fatalError(SAXParseException e) throws SAXParseException {
                    throw e;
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
