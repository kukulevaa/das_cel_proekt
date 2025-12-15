package com.example.cryptofullstack.service;

import org.springframework.stereotype.Service;
import java.io.*;
import java.util.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
public class LSTMAnalysisService {

    private static final String LSTM_SCRIPT = "lstm_model.py";
    private static final String CSV_FILE = "end_results.csv";
    private static final int DEFAULT_LOOKBACK = 30;
    private static final int DEFAULT_EPOCHS = 100;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /**
     * Тренира LSTM модел за дадена крипвалута
     * 
     * @param symbol Симбол на крипвалата (нпр. BTCUSDT)
     * @param lookback Број на денови за lookback период
     * @param epochs Број на епохи за тренирање
     * @return Резултати од LSTM анализа
     */
    public Map<String, Object> trainLSTMModel(String symbol, int lookback, int epochs) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            // Генерирај Python скрипта за тренирање
            String pythonCommand = generatePythonCommand(symbol, lookback, epochs);
            
            // Извршај Python процес
            ProcessBuilder pb = new ProcessBuilder("python", "-c", pythonCommand);
            pb.redirectErrorStream(true);
            Process process = pb.start();
            
            // Чувај излез
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            StringBuilder output = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");
            }
            
            int exitCode = process.waitFor();
            
            if (exitCode == 0) {
                result.put("status", "success");
                result.put("message", "LSTM модел успешно трениран");
                result.put("symbol", symbol);
                result.put("lookback", lookback);
                result.put("epochs", epochs);
                result.put("timestamp", LocalDateTime.now().toString());
                result.put("output", output.toString());
            } else {
                result.put("status", "error");
                result.put("message", "Грешка при тренирање на LSTM модел");
                result.put("error", output.toString());
            }
            
        } catch (Exception e) {
            result.put("status", "error");
            result.put("message", "Исклучок при LSTM тренирање: " + e.getMessage());
        }
        
        return result;
    }

    /**
     * Предвидува цени за следните денови
     * 
     * @param symbol Симбол на крипвалата
     * @param daysAhead Број на денови за предвидување
     * @return Предвидени цени
     */
    public Map<String, Object> predictPrices(String symbol, int daysAhead) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            String pythonCode = String.format(
                "from lstm_model import LSTMCryptoPricePredictor\n" +
                "import pandas as pd\n" +
                "df = pd.read_csv('%s')\n" +
                "df_symbol = df[df['symbol'] == '%s'][['date', 'close']].dropna()\n" +
                "if len(df_symbol) >= %d:\n" +
                "    predictor = LSTMCryptoPricePredictor(lookback_period=%d)\n" +
                "    X_train, y_train, X_test, y_test = predictor.prepare_data(df_symbol, '%s')\n" +
                "    predictor.build_model()\n" +
                "    predictor.train_model(epochs=%d, batch_size=32)\n" +
                "    metrics = predictor.evaluate_model()\n" +
                "    last_data = df_symbol['close'].values[-%d:]\n" +
                "    scaled_last = predictor.scaler.transform(last_data.reshape(-1, 1))\n" +
                "    predictions = predictor.predict_future(scaled_last, days_ahead=%d)\n" +
                "    print('PREDICTIONS:' + ','.join(map(str, predictions)))\n" +
                "else:\n" +
                "    print('ERROR: Недостатно податоци')\n",
                CSV_FILE, symbol, DEFAULT_LOOKBACK, DEFAULT_LOOKBACK, symbol, DEFAULT_EPOCHS, DEFAULT_LOOKBACK, daysAhead
            );
            
            ProcessBuilder pb = new ProcessBuilder("python", "-c", pythonCode);
            pb.redirectErrorStream(true);
            Process process = pb.start();
            
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            List<Double> predictions = new ArrayList<>();
            
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("PREDICTIONS:")) {
                    String predStr = line.replace("PREDICTIONS:", "");
                    for (String pred : predStr.split(",")) {
                        try {
                            predictions.add(Double.parseDouble(pred.trim()));
                        } catch (NumberFormatException e) {
                            // Игнорирај неважечки бројеви
                        }
                    }
                }
            }
            
            int exitCode = process.waitFor();
            
            if (exitCode == 0 && !predictions.isEmpty()) {
                result.put("status", "success");
                result.put("symbol", symbol);
                result.put("predictions", predictions);
                result.put("days_ahead", daysAhead);
                result.put("timestamp", LocalDateTime.now().toString());
            } else {
                result.put("status", "error");
                result.put("message", "Нема предвидувања или грешка во процесот");
            }
            
        } catch (Exception e) {
            result.put("status", "error");
            result.put("message", "Исклучок: " + e.getMessage());
        }
        
        return result;
    }

    /**
     * Добива LSTM метрики за симбол
     * 
     * @param symbol Симбол на крипвалата
     * @return LSTM метрики (RMSE, MAE, MAPE, R²)
     */
    public Map<String, Object> getLSTMMetrics(String symbol) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            String pythonCode = String.format(
                "from lstm_model import LSTMCryptoPricePredictor\n" +
                "import pandas as pd\n" +
                "df = pd.read_csv('%s')\n" +
                "df_symbol = df[df['symbol'] == '%s'][['date', 'close']].dropna()\n" +
                "if len(df_symbol) >= %d:\n" +
                "    predictor = LSTMCryptoPricePredictor(lookback_period=%d)\n" +
                "    X_train, y_train, X_test, y_test = predictor.prepare_data(df_symbol, '%s')\n" +
                "    predictor.build_model()\n" +
                "    predictor.train_model(epochs=50, batch_size=32, verbose=0)\n" +
                "    metrics = predictor.evaluate_model()\n" +
                "    print('RMSE:' + str(metrics['rmse']))\n" +
                "    print('MAE:' + str(metrics['mae']))\n" +
                "    print('MAPE:' + str(metrics['mape']))\n" +
                "    print('R2:' + str(metrics['r2']))\n",
                CSV_FILE, symbol, DEFAULT_LOOKBACK, DEFAULT_LOOKBACK, symbol
            );
            
            ProcessBuilder pb = new ProcessBuilder("python", "-c", pythonCode);
            Process process = pb.start();
            
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("RMSE:")) {
                    result.put("rmse", Double.parseDouble(line.replace("RMSE:", "")));
                } else if (line.startsWith("MAE:")) {
                    result.put("mae", Double.parseDouble(line.replace("MAE:", "")));
                } else if (line.startsWith("MAPE:")) {
                    result.put("mape", Double.parseDouble(line.replace("MAPE:", "")));
                } else if (line.startsWith("R2:")) {
                    result.put("r2", Double.parseDouble(line.replace("R2:", "")));
                }
            }
            
            result.put("symbol", symbol);
            result.put("status", "success");
            
        } catch (Exception e) {
            result.put("status", "error");
            result.put("message", e.getMessage());
        }
        
        return result;
    }

    /**
     * Генерирај Python команда за тренирање
     */
    private String generatePythonCommand(String symbol, int lookback, int epochs) {
        return String.format(
            "from lstm_model import train_and_evaluate_lstm\n" +
            "result = train_and_evaluate_lstm(csv_file='%s', symbol='%s', lookback=%d, epochs=%d)\n" +
            "if result:\n" +
            "    print('LSTM Training completed successfully')\n" +
            "else:\n" +
            "    print('LSTM Training failed')\n",
            CSV_FILE, symbol, lookback, epochs
        );
    }
}
