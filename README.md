# DataMorph (Java)

A **Java (Jakarta EE)** web app that converts data between **XML, JSON and YAML**,
**generates an XSD schema** from a document, and **validates** an XML document against an XSD.

Lab project for the *Data Exchange and Interoperability* module (Master WISD, FSDM Fez).

## Run the project

Requirements: **JDK 21** and a **Jakarta EE 11** server (tested with WildFly 42). Maven is not needed: the project ships the *Maven Wrapper*.

```bash
./mvnw clean test      # tests (Windows: mvnw.cmd clean test)
./mvnw package         # builds target/converter.war
```

Copy `target/converter.war` into WildFly's `standalone/deployments/`, start `bin/standalone.bat` (or `.sh`),
then open **http://localhost:8080/converter/**.

## What the app does

**Convert tab**: pick a **source** format (XML, JSON, YAML) and a **target** format (XML, JSON, YAML, XSD).
Choosing XSD as the target generates a schema from your data.

**Validate with XSD tab**: paste an XML document and an XSD schema, then click **Check document**.
Each error shows its line and column; clicking it selects that line in the document.
After generating an XSD, the **Validate with this XSD** button fills this tab for you.

## How it works

```
text (XML | JSON | YAML) ──read──▶ Jackson tree ──write──▶ text (XML | JSON | YAML | XSD)
```

JSON and YAML have no attributes, so the app uses these rules:

| In XML                                      | In JSON / YAML     |
|---------------------------------------------|--------------------|
| attribute `year="1965"`                     | key `"@year"`      |
| text of an element that also has attributes | key `"#text"`      |
| repeated element                            | array `[ ... ]`    |

- **XML parser**: the JDK's DOM parser, with XXE protection (DOCTYPE refused, no external file is read).
- **XSD generation**: a repeated element gets `maxOccurs="unbounded"`, an element that is sometimes missing gets `minOccurs="0"`,
  an attribute present every time gets `use="required"`; the type is guessed from the values (`xs:integer`, `xs:decimal`, `xs:boolean`, `xs:date`, `xs:dateTime`, otherwise `xs:string`).
- **Validation**: the JDK's `javax.xml.validation`; every error is listed with its line and column.

## API

| Request                        | Body (JSON)                    | Response                                     |
|--------------------------------|--------------------------------|----------------------------------------------|
| `POST /converter/api/convert`  | `{ "from", "to", "input" }`    | `{ "result" }` or `400 { "error" }`          |
| `POST /converter/api/validate` | `{ "xml", "xsd" }`             | `{ "valid", "errors" }` or `400 { "error" }` |

## Project structure

```
src/main/java/ma/fsdm/converter/
  XmlTreeConverter.java   reads and writes XML, JSON, YAML (Jackson tree, @ and #text rules)
  XsdGenerator.java       generates an XSD from a tree
  XsdValidator.java       validates an XML document against an XSD
  ConverterService.java   source -> target conversion
  rest/                   REST API (RestApplication, ApiResource, BadRequestMapper)
src/main/webapp/          web interface (index.html, style.css, app.js)
src/test/java/            JUnit 5 tests
```

## Known limitations

- Values stay **strings** in JSON/YAML (`"1965"`, not `1965`).
- The generated XSD is **guessed** from a single document, so it may need manual tweaks.
- The order of mixed children with different names (`a, b, a`) is not kept, and mixed content
  (text and elements interleaved, as in XHTML) is not supported.
