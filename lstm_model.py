import numpy as np
import pandas as pd
from tensorflow.keras.models import Sequential
from tensorflow.keras.layers import LSTM, Dense, Dropout
from tensorflow.keras.optimizers import Adam
from sklearn.preprocessing import MinMaxScaler
from sklearn.metrics import mean_squared_error, mean_absolute_percentage_error, r2_score
import math
import json
from datetime import datetime

"""
LSTM Neural Network za Predviduvawe na Ceni na Kriptovaluti

Specificnost:
- Lookback period: 30 dena
- Train/Test split: 70%/30%
- Loss function: Mean Squared Error (MSE)
- Metrics: RMSE, MAPE, R-squared
"""

class LSTMPredictor:
    def __init__(self, lookback_period=30, test_size=0.3):
        """
        Inicijalizacija na LSTM prediktora
        
        Args:
            lookback_period: Broj na deni za istorija (default: 30)
            test_size: Procent za testiranje (default: 0.3 = 30%)
        """
        self.lookback_period = lookback_period
        self.test_size = test_size
        self.scaler = MinMaxScaler(feature_range=(0, 1))
        self.model = None
        self.history = None
        self.metrics = {}
        self.predictions = []
        self.actual_values = []
    
    def prepare_data(self, data):
        """
        Podgotvuka na podatoci za LSTM model
        
        Args:
            data: Array od ceni (1D)
            
        Returns:
            X: Input podatoci (3D array)
            y: Target vrednosti (1D array)
        """
        # Normalizacija na podatoci
        scaled_data = self.scaler.fit_transform(data.reshape(-1, 1))
        
        X, y = [], []
        for i in range(len(scaled_data) - self.lookback_period):
            X.append(scaled_data[i:i + self.lookback_period, 0])
            y.append(scaled_data[i + self.lookback_period, 0])
        
        return np.array(X), np.array(y)
    
    def split_data(self, X, y):
        """
        Podelba na podatoci na train i test skupovi
        
        Args:
            X: Input podatoci
            y: Target vrednosti
            
        Returns:
            X_train, X_test, y_train, y_test
        """
        split_index = int(len(X) * (1 - self.test_size))
        
        X_train = X[:split_index]
        X_test = X[split_index:]
        y_train = y[:split_index]
        y_test = y[split_index:]
        
        # Reshape za LSTM (samples, timesteps, features)
        X_train = X_train.reshape((X_train.shape[0], X_train.shape[1], 1))
        X_test = X_test.reshape((X_test.shape[0], X_test.shape[1], 1))
        
        return X_train, X_test, y_train, y_test
    
    def build_model(self):
        """
        Izgradba na LSTM arhitektura
        
        Struktura:
        - LSTM layer 1: 50 neuroni
        - Dropout: 20% (protiv overfitting)
        - LSTM layer 2: 50 neuroni
        - Dropout: 20%
        - Dense layer: 25 neuroni
        - Output layer: 1 neuron
        """
        self.model = Sequential([
            LSTM(50, return_sequences=True, input_shape=(self.lookback_period, 1)),
            Dropout(0.2),
            LSTM(50, return_sequences=False),
            Dropout(0.2),
            Dense(25),
            Dense(1)
        ])
        
        # Kompajliranje so Adam optimizer i MSE loss
        optimizer = Adam(learning_rate=0.001)
        self.model.compile(optimizer=optimizer, loss='mse', metrics=['mae'])
        
        print("\n" + "="*60)
        print("🧠 LSTM MODEL ARCHITECTURE")
        print("="*60)
        self.model.summary()
        print("="*60 + "\n")
    
    def train(self, X_train, y_train, epochs=50, batch_size=32, validation_split=0.2):
        """
        Treniranje na LSTM modelot
        
        Args:
            X_train: Training input
            y_train: Training target
            epochs: Broj na iteracii (default: 50)
            batch_size: Velicina na batch (default: 32)
            validation_split: Procent za validacija (default: 0.2)
        """
        print("\n" + "="*60)
        print("🔄 TRAINING LSTM MODEL")
        print("="*60)
        print(f"📊 Training samples: {len(X_train)}")
        print(f"⏱️  Epochs: {epochs}")
        print(f"📦 Batch size: {batch_size}")
        print("="*60 + "\n")
        
        self.history = self.model.fit(
            X_train, y_train,
            epochs=epochs,
            batch_size=batch_size,
            validation_split=validation_split,
            verbose=1
        )
        
        print("\n✅ MODEL TRAINING COMPLETED!\n")
    
    def evaluate(self, X_test, y_test):
        """
        Evaluacija na modelot na test skupot
        
        Args:
            X_test: Test input
            y_test: Test target
            
        Returns:
            metrics: Dict so RMSE, MAPE, R2
        """
        print("\n" + "="*60)
        print("📈 MODEL EVALUATION")
        print("="*60)
        
        # Predviduvawe
        predictions = self.model.predict(X_test, verbose=0)
        self.predictions = predictions.flatten()
        self.actual_values = y_test
        
        # Denormalizacija
        predictions_actual = self.scaler.inverse_transform(predictions)
        y_test_actual = self.scaler.inverse_transform(y_test.reshape(-1, 1))
        
        # Presmetuvawe na metrike
        rmse = math.sqrt(mean_squared_error(y_test_actual, predictions_actual))
        mape = mean_absolute_percentage_error(y_test_actual, predictions_actual)
        r2 = r2_score(y_test_actual, predictions_actual)
        
        self.metrics = {
            'rmse': float(rmse),
            'mape': float(mape),
            'r2': float(r2),
            'test_samples': len(X_test),
            'timestamp': datetime.now().isoformat()
        }
        
        print(f"\n📊 RESULTS:")
        print(f"   RMSE: {rmse:.6f}")
        print(f"   MAPE: {mape:.6f}%")
        print(f"   R-squared: {r2:.6f}")
        print(f"\n   Test samples: {len(X_test)}")
        print("="*60 + "\n")
        
        return self.metrics
    
    def predict_next(self, last_sequence):
        """
        Predviduvawe na sledna cena
        
        Args:
            last_sequence: Poslednih 30 dena ceni (normalizirani)
            
        Returns:
            Predvidena cena (denormalizirana)
        """
        input_data = last_sequence.reshape((1, self.lookback_period, 1))
        prediction_scaled = self.model.predict(input_data, verbose=0)[0, 0]
        prediction = self.scaler.inverse_transform([[prediction_scaled]])[0, 0]
        
        return float(prediction)
    
    def save_model(self, filepath):
        """
        Cuvawe na obucen model
        
        Args:
            filepath: Putanja do datoteka
        """
        self.model.save(filepath)
        print(f"\n✅ Model saved: {filepath}\n")
    
    def load_model(self, filepath):
        """
        Ucituvawe na obucen model
        
        Args:
            filepath: Putanja do datoteka
        """
        from tensorflow.keras.models import load_model
        self.model = load_model(filepath)
        print(f"\n✅ Model loaded: {filepath}\n")
    
    def get_metrics_json(self):
        """
        Vrati metrike vo JSON format
        """
        return json.dumps(self.metrics, indent=2)


# PRIMER NA KORISTENJE:
if __name__ == "__main__":
    print("\n" + "="*60)
    print("🚀 LSTM CRYPTO PRICE PREDICTION SYSTEM")
    print("="*60 + "\n")
    
    # 1. Pripremi podatoci (simulacija)
    # U praksa, ova ce dosegnini od Java API
    np.random.seed(42)
    prices = np.random.rand(1000) * 100 + 50  # Simulirani ceni
    
    print(f"📊 Sample prices shape: {prices.shape}")
    print(f"   Min: {prices.min():.2f}, Max: {prices.max():.2f}")
    print(f"   Mean: {prices.mean():.2f}\n")
    
    # 2. Inicijalizacija
    predictor = LSTMPredictor(lookback_period=30, test_size=0.3)
    
    # 3. Priprema na podatoci
    X, y = predictor.prepare_data(prices)
    X_train, X_test, y_train, y_test = predictor.split_data(X, y)
    
    print(f"📈 Data Split:")
    print(f"   Train: {len(X_train)} samples")
    print(f"   Test: {len(X_test)} samples\n")
    
    # 4. Izgraduva model
    predictor.build_model()
    
    # 5. Treniranje
    predictor.train(X_train, y_train, epochs=10, batch_size=16)
    
    # 6. Evaluacija
    metrics = predictor.evaluate(X_test, y_test)
    
    # 7. Chuvanje na model
    predictor.save_model('models/lstm_crypto_model.h5')
    
    print("\n✅ LSTM SYSTEM COMPLETED!\n")
