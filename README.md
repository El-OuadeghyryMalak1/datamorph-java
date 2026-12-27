# XML JSON YAML Converter (Java)

Application web en **Java (Jakarta EE)** pour convertir des données entre **XML, JSON et YAML**,
**générer un schéma XSD** à partir d'un document, et **valider** un XML avec son XSD.

TP du module *Échange de données et interopérabilité* (Master WISD, FSDM Fès).

## Lancer le projet

Prérequis : **JDK 21** et un serveur **Jakarta EE 11** (testé avec WildFly 42). Maven n'est pas nécessaire : le projet a son *Maven Wrapper*.

```bash
./mvnw clean test      # tests (Windows : mvnw.cmd clean test)
./mvnw package         # construit target/converter.war
```

Copier `target/converter.war` dans `standalone/deployments/` de WildFly, lancer `bin/standalone.bat` (ou `.sh`),
puis ouvrir **http://localhost:8080/converter/**.

## Ce que fait l'application

**Conversion** : on choisit un format **DE** (XML, JSON, YAML) et un format **VERS** (XML, JSON, YAML, XSD).

**Validation XSD** : on colle un document XML et un schéma XSD, puis on clique sur **Valider**.
Les boutons « Reprendre » récupèrent le XML et le XSD de la partie Conversion.

## Comment ça marche

```
texte (XML | JSON | YAML) ──lecture──▶ arbre Jackson ──écriture──▶ texte (XML | JSON | YAML | XSD)
```

JSON et YAML n'ont pas d'attributs. On utilise donc ces règles :

| En XML                                  | En JSON / YAML     |
|-----------------------------------------|--------------------|
| attribut `annee="1965"`                 | clé `"@annee"`     |
| texte d'un élément qui a des attributs  | clé `"#text"`      |
| élément répété                          | tableau `[ ... ]`  |

- **Parser XML** : DOM du JDK, avec protection XXE (DOCTYPE refusé, aucun fichier externe lu).
- **Génération du XSD** : un élément répété devient `maxOccurs="unbounded"`, un élément parfois absent `minOccurs="0"`,
  un attribut toujours présent `use="required"` ; le type est deviné d'après les valeurs (`xs:integer`, `xs:decimal`, `xs:boolean`, `xs:date`, `xs:dateTime`, sinon `xs:string`).
- **Validation** : `javax.xml.validation` du JDK ; toutes les erreurs sont listées avec ligne et colonne.

## API

| Requête                       | Corps (JSON)                   | Réponse                                      |
|-------------------------------|--------------------------------|----------------------------------------------|
| `POST /converter/api/convert` | `{ "from", "to", "input" }`    | `{ "result" }` ou `400 { "error" }`          |
| `POST /converter/api/validate`| `{ "xml", "xsd" }`             | `{ "valid", "errors" }` ou `400 { "error" }` |

## Structure du projet

```
src/main/java/ma/fsdm/converter/
  XmlTreeConverter.java   lit et écrit XML, JSON, YAML (arbre Jackson, règles @ et #text)
  XsdGenerator.java       génère un XSD à partir d'un arbre
  XsdValidator.java       valide un XML avec un XSD
  ConverterService.java   conversion DE -> VERS
  rest/                   API REST (RestApplication, ApiResource, BadRequestMapper)
src/main/webapp/          interface web (index.html, style.css, app.js)
src/test/java/            tests JUnit 5
```

## Limites connues

- Les valeurs restent du **texte** en JSON/YAML (`"1965"`, pas `1965`).
- Le XSD généré est **deviné** à partir d'un seul document : il faut parfois l'ajuster à la main.
- L'ordre des enfants de noms différents mélangés (`a, b, a`) n'est pas conservé, et le contenu mixte
  (texte + éléments mélangés, comme en XHTML) n'est pas géré.
