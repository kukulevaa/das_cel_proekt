package com.example.cryptofullstack.service;

import com.example.cryptofullstack.model.CryptoRecord;
import com.example.cryptofullstack.repository.CryptoRecordRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.*;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class LSTMPredictionService {

    @Autowired
    private CryptoRecordRepository cryptoRecordRepository;

    /**
     * Predviduva ceni za kripto valuta koristenjem LSTM model
     *
     * @param symbol Simbol na valuta (npr. BTCUSDT)
     * @param days Broj na deni za analiza
     * @return Map so predviduvanja i metrike
     */
    public Map<String, Object> predictPrices(String symbol, int days) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 1. Preuzmi podatoci od baza
            List<CryptoRecord> records = cryptoRecordRepository.findBySymbol(symbol);

            if (records.isEmpty()) {
                result.put("status", "error");
                result.put("message", "Nema podatoci za " + symbol);
                return result;
            }

            // 2. Ekstraktuj ceni
            double[] closePrices = records.stream()
                    .mapToDouble(CryptoRecord::getClosePrice)
                    .toArray();

            // 3. Kreiraj CSV file so podatoci
            String csvFile = createTemporaryCsvFile(symbol, closePrices);

            // 4. Pokreni Python skriptat
            String pythonOutput = runPythonLSTM(csvFile);

            // 5. Parsira rezultati
            Map<String, Object> pythonResults = parsePythonResults(pythonOutput);

            result.put("status", "success");
            result.put("symbol", symbol);
            result.put("data_points", records.size());
            result.put("period_days", days);
            result.put("timestamp", LocalDateTime.now());
            result.putAll(pythonResults);

            return result;

        } catch (Exception e) {
            result.put("status", "error");
            result.put("message", "Greska pri predviduvawe: " + e.getMessage());
            return result;
        }
    }

    /**
     * Kreiraj privremena CSV datoteka so podatoci
     */
    private String createTemporaryCsvFile(String symbol, double[] prices) throws IOException {
        File file = new File("lstm_data_" + symbol + "_temp.csv");

        try (FileWriter writer = new FileWriter(file)) {
            writer.write("price\n");
            for (double price : prices) {
                writer.write(price + "\n");
            }
        }

        System.out.println("✅ CSV File created: " + file.getAbsolutePath());
        return file.getAbsolutePath();
    }

    /**
     * Pokreni Python LSTM skriptat
     */
    private String runPythonLSTM(String csvFile) throws IOException, InterruptedException {
        // Kreiraj Python skriptat sto koristi lstm_model.py
        String pythonScript = createPythonScript(csvFile);

        // Pokreni Python
        ProcessBuilder pb = new ProcessBuilder("python", pythonScript);
        pb.redirectErrorStream(true);

        Process process = pb.start();

        // Procitaj output
        StringBuilder output = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");
            }
        }

        process.waitFor();

        System.out.println("\n" + "=".repeat(60));
        System.out.println("📊 LSTM PREDVIDUVAWE");
        System.out.println("=".repeat(60));
        System.out.println(output.toString());
        System.out.println("=".repeat(60) + "\n");

        return output.toString();
    }

    /**
     * Kreiraj Python skriptat za LSTM analiza
     * 🔴 ISПРАВЛЕНО: Sega e sintaksno ispralno
     */
    private String createPythonScript(String csvFile) throws IOException {
        String scriptPath = "lstm_predict_" + System.currentTimeMillis() + ".py";

        String script = "from lstm_model import LSTMPredictor\n" +
                "import pandas as pd\n" +
                "import numpy as np\n" +
                "import json\n" +
                "\n" +
                "# Ucitaj podatoci\n" +
                "df = pd.read_csv('" + csvFile + "')\n" +
                "prices = df['price'].values\n" +
                "\n" +
                "print(f\"📚 Ucitani podatoci: {len(prices)} ceni\")\n" +
                "print(f\"   Min: {prices.min():.2f}, Max: {prices.max():.2f}\")\n" +
                "print(f\"   Mean: {prices.mean():.2f}\\n\")\n" +
                "\n" +
                "# Kreiraj LSTM predikator\n" +
                "predictor = LSTMPredictor(lookback_period=30, test_size=0.3)\n" +
                "\n" +
                "# Pripremi podatoci\n" +
                "X, y = predictor.prepare_data(prices)\n" +
                "X_train, X_test, y_train, y_test = predictor.split_data(X, y)\n" +
                "\n" +
                "print(f\"📈 Data split:\")\n" +
                "print(f\"   Train: {len(X_train)} samples\")\n" +
                "print(f\"   Test: {len(X_test)} samples\\n\")\n" +
                "\n" +
                "# Izgraduva i trenira model\n" +
                "predictor.build_model()\n" +
                "predictor.train(X_train, y_train, epochs=20, batch_size=32)\n" +
                "\n" +
                "# Evaluzacija\n" +
                "metrics = predictor.evaluate(X_test, y_test)\n" +
                "\n" +
                "# Predviduvawe na sledna cena\n" +
                "last_30 = (prices[-30:] - prices.min()) / (prices.max() - prices.min())\n" +
                "next_price = predictor.predict_next(last_30)\n" +
                "\n" +
                "print(f\"🎯 PREDVIDING FOR NEXT PERIOD:\")\n" +
                "print(f\"   Next predicted price: {next_price:.2f}\")\n" +
                "\n" +
                "# Ispis rezultati\n" +
                "print(f\"\\n✅ LSTM ANALIZA KOMPLETIRANA!\\n\")\n";

        try (FileWriter writer = new FileWriter(scriptPath)) {
            writer.write(script);
        }

        System.out.println("✅ Python script created: " + scriptPath);
        return scriptPath;
    }

    /**
     * Parsira Python rezultati
     */
    private Map<String, Object> parsePythonResults(String output) {
        Map<String, Object> results = new HashMap<>();

        try {
            // Ekstrakuj RMSE, MAPE, R2
            String[] lines = output.split("\\n");

            for (String line : lines) {
                if (line.contains("RMSE:")) {
                    double rmse = Double.parseDouble(line.split(":")[1].trim());
                    results.put("rmse", rmse);
                }
                if (line.contains("MAPE:")) {
                    double mape = Double.parseDouble(line.split(":")[1].replace("%", "").trim());
                    results.put("mape", mape);
                }
                if (line.contains("R-squared:")) {
                    double r2 = Double.parseDouble(line.split(":")[1].trim());
                    results.put("r2", r2);
                }
                if (line.contains("Next predicted price:")) {
                    double nextPrice = Double.parseDouble(line.split(":")[1].trim());
                    results.put("next_predicted_price", nextPrice);
                }
            }

            results.put("raw_output", output);

        } catch (Exception e) {
            results.put("parsing_error", e.getMessage());
        }

        return results;
    }

    /**
     * Dobij status na LSTM model
     */
    public Map<String, Object> getModelStatus() {
        return Map.of(
                "model_name", "LSTM Neural Network",
                "lookback_period", 30,
                "train_test_split", "70/30",
                "loss_function", "Mean Squared Error (MSE)",
                "metrics", List.of("RMSE", "MAPE", "R-squared"),
                "status", "ready",
                "timestamp", LocalDateTime.now()
        );
    }
}