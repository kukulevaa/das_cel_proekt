import json
from datetime import datetime

"""
On-Chain Analysis za Kripto Valuti

Metriki:
- Broj na aktivni adresei
- Broj na transakcii
- Exchange flows (inflow/outflow)
- Whale movements (veliki transakcii)
- Hash rate (za Proof of Work)
- Total Value Locked (TVL) - za DeFi
- NVT ratio (Network Value to Transactions)
- MVRV ratio (Market Value to Realized Value)

Zdravo: Ovie metriki bi trebale da dosegnat od blockchain APIs
poput Glassnode, CryptoQuant, ili Blockchain.com
"""


class OnChainAnalyzer:
    def __init__(self, symbol):
        """
        Inicijalizacija na on-chain analizator
        
        Args:
            symbol: Simbol na valuta (BTCUSDT, ETHUSDT, itd)
        """
        self.symbol = symbol
        self.metrics = {}
        self.timestamp = datetime.now()
    
    def analyze_active_addresses(self, count):
        """
        Analiza na broj aktivni adresei
        
        Interpretacija:
        - Visokin broj = Viseoka aktivnost na mrezata
        - Nizok broj = Niska aktivnost
        
        Args:
            count: Broj aktivni adresei
            
        Returns:
            Dict so analiza
        """
        result = {
            'metric': 'Active Addresses',
            'value': count,
            'interpretation': self._interpret_activity(count)
        }
        self.metrics['active_addresses'] = result
        return result
    
    def analyze_transaction_volume(self, volume):
        """
        Analiza na obem na transakcii
        
        Args:
            volume: Broj na transakcii
            
        Returns:
            Dict so analiza
        """
        result = {
            'metric': 'Transaction Volume',
            'value': volume,
            'interpretation': self._interpret_volume(volume)
        }
        self.metrics['transaction_volume'] = result
        return result
    
    def analyze_exchange_flows(self, inflow, outflow):
        """
        Analiza na tokovi od/do berzite
        
        Inflow = Vleguvawe vo berzite (prodavanje)
        Outflow = Izleguvawe od berzite (kupuvawe)
        
        Args:
            inflow: Vleguvawe vo berzite
            outflow: Izleguvawe od berziti
            
        Returns:
            Dict so analiza
        """
        net_flow = outflow - inflow
        
        result = {
            'metric': 'Exchange Flows',
            'inflow': inflow,
            'outflow': outflow,
            'net_flow': net_flow,
            'interpretation': self._interpret_exchange_flows(net_flow)
        }
        self.metrics['exchange_flows'] = result
        return result
    
    def analyze_whale_movements(self, large_transactions):
        """
        Analiza na veliki transakcii od "kitovi" (veliki investitori)
        
        Args:
            large_transactions: Broj na transakcii > $1M
            
        Returns:
            Dict so analiza
        """
        result = {
            'metric': 'Whale Movements',
            'large_transactions_count': large_transactions,
            'interpretation': self._interpret_whale_activity(large_transactions)
        }
        self.metrics['whale_movements'] = result
        return result
    
    def analyze_hash_rate(self, hash_rate):
        """
        Analiza na hash rate (za Proof of Work mrezite)
        
Visoka hash rate = Viseoka bezbednost na mrezata
        Niska hash rate = Niska bezbednost
        
        Args:
            hash_rate: Hash rate vo EH/s
            
        Returns:
            Dict so analiza
        """
        result = {
            'metric': 'Hash Rate',
            'value': hash_rate,
            'unit': 'EH/s',
            'interpretation': self._interpret_hash_rate(hash_rate)
        }
        self.metrics['hash_rate'] = result
        return result
    
    def analyze_tvl(self, tvl_value):
        """
        Analiza na Total Value Locked (TVL) - za DeFi
        
        Args:
            tvl_value: TVL vo USD
            
        Returns:
            Dict so analiza
        """
        result = {
            'metric': 'Total Value Locked (TVL)',
            'value': tvl_value,
            'unit': 'USD',
            'interpretation': self._interpret_tvl(tvl_value)
        }
        self.metrics['tvl'] = result
        return result
    
    def analyze_nvt_ratio(self, market_cap, transaction_volume):
        """
        Analiza na NVT ratio (Network Value to Transactions)
        
        NVT = Market Cap / Daily Transaction Volume
        
        Niska NVT = Vrednostta se koristi aktivno
        Visoka NVT = Spekulacija
        
        Args:
            market_cap: Tržisna kapacitacija
            transaction_volume: Obem na transakcii
            
        Returns:
            Dict so analiza
        """
        nvt = market_cap / transaction_volume if transaction_volume > 0 else 0
        
        result = {
            'metric': 'NVT Ratio',
            'value': round(nvt, 2),
            'interpretation': self._interpret_nvt(nvt)
        }
        self.metrics['nvt_ratio'] = result
        return result
    
    def analyze_mvrv_ratio(self, market_value, realized_value):
        """
        Analiza na MVRV ratio (Market Value to Realized Value)
        
        MVRV = Market Cap / Realized Cap
        
        > 1.0 = Profit, investors are in gain
        < 1.0 = Loss, investors are underwater
        
        Args:
            market_value: Tržisna vrednost
            realized_value: Realizirana vrednost
            
        Returns:
            Dict so analiza
        """
        mvrv = market_value / realized_value if realized_value > 0 else 0
        
        result = {
            'metric': 'MVRV Ratio',
            'value': round(mvrv, 2),
            'interpretation': self._interpret_mvrv(mvrv)
        }
        self.metrics['mvrv_ratio'] = result
        return result
    
    def get_all_metrics(self):
        """
        Dobij site metrike
        """
        return {
            'symbol': self.symbol,
            'timestamp': self.timestamp.isoformat(),
            'metrics': self.metrics
        }
    
    def get_overall_health(self):
        """
        Odredi overall zdravje na blockchainu
        """
        interpretations = [m.get('interpretation', 'neutral').lower() for m in self.metrics.values()]
        
        bullish_count = interpretations.count('bullish')
        bearish_count = interpretations.count('bearish')
        neutral_count = interpretations.count('neutral')
        
        if bullish_count > bearish_count:
            health = 'BULLISH'
        elif bearish_count > bullish_count:
            health = 'BEARISH'
        else:
            health = 'NEUTRAL'
        
        return {
            'overall_health': health,
            'bullish_metrics': bullish_count,
            'bearish_metrics': bearish_count,
            'neutral_metrics': neutral_count
        }
    
    # Helper metodi
    def _interpret_activity(self, count):
        if count > 1000000:
            return 'bullish'
        elif count < 100000:
            return 'bearish'
        return 'neutral'
    
    def _interpret_volume(self, volume):
        if volume > 1000000:
            return 'bullish'
        elif volume < 100000:
            return 'bearish'
        return 'neutral'
    
    def _interpret_exchange_flows(self, net_flow):
        if net_flow > 0:
            return 'bullish'  # Vise izleguvawe (kupuvawe)
        elif net_flow < 0:
            return 'bearish'  # Vise vleguvawe (prodavawe)
        return 'neutral'
    
    def _interpret_whale_activity(self, count):
        if count > 10:
            return 'bullish'
        elif count < 2:
            return 'bearish'
        return 'neutral'
    
    def _interpret_hash_rate(self, hash_rate):
        if hash_rate > 100:  # EH/s
            return 'bullish'
        elif hash_rate < 50:
            return 'bearish'
        return 'neutral'
    
    def _interpret_tvl(self, tvl):
        if tvl > 1000000000:  # $1B
            return 'bullish'
        elif tvl < 100000000:  # $100M
            return 'bearish'
        return 'neutral'
    
    def _interpret_nvt(self, nvt):
        if nvt < 50:
            return 'bullish'  # Niska = aktivna upotreba
        elif nvt > 150:
            return 'bearish'  # Visoka = spekulacija
        return 'neutral'
    
    def _interpret_mvrv(self, mvrv):
        if mvrv > 1.2:
            return 'bullish'  # Investors in good profit
        elif mvrv < 0.8:
            return 'bearish'  # Investors underwater
        return 'neutral'


# PRIMER NA KORISTENJE:
if __name__ == "__main__":
    print("\n" + "="*60)
    print("🔗 ON-CHAIN ANALYSIS SYSTEM")
    print("="*60 + "\n")
    
    # Kreiraj analizator za Bitcoin
    analyzer = OnChainAnalyzer("BTCUSDT")
    
    # Simuliraj metriki (u praksa, ove bi dosegnale od API-ja)
    print("📈 ANALYZING ON-CHAIN METRICS\n")
    
    # Active Addresses
    analyzer.analyze_active_addresses(1500000)
    print("✅ Active Addresses: 1,500,000")
    
    # Transaction Volume
    analyzer.analyze_transaction_volume(500000)
    print("✅ Transaction Volume: 500,000")
    
    # Exchange Flows
    analyzer.analyze_exchange_flows(inflow=50000, outflow=150000)
    print("✅ Exchange Flows: 100,000 net outflow (bullish)")
    
    # Whale Movements
    analyzer.analyze_whale_movements(25)
    print("✅ Whale Movements: 25 transactions")
    
    # Hash Rate (za Bitcoin)
    analyzer.analyze_hash_rate(450)
    print("✅ Hash Rate: 450 EH/s")
    
    # NVT Ratio
    analyzer.analyze_nvt_ratio(market_cap=1000000000000, transaction_volume=20000000000)
    print("✅ NVT Ratio: Calculated")
    
    # MVRV Ratio
    analyzer.analyze_mvrv_ratio(market_value=1000000000000, realized_value=800000000000)
    print("✅ MVRV Ratio: Calculated")
    
    # Summary
    print("\n" + "="*60)
    print("📈 SUMMARY")
    print("="*60)
    
    health = analyzer.get_overall_health()
    print(f"\nOverall Health: {health['overall_health']}")
    print(f"Bullish signals: {health['bullish_metrics']}")
    print(f"Bearish signals: {health['bearish_metrics']}")
    print(f"Neutral signals: {health['neutral_metrics']}")
    
    print("\n" + "="*60 + "\n")
