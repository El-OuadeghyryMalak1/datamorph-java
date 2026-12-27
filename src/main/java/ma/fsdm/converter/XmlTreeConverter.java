package ma.fsdm.converter;

import com.fasterxml.jackson.core.JsonLocation;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.dataformat.yaml.YAMLGenerator;
import com.fasterxml.jackson.dataformat.yaml.YAMLMapper;
import org.w3c.dom.DOMException;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.Map;

/**
 * Lit et écrit XML, JSON et YAML en passant par un arbre Jackson.
 * Règles : "@nom" = attribut, "#text" = texte d'un élément qui a aussi des attributs ou des enfants,
 * élément répété = liste.
 * shortcut: toutes les valeurs restent des textes et l'ordre entre enfants de noms différents n'est pas gardé ;
 * suffisant pour des données (pas pour du texte mixte type XHTML).
 */
public final class XmlTreeConverter {

    private static final ObjectMapper JSON = JsonMapper.builder()
            .enable(SerializationFeature.INDENT_OUTPUT)
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS) // garde "8.50" tel quel
            .build();

    private static final ObjectMapper YAML = YAMLMapper.builder()
            .disable(YAMLGenerator.Feature.WRITE_DOC_START_MARKER)
            .enable(YAMLGenerator.Feature.MINIMIZE_QUOTES)
            .enable(YAMLGenerator.Feature.ALWAYS_QUOTE_NUMBERS_AS_STRINGS) // "120.50" reste un texte, sinon relu 120.5
            .build();

    private XmlTreeConverter() {
    }

    /** Lit un texte (format : xml, json ou yaml) et renvoie l'arbre. */
    public static JsonNode read(String format, String text) {
        return switch (format) {
            case "xml" -> toTree(text);
            case "json" -> readWith(JSON, text, "JSON");
            case "yaml" -> readWith(YAML, text, "YAML");
            default -> throw new IllegalArgumentException("Unknown source format: " + format + ". Choose xml, json or yaml.");
        };
    }

    /** Écrit l'arbre dans un format : xml, json ou yaml. L'arbre doit avoir une seule clé racine. */
    public static String write(String format, JsonNode tree) {
        return switch (format) {
            case "xml" -> toXml(tree);
            case "json" -> writeWith(JSON, tree);
            case "yaml" -> writeWith(YAML, tree);
            default -> throw new IllegalArgumentException("Unknown target format: " + format + ". Choose xml, json, yaml or xsd.");
        };
    }

    // ===== XML -> arbre =====

    private static JsonNode toTree(String xml) {
        Element root = parse(xml);
        return JSON.createObjectNode().set(root.getTagName(), toNode(root));
    }

    private static Element parse(String xml) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            // Sécurité (XXE) : on refuse tout DOCTYPE, inutile pour des données
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            DocumentBuilder builder = factory.newDocumentBuilder();
            builder.setErrorHandler(new DefaultHandler()); // lève l'erreur au lieu de l'afficher dans la console
            return builder.parse(new InputSource(new StringReader(xml))).getDocumentElement();
        } catch (SAXException | IOException e) {
            throw XsdValidator.readableError("XML", e);
        } catch (ParserConfigurationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static JsonNode toNode(Element element) {
        ObjectNode node = JSON.createObjectNode();

        NamedNodeMap attributes = element.getAttributes();
        for (int i = 0; i < attributes.getLength(); i++) {
            Node attribute = attributes.item(i);
            node.put("@" + attribute.getNodeName(), attribute.getNodeValue());
        }

        StringBuilder text = new StringBuilder();
        NodeList children = element.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node child = children.item(i);
            if (child instanceof Element childElement) {
                addChild(node, childElement.getTagName(), toNode(childElement));
            } else if (child.getNodeType() == Node.TEXT_NODE || child.getNodeType() == Node.CDATA_SECTION_NODE) {
                text.append(child.getNodeValue());
            }
        }

        String value = text.toString().strip();
        if (node.isEmpty()) {
            return JSON.getNodeFactory().textNode(value); // <titre>Dune</titre> -> "titre": "Dune"
        }
        if (!value.isEmpty()) {
            node.put("#text", value);
        }
        return node;
    }

    /** Le 2e enfant du même nom transforme la valeur en liste. */
    private static void addChild(ObjectNode parent, String name, JsonNode child) {
        JsonNode existing = parent.get(name);
        if (existing == null) {
            parent.set(name, child);
        } else if (existing instanceof ArrayNode list) {
            list.add(child);
        } else {
            parent.putArray(name).add(existing).add(child);
        }
    }

    // ===== arbre -> XML =====

    private static String toXml(JsonNode tree) {
        try {
            Document document = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
            Map.Entry<String, JsonNode> root = tree.properties().iterator().next();
            append(document, document, root.getKey(), root.getValue());
            return serialize(document);
        } catch (DOMException e) {
            throw new IllegalArgumentException(
                    "A key is not a valid XML name (space, or digit at the start?): " + e.getMessage());
        } catch (ParserConfigurationException | TransformerException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void append(Document document, Node parent, String name, JsonNode value) {
        if (value.isArray()) {
            for (JsonNode item : value) {
                append(document, parent, name, item); // une liste = l'élément répété
            }
            return;
        }
        Element element = document.createElement(name);
        parent.appendChild(element);

        if (!value.isObject()) {
            if (!value.isNull()) {
                element.setTextContent(value.asText());
            }
            return;
        }
        for (Map.Entry<String, JsonNode> field : value.properties()) {
            String key = field.getKey();
            if (key.equals("#text")) {
                element.appendChild(document.createTextNode(field.getValue().asText()));
            } else if (key.startsWith("@")) {
                element.setAttribute(key.substring(1), field.getValue().asText());
            } else {
                append(document, element, key, field.getValue());
            }
        }
    }

    private static String serialize(Document document) throws TransformerException {
        Transformer transformer = TransformerFactory.newInstance().newTransformer();
        // Déclaration ajoutée à la main : sinon le JDK la colle à la racine, sans retour à la ligne
        transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "yes");
        transformer.setOutputProperty(OutputKeys.INDENT, "yes");
        transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2");
        StringWriter out = new StringWriter();
        transformer.transform(new DOMSource(document), new StreamResult(out));
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n" + out;
    }

    // ===== Jackson =====

    private static JsonNode readWith(ObjectMapper mapper, String text, String format) {
        try {
            return mapper.readTree(text);
        } catch (JsonProcessingException e) {
            JsonLocation where = e.getLocation();
            String position = where == null ? "" : ". Line %d, column %d".formatted(where.getLineNr(), where.getColumnNr());
            throw new IllegalArgumentException("Invalid " + format + position + ": " + e.getOriginalMessage());
        }
    }

    private static String writeWith(ObjectMapper mapper, JsonNode tree) {
        try {
            return mapper.writeValueAsString(tree);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e); // impossible : l'arbre vient de nous
        }
    }
}
