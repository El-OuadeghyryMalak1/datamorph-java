package ma.fsdm.converter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * Génère un schéma XSD à partir d'un arbre (venu d'un XML, d'un JSON ou d'un YAML).
 * L'XSD est « deviné » : noms des éléments, attributs (@), texte (#text), éléments répétés,
 * et un type simple par valeur (nombre, booléen, date, sinon texte).
 */
public final class XsdGenerator {

    private static final Map<String, Pattern> TYPES = new LinkedHashMap<>();

    static {
        TYPES.put("xs:boolean", Pattern.compile("true|false"));
        TYPES.put("xs:integer", Pattern.compile("-?\\d+"));
        TYPES.put("xs:decimal", Pattern.compile("-?\\d+(\\.\\d+)?"));
        TYPES.put("xs:date", Pattern.compile("\\d{4}-\\d{2}-\\d{2}"));
        TYPES.put("xs:dateTime", Pattern.compile("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}(:\\d{2}(\\.\\d+)?)?(Z|[+-]\\d{2}:\\d{2})?"));
    }

    private XsdGenerator() {
    }

    /** L'arbre doit avoir une seule clé racine : { "bibliotheque": { ... } }. */
    public static String generate(JsonNode tree) {
        String root = tree.fieldNames().next();
        List<String> lines = new ArrayList<>();
        lines.add("<?xml version=\"1.0\" encoding=\"UTF-8\"?>");
        lines.add("<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">");
        element(lines, root, List.of(tree.get(root)), "  ", false, false);
        lines.add("</xs:schema>");
        return String.join("\n", lines) + "\n";
    }

    /** Une même balise peut apparaître plusieurs fois : on regarde tous ses exemples (samples). */
    private static void element(List<String> lines, String name, List<JsonNode> samples, String pad,
                                boolean optional, boolean repeated) {
        String open = pad + "<xs:element name=\"" + name + "\""
                + (optional ? " minOccurs=\"0\"" : "") + (repeated ? " maxOccurs=\"unbounded\"" : "");

        if (samples.stream().noneMatch(JsonNode::isObject)) {
            lines.add(open + " type=\"" + simpleType(samples) + "\"/>");
            return;
        }

        // <prix>8</prix> à côté de <prix devise="EUR">8</prix> : le premier devient { "#text": "8" }
        List<JsonNode> objects = samples.stream().map(XsdGenerator::asObject).toList();
        Set<String> keys = new LinkedHashSet<>();
        objects.forEach(o -> o.fieldNames().forEachRemaining(keys::add));
        Predicate<String> inAll = key -> objects.stream().allMatch(o -> o.has(key));

        List<String> attributes = keys.stream()
                .filter(k -> k.startsWith("@") && !k.startsWith("@xmlns"))
                .map(k -> "<xs:attribute name=\"" + k.substring(1) + "\" type=\"" + simpleType(valuesOf(objects, k)) + "\""
                        + (inAll.test(k) ? " use=\"required\"" : "") + "/>")
                .toList();
        boolean hasText = keys.contains("#text");
        List<String> children = keys.stream().filter(k -> !k.startsWith("@") && !k.equals("#text")).toList();

        lines.add(open + ">");
        if (children.isEmpty() && hasText) {
            List<JsonNode> texts = objects.stream()
                    .map(o -> o.has("#text") ? o.get("#text") : JsonNodeFactory.instance.textNode(""))
                    .toList();
            lines.add(pad + "  <xs:complexType>");
            lines.add(pad + "    <xs:simpleContent>");
            lines.add(pad + "      <xs:extension base=\"" + simpleType(texts) + "\">");
            attributes.forEach(a -> lines.add(pad + "        " + a));
            lines.add(pad + "      </xs:extension>");
            lines.add(pad + "    </xs:simpleContent>");
            lines.add(pad + "  </xs:complexType>");
        } else {
            lines.add(pad + "  <xs:complexType" + (hasText ? " mixed=\"true\"" : "") + ">");
            if (!children.isEmpty()) {
                lines.add(pad + "    <xs:sequence>");
                for (String key : children) {
                    List<JsonNode> values = valuesOf(objects, key);
                    List<JsonNode> childSamples = new ArrayList<>();
                    values.forEach(v -> {
                        if (v.isArray()) v.forEach(childSamples::add);
                        else childSamples.add(v);
                    });
                    element(lines, key, childSamples, pad + "      ", !inAll.test(key), values.stream().anyMatch(JsonNode::isArray));
                }
                lines.add(pad + "    </xs:sequence>");
            }
            attributes.forEach(a -> lines.add(pad + "    " + a));
            lines.add(pad + "  </xs:complexType>");
        }
        lines.add(pad + "</xs:element>");
    }

    /** Le type le plus précis qui convient à TOUTES les valeurs vues (sinon xs:string). */
    private static String simpleType(List<JsonNode> values) {
        return TYPES.entrySet().stream()
                .filter(type -> values.stream().allMatch(v -> type.getValue().matcher(v.isNull() ? "" : v.asText()).matches()))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse("xs:string");
    }

    private static List<JsonNode> valuesOf(List<JsonNode> objects, String key) {
        return objects.stream().filter(o -> o.has(key)).map(o -> o.get(key)).toList();
    }

    private static JsonNode asObject(JsonNode sample) {
        if (sample.isObject()) {
            return sample;
        }
        ObjectNode wrapper = JsonNodeFactory.instance.objectNode();
        wrapper.set("#text", sample);
        return wrapper;
    }
}
