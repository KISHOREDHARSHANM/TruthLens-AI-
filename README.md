# TruthLens AI — Android Misinformation Screening Platform

**Tagline:** *See Beyond Headlines. Discover the Truth.*

TruthLens AI is a native Android application (Kotlin + Jetpack Compose + Material 3) that screens news articles and public URLs for potentially misleading linguistic patterns using a real, on-device NLP and machine learning pipeline paired with local SQLite persistence (Room).

> **Note:** This environment is a native Android build environment. Rather than a Python FastAPI server + web frontend, all NLP preprocessing, TF-IDF vectorization, ML model training/inference, interactive charts, URL extraction, and SQLite storage run directly on-device in Kotlin. Optional cloud Gemini explanations require Firebase AI Logic (currently inactive because Firebase setup was declined).

## Features Implemented

1. **Dashboard**: Hero banner, dismissible quick-start guide, real KPI cards from SQLite records and held-out test evaluations, 7-day activity trend chart, category distribution bars, and recent analysis list.
2. **News Analyzer**: Headline + article text or URL input modes, word/character counter, validation, 3 sample articles, model switcher, and honest classification disclaimer.
3. **URL Verification**: Hardened OkHttp fetcher with SSRF protection (blocks non-HTTP(S) schemes, credentials, localhost, private RFC-1918, link-local/metadata, CGNAT, and unique-local IPv6 ranges on every redirect hop), 1.5 MB byte cap, HTML/JSON-LD metadata parsing, outbound links, and 1-tap ML screening.
4. **Source Explorer**: Clear distinction between ML text screening, external evidence verification, and source credibility indicators, plus retrieved URL records and a searchable public fact-checking directory (Reuters, AP, Snopes, FactCheck.org, AFP, PolitiFact, WHO, NASA, PubMed).
5. **Analysis History**: Persistent Room SQLite history with search, classification filter chips (`Potentially Reliable`, `Needs Verification`, `Potentially Misleading`), sorting, delete confirmation dialogs, and CSV export.
6. **Analytics**: Interactive Compose Canvas charts driven strictly by Room records and real held-out 80/20 test-split evaluations: classification donut chart, daily trend bars, category bars, grouped model comparison (Accuracy, Precision, Recall, F1), and interactive confusion matrix.
7. **Reports**: Export RFC-4180 CSV reports (with formula-injection neutralization) via Android Storage Access Framework (`Save CSV File`), `FileProvider` share sheet (`Share CSV`), or clipboard copy.
8. **Settings & Privacy**: Local analyst profile, default ML model, verification uncertainty band slider, Light/Dark/System theme, manual model retraining, Cloud AI status notice, and privacy notice.

## On-Device ML Pipeline (`com.example.ml`)

- **Dataset**: `app/src/main/res/raw/news_dataset.json` (120 balanced labeled records across Science, Health, Politics, Finance, Technology, Environment).
- **Preprocessing (`TextPreprocessor.kt`)**: HTML/URL removal, normalization, tokenization, stop-word removal, bigram generation, linguistic indicator detection, and category inference.
- **Vectorization (`TfIdfVectorizer.kt`)**: Sublinear TF scaling, smoothed IDF, L2 normalization, and JSON cache serialization (`filesDir/truthlens_models_v1.json`) so models do not retrain on every submission.
- **Models (`Classifiers.kt`)**:
  - Multinomial Naive Bayes (Laplace smoothing)
  - Logistic Regression (L2-regularized SGD)
  - Linear Support Vector Machine (L2-regularized hinge loss via SGD with calibrated probability mapping)
- **Evaluation (`EvaluationMetrics.kt`)**: Stratified 80/20 train/test split (`seed = 42`) computing real Accuracy, Precision, Recall, F1-score, and Confusion Matrix.

## Verification & Testing

Run local JVM and Robolectric tests:

```bash
./gradlew :app:testDebugUnitTest
```

## Responsible Use Disclaimer

TruthLens AI is an informational misinformation-screening tool, not an authoritative fact-checking service. High model confidence indicates linguistic pattern alignment with training data — never factual certainty. Independent verification against primary sources is always required.
