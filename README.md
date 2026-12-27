<p align="center">
  <img src="docs/banner.svg" alt="DataMorph: XML, JSON, YAML and XSD" width="100%">
</p>

<p align="center">
  <b>Paste a document, pick a format, get the result.</b><br>
  XML ⇄ JSON ⇄ YAML conversion, XSD generation and XSD validation, in one web page.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Java-21-ea580c?logo=openjdk&logoColor=white" alt="Java 21">
  <img src="https://img.shields.io/badge/Jakarta%20EE-11-1424c8" alt="Jakarta EE 11">
  <img src="https://img.shields.io/badge/tests-17%20passing-4f5bff" alt="17 tests passing">
</p>

---

## Quick start

```bash
./mvnw package          # Windows: mvnw.cmd package
```

1. Copy `target/converter.war` into `standalone/deployments/` of WildFly (tested with WildFly 42).
2. Start `bin/standalone.bat` (or `.sh`).
3. Open **http://localhost:8080/converter/**.

Needs JDK 21. Maven is included (wrapper). To run the tests: `./mvnw test`.

> Also available in Node.js: [datamorph-nodejs](https://github.com/El-OuadeghyryMalak1/datamorph-nodejs). Same interface, same API.

## The two tabs

**Convert**: pick a source and a target, then press **Convert** (or Ctrl + Enter).

<img src="docs/convert.jpg" alt="Convert tab: XML converted to JSON" width="100%">

**Validate with XSD**: paste an XML and an XSD, then press **Check document**. Click an error to jump to its line.

<img src="docs/validate.jpg" alt="Validate tab: the faulty line is selected" width="100%">

## Try it in one minute

1. Click **Example**: a small library of books appears in XML.
2. Choose **JSON** as target, then **Convert**.
3. Choose **XSD** as target: the schema is generated from the data.
4. Click **Validate with this XSD →**: the document is valid ✓.
5. In `document.xml`, change `year="1965"` to `year="unknown"`, then **Check document**: the error points to line 3 ✗.
6. Back in Convert, press **⇄ Swap** to convert the result back to XML.

## One document, three formats

JSON and YAML have no attributes, so DataMorph uses three small rules: `@` for an attribute, `#text` for the text next to attributes, and an array for a repeated element. Values stay text, so a round trip gives back the same document.

<table>
<tr><th>XML</th><th>JSON</th><th>YAML</th></tr>
<tr>
<td>

```xml
<book year="1965">
  <title>Dune</title>
  <price currency="MAD">120.50</price>
</book>
```

</td>
<td>

```json
{
  "book": {
    "@year": "1965",
    "title": "Dune",
    "price": {
      "@currency": "MAD",
      "#text": "120.50"
    }
  }
}
```

</td>
<td>

```yaml
book:
  "@year": "1965"
  title: Dune
  price:
    "@currency": MAD
    "#text": "120.50"
```

</td>
</tr>
</table>

## How it works

Every format is read into **one Jackson tree** (`JsonNode`), then written in the target format. A new format only needs a reader and a writer.

```mermaid
flowchart LR
    X[XML] --> T((Jackson tree))
    J[JSON] --> T
    Y[YAML] --> T
    T --> X2[XML]
    T --> J2[JSON]
    T --> Y2[YAML]
    T --> S[XSD schema]
```

## How the XSD is guessed

The generator compares every occurrence of each element in the document:

| It sees… | It writes… |
|---|---|
| an element repeated | `maxOccurs="unbounded"` |
| an element missing somewhere | `minOccurs="0"` |
| an attribute always present | `use="required"` |
| values like `1965`, `8` | `xs:integer` |
| values like `120.50` | `xs:decimal` |
| `true` / `false`, `2025-01-31`, `2025-01-31T10:00:00` | `xs:boolean`, `xs:date`, `xs:dateTime` |
| anything else | `xs:string` |

## Errors you may see

| Input | Message |
|---|---|
| `<a><b></a>` | `Invalid XML. Line 1, column …: …` |
| `{"a":1,"b":2}` to XML | `Exactly one root key is required: it becomes the root element of the XML.` |
| empty editor | `The input is empty.` |
| XML that breaks the schema | `Line 3, column …: … 'unknown' is not a valid value for 'integer'.` |

## Code map

Package `ma.fsdm.converter`:

| Class | Job |
|---|---|
| `ConverterService` | Picks the reader and the writer for each format |
| `XmlTreeConverter` | Reads and writes XML, JSON, YAML through a Jackson tree (`@` / `#text` rules) |
| `XsdGenerator` | Generates the XSD from a tree |
| `XsdValidator` | Checks an XML against an XSD and lists every error |
| `rest/ApiResource` | The two routes `/api/convert` and `/api/validate` |
| `rest/BadRequestMapper` | Turns a data error into `400 { error }` |
| `rest/RestApplication` | Puts the REST API under `/api` |

The page is in `src/main/webapp/` (`index.html`, `style.css`, `app.js`), the 17 JUnit tests in `src/test/java/`.

**Libraries:** Jackson (JSON and YAML), the JDK DOM parser (XML, with XXE protection) and `javax.xml.validation` (XSD).

## API

```bash
curl -X POST http://localhost:8080/converter/api/convert \
  -H "Content-Type: application/json" \
  -d '{"from":"xml","to":"json","input":"<note>hello</note>"}'
```

| Route | Body | Answer |
|---|---|---|
| `POST /converter/api/convert` | `from` (xml, json, yaml), `to` (xml, json, yaml, xsd), `input` | `{ result }` |
| `POST /converter/api/validate` | `xml`, `xsd` | `{ valid, errors }` |

A wrong input returns `400 { error }`.

## Good to know

- DOCTYPE declarations are refused, for security.
- JSON and YAML need exactly one root key, which becomes the XML root.
- The XSD is guessed from one example: a closed list of values stays `xs:string`.
- Siblings with different names lose their order (`a, b, a`), and text mixed with elements is grouped in `#text`.
- XML comments and processing instructions are dropped.

---

<p align="center"><sub>Data Exchange & Interoperability module · Master WISD · FSDM Fez</sub></p>
