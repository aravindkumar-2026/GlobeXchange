
let historyData = [];

try {
    historyData = JSON.parse(
        localStorage.getItem("conversionHistory")
    ) || [];
} catch (error) {
    historyData = [];
}

async function convertCurrency() {

    let amount = document.getElementById("amount").value;
    let from = document.getElementById("fromCurrency").value;
    let to = document.getElementById("toCurrency").value;

    let result = document.getElementById("result");
    let rateText = document.getElementById("rate");
    let updatedText = document.getElementById("updated");
    let error = document.getElementById("error");

    let convertButton = document.querySelector(
        'button[onclick="convertCurrency()"]'
    );

    error.innerText = "";
    rateText.innerText = "";
    updatedText.innerText = "";

    if (
        amount === "" ||
        !Number.isFinite(Number(amount)) ||
        Number(amount) <= 0
    ) {
        result.innerText = "Enter a valid amount";
        error.innerText = "Amount must be greater than zero.";
        return;
    }

    try {

        convertButton.disabled = true;
        result.innerText = "Converting...";

        // Send conversion request to Java backend

        let response = await fetch(
            `https://globexchange-backend-p49k.onrender.com/convert?amount=${encodeURIComponent(amount)}&from=${encodeURIComponent(from)}&to=${encodeURIComponent(to)}`
        );

        let data = await response.json();

        if (!response.ok || !data.success) {
            throw new Error(data.error || "Conversion failed");
        }

        let exchangeRate = data.rate;
        let convertedAmount = data.result;

        result.innerText =
            convertedAmount.toFixed(2) + " " + to;

        rateText.innerText =
            "1 " + from + " = " +
            exchangeRate.toFixed(4) + " " + to;

        updatedText.innerText =
            "Conversion completed using Java backend.";

        addHistory(amount, from, to, convertedAmount);

    } catch (err) {

        result.innerText = "Conversion failed";

        error.innerText =
            "Unable to connect to Java server. Make sure it is running.";

    } finally {

        convertButton.disabled = false;

    }
}

function swapCurrency() {

    let from = document.getElementById("fromCurrency");
    let to = document.getElementById("toCurrency");

    let temp = from.value;
    from.value = to.value;
    to.value = temp;

    convertCurrency();
}

function clearConverter() {

    document.getElementById("amount").value = "";

    document.getElementById("result").innerText =
        "Converted amount will appear here";

    document.getElementById("rate").innerText = "";
    document.getElementById("updated").innerText = "";
    document.getElementById("error").innerText = "";
}

function addHistory(amount, from, to, convertedAmount) {

    let entry = {
        amount: amount,
        from: from,
        to: to,
        result: convertedAmount.toFixed(2),
        date: new Date().toLocaleString()
    };

    historyData.unshift(entry);

    if (historyData.length > 10) {
        historyData.pop();
    }

    localStorage.setItem(
        "conversionHistory",
        JSON.stringify(historyData)
    );

    displayHistory();
}

function displayHistory() {

    let historyList = document.getElementById("historyList");

    historyList.innerHTML = "";

    if (historyData.length === 0) {
        historyList.innerHTML =
            "<li>No conversion history yet.</li>";
        return;
    }

    historyData.forEach(function(item) {

        let li = document.createElement("li");

        li.textContent =
            item.amount + " " + item.from +
            " = " + item.result + " " + item.to +
            " (" + item.date + ")";

        historyList.appendChild(li);

    });
}

function clearHistory() {

    historyData = [];

    localStorage.removeItem("conversionHistory");

    displayHistory();
}

// Display saved history when page opens

displayHistory();
