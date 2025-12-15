import pandas as pd
import os
from pathlib import Path

def split_csv_by_symbol(input_csv='./end_results.csv', output_dir='crypto_data'):
    """
    Подели го главниот CSV на одделни датотеки за секој симбол
    
    Args:
        input_csv (str): Главна CSV датотека
        output_dir (str): Папка за излез
    """
    
    # Направи излезна папка
    os.makedirs(output_dir, exist_ok=True)
    
    print(f"\n📥 Читање на {input_csv}...")
    df = pd.read_csv(input_csv)
    
    # Добија уникатни симболи
    symbols = df['symbol'].unique()
    total = len(symbols)
    
    print(f"\n🔍 Пронајдени {total} симболи")
    print(f"   - Вкупни редови: {len(df):,}")
    print(f"   - Просечно редови по симбол: {len(df)//total if total > 0 else 0}")
    
    print(f"\n🔄 Создавање CSV датотеки по симбол...\n")
    
    successful = 0
    failed = 0
    
    for i, symbol in enumerate(symbols, 1):
        try:
            # Филтрирај по симбол
            df_symbol = df[df['symbol'] == symbol].reset_index(drop=True)
            
            # Направи датотека
            filename = f"{output_dir}/{symbol}.csv"
            df_symbol.to_csv(filename, index=False)
            
            rows = len(df_symbol)
            successful += 1
            
            # Прогрес сваки 50 симболи
            if i % 50 == 0 or i == total:
                print(f"[{i}/{total}] ✅ {symbol:15} -> {rows:6,} редови")
        
        except Exception as e:
            failed += 1
            print(f"[{i}/{total}] ❌ {symbol:15} -> ГРЕШКА: {str(e)}")
    
    print(f"\n✅ ЗАВРШЕНО!")
    print(f"   - Успешни: {successful}/{total}")
    print(f"   - Неуспешни: {failed}/{total}")
    print(f"   - Папка: {output_dir}/")
    print(f"   - Вкупни датотеки: {len(os.listdir(output_dir))} CSV файлови")
    
    return successful, failed


def create_symbol_index(input_csv='./end_results.csv', output_file='symbol_index.json'):
    """
    Создади JSON индекс со метаподаци за секој симбол
    
    Args:
        input_csv (str): Главна CSV датотека
        output_file (str): Излезна JSON датотека
    """
    import json
    
    print(f"\n📊 Создавање на индекс...")
    
    df = pd.read_csv(input_csv)
    
    index = {}
    for symbol in df['symbol'].unique():
        df_sym = df[df['symbol'] == symbol]
        
        index[symbol] = {
            'total_records': len(df_sym),
            'start_date': str(df_sym['date'].min()) if 'date' in df_sym.columns else None,
            'end_date': str(df_sym['date'].max()) if 'date' in df_sym.columns else None,
            'min_price': float(df_sym['close'].min()) if 'close' in df_sym.columns else None,
            'max_price': float(df_sym['close'].max()) if 'close' in df_sym.columns else None,
            'avg_price': float(df_sym['close'].mean()) if 'close' in df_sym.columns else None,
            'csv_file': f"crypto_data/{symbol}.csv"
        }
    
    with open(output_file, 'w', encoding='utf-8') as f:
        json.dump(index, f, indent=2, ensure_ascii=False)
    
    print(f"✅ Индекс создаден: {output_file}")
    return index


def batch_train_lstm_from_individual_csvs(crypto_data_dir='crypto_data', max_symbols=None, epochs=50):
    """
    Тренирај LSTM за сите одделни CSV датотеки
    
    Args:
        crypto_data_dir (str): Папка со CSV датотеки
        max_symbols (int): Максимално симболи за тренирање (None = сите)
        epochs (int): Број на епохи
    """
    from lstm_model import LSTMCryptoPricePredictor
    import json
    
    csv_files = sorted([f for f in os.listdir(crypto_data_dir) if f.endswith('.csv')])
    
    if max_symbols:
        csv_files = csv_files[:max_symbols]
    
    total = len(csv_files)
    results = {}
    
    print(f"\n🚀 Тренирање на LSTM за {total} симболи...\n")
    
    for i, csv_file in enumerate(csv_files, 1):
        symbol = csv_file.replace('.csv', '')
        filepath = f"{crypto_data_dir}/{csv_file}"
        
        try:
            print(f"[{i}/{total}] 🔄 {symbol}...", end=' ', flush=True)
            
            # Читај CSV
            df = pd.read_csv(filepath)
            
            if len(df) < 40:
                print(f"⚠️  Премалку податоци ({len(df)} редови)")
                results[symbol] = {'status': 'skipped', 'reason': 'insufficient_data'}
                continue
            
            # Тренирај LSTM
            predictor = LSTMCryptoPricePredictor(lookback_period=30)
            X_train, y_train, X_test, y_test = predictor.prepare_data(df, symbol)
            
            predictor.build_model(lstm_units=64, dropout_rate=0.2)
            predictor.train_model(epochs=epochs, batch_size=16, validation_split=0.2)
            
            metrics = predictor.evaluate_model()
            
            # Предвиди
            last_data = df['close'].values[-30:] if 'close' in df.columns else df.iloc[:, -1].values[-30:]
            scaled_last = predictor.scaler.transform(last_data.reshape(-1, 1))
            future_predictions = predictor.predict_future(scaled_last, days_ahead=7)
            
            # Зачувај модел
            os.makedirs('models', exist_ok=True)
            model_path = f'models/{symbol.lower()}_lstm_model.h5'
            predictor.save_model(model_path)
            
            results[symbol] = {
                'status': 'success',
                'metrics': metrics,
                'predictions': future_predictions,
                'model_path': model_path
            }
            
            print(f"✅ RMSE: {metrics['rmse']:.4f}")
        
        except Exception as e:
            print(f"❌ {str(e)[:50]}")
            results[symbol] = {'status': 'error', 'message': str(e)}
    
    # Зачувај резултати
    with open('lstm_batch_results.json', 'w', encoding='utf-8') as f:
        json.dump(results, f, indent=2, ensure_ascii=False)
    
    print(f"\n✅ Тренирање завршено!")
    successful = sum(1 for r in results.values() if r.get('status') == 'success')
    print(f"   - Успешни: {successful}/{total}")
    
    return results


if __name__ == "__main__":
    import sys
    
    print("\n" + "="*60)
    print("🔧 BATCH CSV SPLITTER & LSTM TRAINER")
    print("="*60)
    
    if len(sys.argv) > 1:
        if sys.argv[1] == 'split':
            # Подели CSV
            split_csv_by_symbol('./end_results.csv', 'crypto_data')
            create_symbol_index('./end_results.csv', 'symbol_index.json')
        
        elif sys.argv[1] == 'train':
            # Тренирај за сите
            max_symbols = int(sys.argv[2]) if len(sys.argv) > 2 else None
            epochs = int(sys.argv[3]) if len(sys.argv) > 3 else 50
            batch_train_lstm_from_individual_csvs('crypto_data', max_symbols, epochs)
        
        elif sys.argv[1] == 'train-sample':
            # Тренирај за прва 10 (брз тест)
            batch_train_lstm_from_individual_csvs('crypto_data', max_symbols=10, epochs=20)
    
    else:
        print("\n⚠️  КОРИСТИ:")
        print("   python batch_csv_splitter.py split")
        print("      -> Подели end_results.csv на 430+ датотеки")
        print("")
        print("   python batch_csv_splitter.py train-sample")
        print("      -> Тренирај за прва 10 симболи (брз тест)")
        print("")
        print("   python batch_csv_splitter.py train 50 30")
        print("      -> Тренирај за 50 симболи, 30 епохи")
        print("")
        print("   python batch_csv_splitter.py train")
        print("      -> Тренирај за СИТЕ симболи (долго!)")
        print("\n" + "="*60)
