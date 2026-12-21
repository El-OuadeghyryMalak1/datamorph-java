const input = document.getElementById("input");
const xsd = document.getElementById("xsd");
const output = document.getElementById("output");
const message = document.getElementById("message");
const convertButton = document.getElementById("convert");
const fileInput = document.getElementById("file");

const OPPOSITE = {
    "xml-to-json": "json-to-xml", "json-to-xml": "xml-to-json",
    "xml-to-yaml": "yaml-to-xml", "yaml-to-xml": "xml-to-yaml",
};

const mode = () => document.querySelector("input[name=mode]:checked").value;
const inputFormat = () => mode().split("-to-")[0];  // "xml-to-json" -> "xml"
const outputFormat = () => mode().split("-to-")[1]; // "xml-to-json" -> "json"

function showMessage(text, isError = false) {
    message.textContent = text;
    message.className = isError ? "error" : "";
    message.hidden = !text;
}

function updateLabels() {
    const from = inputFormat().toUpperCase();
    document.getElementById("input-label").textContent = `Entrée (${from})`;
    document.getElementById("output-label").textContent = `Sortie (${outputFormat().toUpperCase()})`;
    input.placeholder = `Colle ici ton ${from}…`;
}

async function convert() {
    showMessage("");
    output.value = "";
    convertButton.disabled = true;
    try {
        const response = await fetch(`api/convert/${mode()}`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ input: input.value, xsd: xsd.value }),
        });
        const text = await response.text();
        if (response.ok) {
            output.value = text;
            showMessage(xsd.value.trim() ? "Converti. Le XML respecte le XSD." : "Converti (sans XSD).");
        } else {
            showMessage(text, true);
        }
    } catch {
        showMessage("Serveur injoignable : WildFly est-il démarré ?", true);
    } finally {
        convertButton.disabled = false;
    }
}

// Inverser : le résultat devient l'entrée, et le sens est retourné (XML → JSON devient JSON → XML).
function swap() {
    document.querySelector(`input[name=mode][value=${OPPOSITE[mode()]}]`).checked = true;
    if (output.value) {
        input.value = output.value;
        output.value = "";
    }
    updateLabels();
    showMessage("");
}

function download() {
    if (!output.value) return showMessage("Rien à télécharger : convertis d'abord.", true);
    const link = document.createElement("a");
    link.href = URL.createObjectURL(new Blob([output.value], { type: "text/plain;charset=utf-8" }));
    link.download = `resultat.${outputFormat()}`;
    link.click();
    URL.revokeObjectURL(link.href);
}

async function copy() {
    if (!output.value) return showMessage("Rien à copier : convertis d'abord.", true);
    await navigator.clipboard.writeText(output.value);
    showMessage("Copié dans le presse-papiers.");
}

function clearAll() {
    input.value = xsd.value = output.value = "";
    showMessage("");
    input.focus();
}

// Un seul <input type=file> pour les deux boutons « Importer » : data-import dit quelle zone remplir.
let importTarget = input;
document.querySelectorAll("[data-import]").forEach((button) =>
    button.addEventListener("click", () => {
        importTarget = document.getElementById(button.dataset.import);
        fileInput.click();
    }));
fileInput.addEventListener("change", async () => {
    const file = fileInput.files[0];
    if (file) importTarget.value = await file.text();
    fileInput.value = ""; // permet de réimporter le même fichier
});

document.querySelectorAll("input[name=mode]").forEach((radio) => radio.addEventListener("change", updateLabels));
convertButton.addEventListener("click", convert);
document.getElementById("swap").addEventListener("click", swap);
document.getElementById("clear").addEventListener("click", clearAll);
document.getElementById("copy").addEventListener("click", copy);
document.getElementById("download").addEventListener("click", download);
document.addEventListener("keydown", (e) => {
    if (e.ctrlKey && e.key === "Enter") convert();
});

updateLabels();
