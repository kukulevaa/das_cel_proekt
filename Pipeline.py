import pandas as pd
import numpy as np
from sklearn.preprocessing import MinMaxScaler
from sklearn.metrics import mean_squared_error, mean_absolute_percentage_error, r2_score
import tensorflow as tf
from tensorflow import keras
from tensorflow.keras.models import Sequential
from tensorflow.keras.layers import LSTM, Dense, Dropout
from tensorflow.keras.optimizers import Adam
import json
import sys
from datetime import datetime

class LSTMPricePredictorPipeline:
    def __init__(self, lookback_period=30):
        self.lookback_period = lookback_period
        self.scaler = MinMaxScaler(feature_range=(0,1))
        self.model = None
        self.history = None
        self.results = {}

    def prepare_data(self, df, target='Close'):
        prices = df[target].values.reshape(-1,1)
        scaled = self.scaler.fit_transform(prices)
        n = len(scaled)
        train_size = int(0.7*n)
        train = scaled[:train_size]
        val = scaled[train_size:]
        X_train, y_train = self._create_sequences(train)
        X_val, y_val = self._create_sequences(val)
        self.results['prep'] = {'total':n,'train':len(X_train),'val':len(X_val),'lookback':self.lookback_period}
        return X_train, y_train, X_val, y_val

    def _create_sequences(self, arr):
        X,y = [],[]
        for i in range(len(arr)-self.lookback_period):
            X.append(arr[i:i+self.lookback_period])
            y.append(arr[i+self.lookback_period])
        return np.array(X), np.array(y)

    def build_model(self, input_shape):
        self.model = Sequential([
            LSTM(64, activation='tanh', input_shape=input_shape, return_sequences=True),
            Dropout(0.2),
            LSTM(64, activation='tanh', return_sequences=True),
            Dropout(0.2),
            LSTM(32, activation='tanh'),
            Dropout(0.2),
            Dense(16, activation='relu'),
            Dense(1)
        ])
        self.model.compile(optimizer=Adam(0.001), loss='mse', metrics=['mae'])
        self.results['model'] = {'layers':'LSTM64-LSTM64-LSTM32-Dense16-Dense1','loss':'mse'}

    def train(self, X_train, y_train, X_val, y_val, epochs=50, batch_size=32):
        es = keras.callbacks.EarlyStopping(monitor='val_loss', patience=8, restore_best_weights=True)
        self.history = self.model.fit(X_train, y_train, validation_data=(X_val,y_val), epochs=epochs, batch_size=batch_size, callbacks=[es], verbose=1)
        self.results['train'] = {'epochs':len(self.history.history['loss']),'final_loss':float(self.history.history['loss'][-1])}

    def evaluate(self, X_val, y_val):
        y_pred = self.model.predict(X_val, verbose=0)
        y_val_real = self.scaler.inverse_transform(y_val.reshape(-1,1))
        y_pred_real = self.scaler.inverse_transform(y_pred)
        mse = mean_squared_error(y_val_real, y_pred_real)
        rmse = np.sqrt(mse)
        mape = mean_absolute_percentage_error(y_val_real, y_pred_real)
        r2 = r2_score(y_val_real, y_pred_real)
        self.results['eval'] = {'mse':float(mse),'rmse':float(rmse),'mape':float(mape),'r2':float(r2)}
        return self.results['eval']

    def predict_future(self, full_series, future_days=7):
        seq = full_series.flatten().tolist()
        preds = []
        for _ in range(future_days):
            if len(seq) < self.lookback_period: break
            arr = np.array(seq[-self.lookback_period:]).reshape(1,self.lookback_period,1)
            nxt = self.model.predict(arr, verbose=0)[0][0]
            preds.append(nxt)
            seq.append(nxt)
        preds = np.array(preds).reshape(-1,1)
        preds_real = self.scaler.inverse_transform(preds)
        self.results['predictions'] = [float(p[0]) for p in preds_real]
        return preds_real

    def save_model(self,path='lstm_crypto_model.h5'):
        self.model.save(path); self.results['model_path'] = path

    def load_model(self,path='lstm_crypto_model.h5'):
        self.model = keras.models.load_model(path); self.results['model_path'] = path

    def save_results(self,path='lstm_results.json'):
        with open(path,'w') as f: json.dump(self.results,f,indent=2)

def load_example_df():
    dates = pd.date_range('2024-01-01', periods=365, freq='D')
    np.random.seed(42)
    prices = 50000 + np.cumsum(np.random.randn(365)*500)
    df = pd.DataFrame({
        'Date':dates, 'Open':prices + np.random.randn(365)*100,
        'High':prices + np.abs(np.random.randn(365)*200),
        'Low':prices - np.abs(np.random.randn(365)*200),
        'Close':prices, 'Volume':np.random.uniform(1e6,1e7,365)
    })
    return df

if __name__ == "__main__":
    try:
        symbol = sys.argv[1] if len(sys.argv)>1 else "BTC"
        lookback = int(sys.argv[2]) if len(sys.argv)>2 else 30
        future = int(sys.argv[3]) if len(sys.argv)>3 else 7

        df = load_example_df()
        pipeline = LSTMPricePredictorPipeline(lookback_period=lookback)
        X_train,y_train,X_val,y_val = pipeline.prepare_data(df)
        if X_train.shape[0] < 5:
            print(json.dumps({'status':'error','message':'not enough data'})); sys.exit(1)
        pipeline.build_model((lookback,1))
        pipeline.train(X_train,y_train,X_val,y_val,epochs=30,batch_size=16)
        evals = pipeline.evaluate(X_val,y_val)
        full_scaled = pipeline.scaler.transform(df['Close'].values.reshape(-1,1))
        preds = pipeline.predict_future(full_scaled, future_days=future)
        pipeline.save_model()
        pipeline.save_results()
        print(json.dumps({'status':'success','symbol':symbol,'lookback':lookback,'futureDays':future,'eval':evals,'predictions':pipeline.results.get('predictions',[])}))
    except Exception as e:
        print(json.dumps({'status':'error','message':str(e)}))
        raise