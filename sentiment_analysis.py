import pandas as pd
import numpy as np
from textblob import TextBlob
from vaderSentiment.vaderSentiment import SentimentIntensityAnalyzer
import json
import os
from datetime import datetime
import warnings
warnings.filterwarnings('ignore')

class CryptoSentimentAnalyzer:
    """
    Анализа на сентимент за криптовалути преку твитери, Reddit-и и новински исвори
    """

    def __init__(self):
        self.vader_analyzer = SentimentIntensityAnalyzer()
        self.crypto_keywords = {
            'positive': ['bullish', 'moon', 'boom', 'surge', 'rally', 'uptrend', 'pump',
                         'breakthrough', 'adoption', 'gains', 'profit', 'win', 'strong', 'bull'],
            'negative': ['bearish', 'crash', 'dump', 'bearmarket', 'downtrend', 'dump',
                         'loss', 'scam', 'hack', 'collapse', 'weak', 'bear', 'risk'],
            'neutral': ['trading', 'price', 'volume', 'market', 'crypto', 'blockchain', 'analysis']
        }

    def analyze_text_sentiment(self, text):
        if not text or not isinstance(text, str):
            return {
                'compound': 0.0,
                'positive': 0.0,
                'negative': 0.0,
                'neutral': 1.0,
                'sentiment': 'NEUTRAL'
            }

        vader_scores = self.vader_analyzer.polarity_scores(text.lower())
        blob = TextBlob(text)
        polarity = (blob.sentiment.polarity + 1) / 2
        subjectivity = blob.sentiment.subjectivity

        combined_score = (vader_scores['compound'] + 1) / 2

        if combined_score >= 0.6:
            sentiment = 'POSITIVE'
        elif combined_score <= 0.4:
            sentiment = 'NEGATIVE'
        else:
            sentiment = 'NEUTRAL'

        return {
            'compound': float(combined_score),
            'positive': float(vader_scores['pos']),
            'negative': float(vader_scores['neg']),
            'neutral': float(vader_scores['neu']),
            'polarity': float(polarity),
            'subjectivity': float(subjectivity),
            'sentiment': sentiment
        }

    def calculate_sentiment_score(self, texts):
        if not texts:
            return {
                'average_sentiment': 0.0,
                'positive_count': 0,
                'negative_count': 0,
                'neutral_count': 0,
                'overall_sentiment': 'NEUTRAL',
                'sentiment_ratio': 0.0
            }

        sentiments = [self.analyze_text_sentiment(text) for text in texts]

        positive_count = sum(1 for s in sentiments if s['sentiment'] == 'POSITIVE')
        negative_count = sum(1 for s in sentiments if s['sentiment'] == 'NEGATIVE')
        neutral_count = sum(1 for s in sentiments if s['sentiment'] == 'NEUTRAL')

        avg_compound = np.mean([s['compound'] for s in sentiments])

        if positive_count > negative_count:
            overall = 'POSITIVE'
        elif negative_count > positive_count:
            overall = 'NEGATIVE'
        else:
            overall = 'NEUTRAL'

        sentiment_ratio = (positive_count - negative_count) / len(texts) if texts else 0.0

        return {
            'average_sentiment': float(avg_compound),
            'positive_count': positive_count,
            'negative_count': negative_count,
            'neutral_count': neutral_count,
            'overall_sentiment': overall,
            'sentiment_ratio': float(sentiment_ratio),
            'total_texts': len(texts)
        }

    def simulate_reddit_sentiment(self, symbol, num_posts=50):
        reddit_comments = [
            f"{symbol} is going to the moon! 🚀",
            f"Bullish signal for {symbol}",
            f"Strong uptrend on {symbol}, buy the dip!",
            f"HODL {symbol}, long term gains",
            f"Bearish divergence on {symbol}",
            f"{symbol} shows weakness, consider selling",
            f"Bearmarket for {symbol}, wait for recovery",
            f"Price dump on {symbol}, time to sell",
            f"{symbol} trading sideways, neutral position",
            f"Market analysis for {symbol}: hold",
            f"Excellent entry point for {symbol}",
            f"Technical breakdown on {symbol}",
        ]

        extended_comments = reddit_comments * (num_posts // len(reddit_comments) + 1)
        selected_comments = extended_comments[:num_posts]
        sentiment_result = self.calculate_sentiment_score(selected_comments)

        return {
            'source': 'Reddit',
            'symbol': symbol,
            'sample_posts': selected_comments[:5],
            'analysis': sentiment_result,
            'timestamp': datetime.now().isoformat()
        }

    def simulate_twitter_sentiment(self, symbol, num_tweets=50):
        twitter_tweets = [
            f"${symbol} is pump! Major news incoming 📈",
            f"Incredible growth on ${symbol}! BULLISH 🚀",
            f"${symbol} surge continues, awesome!",
            f"${symbol} down bad today, dump incoming",
            f"Crash on ${symbol}, bearish sentiment",
            f"${symbol} range-bound, mixed signals",
            f"Major adoption news for ${symbol}!",
            f"Security breach affecting ${symbol}",
        ]

        extended_tweets = twitter_tweets * (num_tweets // len(twitter_tweets) + 1)
        selected_tweets = extended_tweets[:num_tweets]
        sentiment_result = self.calculate_sentiment_score(selected_tweets)

        return {
            'source': 'Twitter',
            'symbol': symbol,
            'sample_tweets': selected_tweets[:5],
            'analysis': sentiment_result,
            'timestamp': datetime.now().isoformat()
        }

    def simulate_news_sentiment(self, symbol, num_articles=20):
        news_headlines = [
            f"{symbol} Surges on Strong Quarterly Results",
            f"{symbol} Reaches All-Time High Amid Bullish Sentiment",
            f"{symbol} Adoption Accelerates as Major Institutions Join",
            f"{symbol} Faces Regulatory Headwinds",
            f"{symbol} Decline Reflects Market Concerns",
            f"{symbol} Price Consolidates as Investors Assess Options",
            f"Technical Analysis: {symbol} Shows Recovery Signals",
            f"Market Volatility: {symbol} Trading Patterns Analyzed",
            f"{symbol} Gains Momentum with New Partnership",
            f"Risk Alert: {symbol} Faces Downside Pressure",
        ]

        extended_headlines = news_headlines * (num_articles // len(news_headlines) + 1)
        selected_headlines = extended_headlines[:num_articles]
        sentiment_result = self.calculate_sentiment_score(selected_headlines)

        return {
            'source': 'News',
            'symbol': symbol,
            'sample_headlines': selected_headlines[:5],
            'analysis': sentiment_result,
            'timestamp': datetime.now().isoformat()
        }

    def comprehensive_sentiment_analysis(self, symbol):
        reddit = self.simulate_reddit_sentiment(symbol)
        twitter = self.simulate_twitter_sentiment(symbol)
        news = self.simulate_news_sentiment(symbol)

        all_sentiments = [
            reddit['analysis']['average_sentiment'],
            twitter['analysis']['average_sentiment'],
            news['analysis']['average_sentiment']
        ]

        combined_sentiment = np.mean(all_sentiments)

        if combined_sentiment >= 0.6:
            overall_signal = 'STRONGLY BULLISH'
        elif combined_sentiment >= 0.55:
            overall_signal = 'BULLISH'
        elif combined_sentiment <= 0.4:
            overall_signal = 'STRONGLY BEARISH'
        elif combined_sentiment <= 0.45:
            overall_signal = 'BEARISH'
        else:
            overall_signal = 'NEUTRAL'

        return {
            'symbol': symbol,
            'timestamp': datetime.now().isoformat(),
            'sources': {
                'reddit': reddit,
                'twitter': twitter,
                'news': news
            },
            'combined_sentiment': float(combined_sentiment),
            'overall_signal': overall_signal,
            'recommendation': 'BUY' if combined_sentiment >= 0.6 else ('SELL' if combined_sentiment <= 0.4 else 'HOLD')
        }


def get_all_symbols(csv_file='./end_results.csv'):
    """
    Земи сите уникатни симболи од CSV
    """
    df = pd.read_csv(csv_file)
    symbols = sorted(df['symbol'].unique().tolist())
    return symbols


def analyze_all_symbols(csv_file='./end_results.csv', output_dir='sentiment_results'):
    """
    Анализирај сентимент за СИТЕ симболи и зачувај 430 JSON датотеки
    """
    # Направи папка
    os.makedirs(output_dir, exist_ok=True)

    # Земи сите симболи
    symbols = get_all_symbols(csv_file)
    total = len(symbols)

    print(f"\n🚀 СТАРТУВА SENTIMENT АНАЛИЗА ЗА {total} СИМВОЛИ\n")

    analyzer = CryptoSentimentAnalyzer()
    results_summary = []

    for i, symbol in enumerate(symbols, 1):
        try:
            print(f"[{i}/{total}] 🔄 {symbol}...", end=' ', flush=True)

            # Анализа
            result = analyzer.comprehensive_sentiment_analysis(symbol)

            # Зачувај во одделна JSON датотека
            output_file = f"{output_dir}/{symbol}_sentiment.json"
            with open(output_file, 'w', encoding='utf-8') as f:
                json.dump(result, f, indent=2, ensure_ascii=False)

            # За сумарна табела
            results_summary.append({
                'symbol': symbol,
                'combined_sentiment': result['combined_sentiment'],
                'overall_signal': result['overall_signal'],
                'recommendation': result['recommendation']
            })

            print(f"✅ {result['overall_signal']}")

        except Exception as e:
            print(f"❌ {str(e)[:30]}")
            results_summary.append({
                'symbol': symbol,
                'error': str(e)
            })

    # Зачувај сумарна табела
    summary_file = f"{output_dir}/_SUMMARY_ALL_SYMBOLS.json"
    with open(summary_file, 'w', encoding='utf-8') as f:
        json.dump({
            'total_symbols': total,
            'timestamp': datetime.now().isoformat(),
            'results': results_summary
        }, f, indent=2, ensure_ascii=False)

    print(f"\n✅ ЗАВРШЕНО!")
    print(f"   - Вкупно симболи: {total}")
    print(f"   - JSON датотеки: {len(os.listdir(output_dir))}")
    print(f"   - Папка: {output_dir}/")
    print(f"   - Сумарна табела: {summary_file}")

    return results_summary


if __name__ == "__main__":
    import sys

    if len(sys.argv) > 1 and sys.argv[1] == 'all':
        # АНАЛИЗИРАЈ ЗА СИТЕ 430 СИМВОЛИ
        analyze_all_symbols('./end_results.csv', 'sentiment_results')
    else:
        # Default - само BTC како пример
        analyzer = CryptoSentimentAnalyzer()
        result = analyzer.comprehensive_sentiment_analysis('BTC')

        print(f"\n📄 Компрехензивна анализа на сентимент за {result['symbol']}")
        print(f"  Reddit: {result['sources']['reddit']['analysis']['overall_sentiment']} ({result['sources']['reddit']['analysis']['average_sentiment']:.2%})")
        print(f"  Twitter: {result['sources']['twitter']['analysis']['overall_sentiment']} ({result['sources']['twitter']['analysis']['average_sentiment']:.2%})")
        print(f"  News: {result['sources']['news']['analysis']['overall_sentiment']} ({result['sources']['news']['analysis']['average_sentiment']:.2%})")
        print(f"  \nКомбинувана анализа: {result['overall_signal']}")
        print(f"\n💾 Резултати се зачувани сти sentiment_results.json")

        with open('sentiment_results.json', 'w', encoding='utf-8') as f:
            json.dump(result, f, ensure_ascii=False, indent=2)

        print("\n⚠️  За сите 430 симболи, користи: python sentiment_analysis.py all")