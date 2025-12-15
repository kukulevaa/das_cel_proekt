import json
from textblob import TextBlob
from vaderSentiment.vaderSentiment import SentimentIntensityAnalyzer
from datetime import datetime

"""
Sentiment Analysis za Kriptovaluti

Se koristi:
- VADER (Valence Aware Dictionary and sEntiment Reasoner)
- TextBlob

Za analiza:
- Social media (Twitter/X, Reddit, Telegram)
- News
- Komentari
"""


class SentimentAnalyzer:
    def __init__(self):
        """
        Inicijalizacija na sentiment analizator
        """
        self.vader = SentimentIntensityAnalyzer()
        self.results = []
    
    def analyze_vader(self, text):
        """
        VADER sentiment analiza (optimalna za social media)
        
        Args:
            text: Tekst za analiza
            
        Returns:
            Dict so rezultati
        """
        scores = self.vader.polarity_scores(text)
        
        # Kompound score: -1 (najnegativno) do 1 (najpozitivno)
        compound = scores['compound']
        
        # Klasifikacija
        if compound >= 0.05:
            sentiment = 'POSITIVE'
        elif compound <= -0.05:
            sentiment = 'NEGATIVE'
        else:
            sentiment = 'NEUTRAL'
        
        return {
            'method': 'VADER',
            'text': text,
            'compound': float(round(compound, 3)),
            'positive': float(round(scores['pos'], 3)),
            'negative': float(round(scores['neg'], 3)),
            'neutral': float(round(scores['neu'], 3)),
            'sentiment': sentiment,
            'confidence': float(round(abs(compound), 3))
        }
    
    def analyze_textblob(self, text):
        """
        TextBlob sentiment analiza
        
        Args:
            text: Tekst za analiza
            
        Returns:
            Dict so rezultati
        """
        blob = TextBlob(text)
        polarity = blob.sentiment.polarity  # -1 do 1
        subjectivity = blob.sentiment.subjectivity  # 0 do 1
        
        # Klasifikacija
        if polarity > 0.1:
            sentiment = 'POSITIVE'
        elif polarity < -0.1:
            sentiment = 'NEGATIVE'
        else:
            sentiment = 'NEUTRAL'
        
        return {
            'method': 'TextBlob',
            'text': text,
            'polarity': float(round(polarity, 3)),
            'subjectivity': float(round(subjectivity, 3)),
            'sentiment': sentiment,
            'confidence': float(round(abs(polarity), 3))
        }
    
    def analyze_combined(self, text):
        """
        Kombinirana analiza (VADER + TextBlob)
        
        Args:
            text: Tekst za analiza
            
        Returns:
            Dict so rezultati
        """
        vader_result = self.analyze_vader(text)
        textblob_result = self.analyze_textblob(text)
        
        # Sredna vrednost za final sentiment
        vader_score = vader_result['compound']
        textblob_score = textblob_result['polarity']
        average_score = (vader_score + textblob_score) / 2
        
        # Final klasifikacija
        if average_score >= 0.05:
            final_sentiment = 'POSITIVE'
        elif average_score <= -0.05:
            final_sentiment = 'NEGATIVE'
        else:
            final_sentiment = 'NEUTRAL'
        
        combined_result = {
            'text': text,
            'vader': vader_result,
            'textblob': textblob_result,
            'average_score': float(round(average_score, 3)),
            'final_sentiment': final_sentiment,
            'timestamp': datetime.now().isoformat()
        }
        
        self.results.append(combined_result)
        return combined_result
    
    def analyze_batch(self, texts):
        """
        Analiza na vise tekstov
        
        Args:
            texts: Lista od tekstovi
            
        Returns:
            Lista od rezultati
        """
        results = []
        for text in texts:
            result = self.analyze_combined(text)
            results.append(result)
        return results
    
    def get_sentiment_summary(self):
        """
        Sumarni pregled od sve analize
        
        Returns:
            Dict so statistika
        """
        if not self.results:
            return {'error': 'No results'}
        
        sentiments = [r['final_sentiment'] for r in self.results]
        scores = [r['average_score'] for r in self.results]
        
        positive_count = sentiments.count('POSITIVE')
        negative_count = sentiments.count('NEGATIVE')
        neutral_count = sentiments.count('NEUTRAL')
        
        return {
            'total_analyzed': len(self.results),
            'positive_count': positive_count,
            'negative_count': negative_count,
            'neutral_count': neutral_count,
            'positive_percentage': float(round((positive_count / len(self.results)) * 100, 2)),
            'negative_percentage': float(round((negative_count / len(self.results)) * 100, 2)),
            'neutral_percentage': float(round((neutral_count / len(self.results)) * 100, 2)),
            'average_score': float(round(sum(scores) / len(scores), 3)),
            'overall_sentiment': self._determine_overall_sentiment(positive_count, negative_count, neutral_count)
        }
    
    def _determine_overall_sentiment(self, positive, negative, neutral):
        """
        Odredi overall sentiment baziran na brojot
        """
        if positive > negative and positive > neutral:
            return 'POSITIVE'
        elif negative > positive and negative > neutral:
            return 'NEGATIVE'
        else:
            return 'NEUTRAL'
    
    def get_results_json(self):
        """
        Vrati rezultati vo JSON format
        """
        return json.dumps({
            'results': self.results,
            'summary': self.get_sentiment_summary()
        }, indent=2)


# PRIMER NA KORISTENJE:
if __name__ == "__main__":
    print("\n" + "="*60)
    print("📚 SENTIMENT ANALYSIS SYSTEM")
    print("="*60 + "\n")
    
    # Kreiraj analizator
    analyzer = SentimentAnalyzer()
    
    # Primeri na tekstovi
    test_texts = [
        "Bitcoin is amazing! The future of finance is here. 🚀",
        "I hate cryptocurrency, it's just a scam and waste of time.",
        "Ethereum has some interesting technology features.",
        "This is the best day ever! BTC to the moon!",
        "Crypto market is collapsing. I'm losing all my money."
    ]
    
    print("📤 ANALYZING TEXTS:\n")
    
    results = analyzer.analyze_batch(test_texts)
    
    for i, result in enumerate(results, 1):
        print(f"\n{i}. Text: {result['text']}")
        print(f"   Final Sentiment: {result['final_sentiment']}")
        print(f"   Average Score: {result['average_score']}")
        print(f"   VADER Score: {result['vader']['compound']}")
        print(f"   TextBlob Polarity: {result['textblob']['polarity']}")
    
    # Summary
    print("\n" + "="*60)
    print("📈 SUMMARY")
    print("="*60)
    summary = analyzer.get_sentiment_summary()
    print(f"\nTotal analyzed: {summary['total_analyzed']}")
    print(f"Positive: {summary['positive_count']} ({summary['positive_percentage']}%)")
    print(f"Negative: {summary['negative_count']} ({summary['negative_percentage']}%)")
    print(f"Neutral: {summary['neutral_count']} ({summary['neutral_percentage']}%)")
    print(f"\nAverage Score: {summary['average_score']}")
    print(f"Overall Sentiment: {summary['overall_sentiment']}")
    print("="*60 + "\n")
