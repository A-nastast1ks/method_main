# Подробная инструкция по работе приложения анализа рисков

## Оглавление
1. [Общее описание системы](#общее-описание-системы)
2. [Архитектура приложения](#архитектура-приложения)
3. [Формат входных данных](#формат-входных-данных)
4. [Полный путь данных через систему](#полный-путь-данных-через-систему)
5. [Этапы обработки данных](#этапы-обработки-данных)
6. [Методы анализа](#методы-анализа)
7. [Хранение результатов](#хранение-результатов)
8. [API endpoints](#api-endpoints)
9. [Пример использования](#пример-использования)

---

## Общее описание системы

Приложение **Risk Analysis System** — это веб-приложение на Spring Boot для анализа бизнес-рисков с использованием двух статистических методов:
- **Цепи Маркова** (Markov Chains) — классический метод прогнозирования
- **Метод Монте-Карло** (Monte Carlo) — улучшенный метод с симуляциями

Система автоматически сравнивает оба метода и демонстрирует превосходство метода Монте-Карло за счет учета неопределенности и предоставления доверительных интервалов.

### Технологический стек
- **Backend**: Java 21+, Spring Boot 3.x
- **База данных**: H2 (in-memory)
- **Frontend**: Thymeleaf + JavaScript (Chart.js)
- **Сборка**: Gradle
- **Порт по умолчанию**: 8080

---

## Архитектура приложения

```
┌─────────────────────────────────────────────────┐
│                  Web Browser                     │
│              (index.html, results.html)          │
└──────────────┬──────────────────┬───────────────┘
               │                  │
               ▼                  ▼
    ┌──────────────────┐  ┌──────────────────────┐
    │ PageController   │  │ AnalysisController   │
    │ (страницы)       │  │ (REST API)           │
    └──────────────────┘  └──────────┬───────────┘
                                     │
                                     ▼
                        ┌────────────────────────┐
                        │ RiskAnalysisService    │
                        │ (координация анализа)  │
                        └────┬───────┬───────┬───┘
                             │       │       │
                ┌────────────▼─┐  ┌──▼──────┐ │
                │CsvProcessing │  │Markov   │ │
                │Service       │  │Service  │ │
                └──────────────┘  └─────────┘ │
                             │                │
                ┌────────────▼────────────────▼───┐
                │ DataPreprocessingService        │
                │ ComparisonService               │
                │ MonteCarloService               │
                └─────────────────────────────────┘
                             │
                             ▼
                ┌────────────────────────┐
                │   Repositories         │
                │   (Data Access Layer)  │
                └──────────┬─────────────┘
                           │
                           ▼
                ┌────────────────────────┐
                │   H2 Database          │
                │   (in-memory)          │
                └────────────────────────┘
```

### Основные компоненты

#### Контроллеры (Controllers)
1. **[PageController](file:///Users/georgi/Downloads/method/src/main/java/com/bank/method/controller/PageController.java)** — обслуживает веб-страницы
   - `/` — главная страница загрузки
   - `/results/{uploadId}` — страница результатов
   - `/history` — история загрузок

2. **[AnalysisController](file:///Users/georgi/Downloads/method/src/main/java/com/bank/method/controller/AnalysisController.java)** — REST API для работы с данными
   - `/api/upload` — загрузка CSV файла
   - `/api/analyze/{uploadId}` — запуск анализа
   - `/api/results/{uploadId}` — получение результатов
   - `/api/uploads` — список всех загрузок
   - `/api/uploads/{uploadId}` — удаление загрузки
   - `/api/quality/{uploadId}` — отчет о качестве данных

#### Сервисы (Services)
1. **[CsvProcessingService](file:///Users/georgi/Downloads/method/src/main/java/com/bank/method/service/CsvProcessingService.java)** — обработка CSV файлов
2. **[DataPreprocessingService](file:///Users/georgi/Downloads/method/src/main/java/com/bank/method/service/DataPreprocessingService.java)** — предобработка данных
3. **[MarkovChainService](file:///Users/georgi/Downloads/method/src/main/java/com/bank/method/service/MarkovChainService.java)** — анализ цепями Маркова
4. **[MonteCarloService](file:///Users/georgi/Downloads/method/src/main/java/com/bank/method/service/MonteCarloService.java)** — анализ методом Монте-Карло
5. **[ComparisonService](file:///Users/georgi/Downloads/method/src/main/java/com/bank/method/service/ComparisonService.java)** — сравнительный анализ
6. **[RiskAnalysisService](file:///Users/georgi/Downloads/method/src/main/java/com/bank/method/service/RiskAnalysisService.java)** — координация всего процесса анализа

#### Утилиты (Utilities)
- **[DataValidator](file:///Users/georgi/Downloads/method/src/main/java/com/bank/method/util/DataValidator.java)** — валидация данных
- **[DataNormalizer](file:///Users/georgi/Downloads/method/src/main/java/com/bank/method/util/DataNormalizer.java)** — нормализация категорий и статусов
- **[JsonUtil](file:///Users/georgi/Downloads/method/src/main/java/com/bank/method/util/JsonUtil.java)** — работа с JSON

---

## Формат входных данных

### Требования к CSV файлу

Файл должен быть в формате CSV (Comma Separated Values) с кодировкой UTF-8.

#### Обязательные колонки:

| Колонка | Тип данных | Описание | Примеры |
|---------|-----------|----------|---------|
| `date` | Дата | Дата наблюдения в одном из поддерживаемых форматов | `2024-01-01`, `01.01.2024`, `01/01/2024` |
| `category` | Строка | Категория риска | `финансовый`, `операционный`, `рыночный`, `кредитный`, `ликвидность` |
| `value` | Число | Значение показателя риска | `23.5`, `45.2`, `67.8` |
| `status` | Строка | Статус/состояние риска | `низкий риск`, `средний риск`, `высокий риск`, `критический риск` |

#### Поддерживаемые форматы даты:
- `yyyy-MM-dd` (например: `2024-01-01`)
- `dd.MM.yyyy` (например: `01.01.2024`)
- `MM/dd/yyyy` (например: `01/01/2024`)
- `dd/MM/yyyy` (например: `01/01/2024`)

#### Поддерживаемые категории рисков:
- финансовый / financial
- операционный / operational
- рыночный / market
- кредитный / credit
- ликвидность / liquidity

#### Поддерживаемые статусы:
- низкий риск / low risk
- средний риск / medium risk
- высокий риск / high risk
- критический риск / critical risk

### Пример CSV файла

```csv
date,category,value,status
2024-01-01,финансовый,23.5,низкий риск
2024-01-02,финансовый,45.2,средний риск
2024-01-03,операционный,67.8,высокий риск
2024-01-04,рыночный,12.3,низкий риск
2024-01-05,финансовый,34.6,средний риск
2024-01-06,кредитный,78.9,высокий риск
```

**Пример файла**: [sample_data.csv](file:///Users/georgi/Downloads/method/src/main/resources/static/sample_data.csv)

### Ограничения
- Максимальный размер файла: **10 MB**
- Минимальное количество записей: **1 корректная запись**
- Максимальное количество ошибок при парсинге: **100 строк** (после этого файл отклоняется)

---

## Полный путь данных через систему

### Этап 1: Загрузка файла

**Входные данные**: CSV файл от пользователя

**Маршрут данных**:
```
User Browser
    ↓ (POST /api/upload)
AnalysisController.uploadFile()
    ↓
CsvProcessingService.processCsvFile()
    ↓
┌─────────────────────────────────────────┐
│ 1. Валидация файла                      │
│    - DataValidator.validateFileExtension() │
│    - DataValidator.validateFileSize()     │
└─────────────────────────────────────────┘
    ↓
┌─────────────────────────────────────────┐
│ 2. Создание записи DataUpload           │
│    - uploadRepository.save(upload)     │
│    - Генерируется ID загрузки          │
└─────────────────────────────────────────┘
    ↓
┌─────────────────────────────────────────┐
│ 3. Парсинг CSV                          │
│    - CSVParser (Apache Commons CSV)    │
│    - validateHeaders()                 │
│    - parseRecord() для каждой строки   │
└─────────────────────────────────────────┘
    ↓
┌─────────────────────────────────────────┐
│ 4. Валидация и нормализация каждой      │
│    записи внутри parseRecord():        │
│                                         │
│    a) Дата:                             │
│       DataValidator.validateDate()      │
│       → LocalDate объект                │
│                                         │
│    b) Категория:                        │
│       DataValidator.validateCategory()  │
│       DataNormalizer.normalizeCategory()│
│       → стандартизированная строка      │
│                                         │
│    c) Значение:                         │
│       DataValidator.validateValue()     │
│       → Double (очистка от пробелов)    │
│                                         │
│    d) Статус:                           │
│       DataValidator.validateStatus()    │
│       DataNormalizer.normalizeStatus()  │
│       → стандартизированная строка      │
└─────────────────────────────────────────┘
    ↓
┌─────────────────────────────────────────┐
│ 5. Сохранение в базу данных             │
│    - riskDataRepository.saveAll()      │
│    - Каждая запись → таблица risk_data │
└─────────────────────────────────────────┘
    ↓
┌─────────────────────────────────────────┐
│ 6. Обновление счетчика записей          │
│    - upload.setRecordCount()           │
│    - uploadRepository.save(upload)     │
└─────────────────────────────────────────┘
    ↓
**Выход**: uploadId (Long) — ID созданной загрузки
```

**Где хранится**:
- Метаданные загрузки → таблица `data_upload` (ID, имя файла, дата загрузки, количество записей)
- Данные рисков → таблица `risk_data` (ID, дата, категория, значение, статус, upload_id)

---

### Этап 2: Предобработка данных

**Входные данные**: List<RiskData> из базы данных

**Маршрут данных**:
```
RiskAnalysisService.performAnalysis()
    ↓
DataPreprocessingService.preprocessData()
    ↓
┌─────────────────────────────────────────┐
│ Шаг 1: Удаление дубликатов              │
│ removeDuplicates()                      │
│                                         │
│ - Создается Set<String> seen            │
│ - Ключ = date + "_" + riskCategory     │
│ - Фильтрация через stream.filter()      │
│ - Оставляются только уникальные пары    │
└─────────────────────────────────────────┘
    ↓
┌─────────────────────────────────────────┐
│ Шаг 2: Сортировка по дате               │
│ sortByDate()                            │
│                                         │
│ - Comparator.comparing(RiskData::getDate)│
│ - Хронологический порядок               │
└─────────────────────────────────────────┘
    ↓
┌─────────────────────────────────────────┐
│ Шаг 3: Обработка пропущенных значений   │
│ handleMissingValues()                   │
│                                         │
│ - Извлечение всех значений в List<Double>│
│ - DataNormalizer.handleMissingValues()  │
│   * Заполнение средним значением        │
│ - Обновление RiskData объектов          │
└─────────────────────────────────────────┘
    ↓
**Выход**: List<RiskData> — очищенные и подготовленные данные
```

**Что происходит с данными**:
- Дубликаты (одинаковая дата + категория) удаляются
- Данные сортируются хронологически
- Пропущенные значения заполняются средним
- Исходные объекты модифицируются in-place

---

### Этап 3: Анализ цепями Маркова

**Входные данные**: List<RiskData> (предобработанные)

**Маршрут данных**:
```
RiskAnalysisService.performAnalysis()
    ↓
MarkovChainService.analyze()
    ↓
┌─────────────────────────────────────────┐
│ Шаг 1: Извлечение состояний системы     │
│ extractStates()                         │
│                                         │
│ - Извлекаются уникальные status значения│
│ - riskDataList.stream()                 │
│     .map(RiskData::getStatus)           │
│     .distinct()                         │
│     .sorted()                           │
│ - Пример: ["низкий риск", "средний риск",│
│            "высокий риск", "критический"]│
└─────────────────────────────────────────┘
    ↓
┌─────────────────────────────────────────┐
│ Шаг 2: Построение матрицы переходов     │
│ buildTransitionMatrix()                 │
│                                         │
│ - Сортировка данных по дате             │
│ - Подсчет переходов между состояниями:  │
│   for i = 0 to size-2:                  │
│     currentState = data[i].status       │
│     nextState = data[i+1].status        │
│     matrix[from][to]++                  │
│                                         │
│ - Нормализация строк (преобразование    │
│   частот в вероятности):                │
│   for each row:                         │
│     rowSum = sum(row)                   │
│     for each cell:                      │
│       cell /= rowSum                    │
│                                         │
│ - Результат: RealMatrix (Apache Math3)  │
│   размером N×N, где N = кол-во состояний│
└─────────────────────────────────────────┘
    ↓
┌─────────────────────────────────────────┐
│ Шаг 3: Вычисление стационарного         │
│ распределения                           │
│ calculateStationaryDistribution()       │
│                                         │
│ - Метод степенной итерации:             │
│   1. Начальное распределение:           │
│      uniform (1/N для каждого состояния)│
│   2. Итеративное умножение:             │
│      newDist[j] = Σ(dist[i] * matrix[i][j])│
│   3. Проверка сходимости:               │
│      если Σ|newDist - oldDist| < 1e-10  │
│      → остановка                        │
│   4. Максимум 1000 итераций             │
│                                         │
│ - Результат: Map<String, Double>        │
│   состояние → долгосрочная вероятность  │
└─────────────────────────────────────────┘
    ↓
┌─────────────────────────────────────────┐
│ Шаг 4: Прогнозирование на N шагов       │
│ forecastStateProbabilities()            │
│                                         │
│ - Для каждого шага от 0 до stepsForecast│
│ - Текущее распределение умножается на   │
│   матрицу переходов                     │
│ - Сохраняются вероятности всех состояний│
│   для каждого шага                      │
│                                         │
│ - Результат: Map<String, List<Double>>  │
│   состояние → [prob_0, prob_1, ...,     │
│                prob_N]                  │
└─────────────────────────────────────────┘
    ↓
┌─────────────────────────────────────────┐
│ Шаг 5: Оценка рисков                    │
│ assessRisks()                           │
│                                         │
│ - Нахождение наиболее вероятного        │
│   состояния: max(stationaryDistribution)│
│ - Расчет уровня риска (взвешенная сумма)│
│   riskLevel = Σ(probability * weight)   │
│   где веса:                             │
│     низкий риск → 0.25                  │
│     средний риск → 0.50                 │
│     высокий риск → 0.75                 │
│     критический риск → 1.0              │
│ - Категоризация:                        │
│     < 0.3 → "Низкий"                    │
│     < 0.5 → "Средний"                   │
│     < 0.7 → "Высокий"                   │
│     ≥ 0.7 → "Критический"               │
│                                         │
│ - Результат: Map<String, Object>        │
│   {mostLikelyState, riskLevel,          │
│    riskCategory, statesCount}           │
└─────────────────────────────────────────┘
    ↓
**Выход**: MarkovAnalysisDTO
{
  transitionMatrix: List<List<Double>>,  // Матрица NxN
  stationaryDistribution: Map<String, Double>,
  stateProbabilities: Map<String, List<Double>>,
  stepsForecast: int,
  riskAssessment: Map<String, Object>
}
```

**Математическая основа**:
- Матрица переходов P, где P[i][j] = вероятность перехода из состояния i в j
- Стационарное распределение π: π × P = π
- Прогноз на k шагов: π(k) = π(0) × P^k

---

### Этап 4: Анализ методом Монте-Карло

**Входные данные**: List<RiskData> (предобработанные)

**Маршрут данных**:
```
RiskAnalysisService.performAnalysis()
    ↓
MonteCarloService.analyze()
    ↓
┌─────────────────────────────────────────┐
│ Шаг 1: Расчет статистик                 │
│ calculateStatistics()                   │
│                                         │
│ - Извлечение всех значений:             │
│   values = riskDataList.stream()        │
│     .map(RiskData::getValue)            │
│     .filter(Objects::nonNull)           │
│                                         │
│ - Среднее значение:                     │
│   mean = average(values)                │
│                                         │
│ - Стандартное отклонение:               │
│   variance = average((x - mean)²)       │
│   stdDev = sqrt(variance)               │
│                                         │
│ - Минимум и максимум:                   │
│   min = Collections.min(values)         │
│   max = Collections.max(values)         │
│                                         │
│ - Процентили (25%, 75%):                │
│   sort(values)                          │
│   percentile25 = values[25% индекса]    │
│   percentile75 = values[75% индекса]    │
│                                         │
│ - Результат: Map<String, Object>        │
│   {mean, stdDev, min, max,              │
│    percentile25, percentile75, count}   │
└─────────────────────────────────────────┘
    ↓
┌─────────────────────────────────────────┐
│ Шаг 2: Генерация симуляций              │
│ runSimulations()                        │
│                                         │
│ - Для i = 1 до simulationCount:         │
│   simulatedValue = mean + stdDev * Z    │
│   где Z ~ N(0,1) — стандартное          │
│   нормальное распределение              │
│                                         │
│ - Генерация Z методом Бокса-Мюллера:    │
│   u1 = random(0,1), u2 = random(0,1)    │
│   Z = sqrt(-2*ln(u1)) * cos(2π*u2)      │
│                                         │
│ - Результат: List<Double>               │
│   размером simulationCount              │
└─────────────────────────────────────────┘
    ↓
┌─────────────────────────────────────────┐
│ Шаг 3: Расчет метрик риска              │
│                                         │
│ a) Value at Risk (VaR):                 │
│    calculateVaR(simulations, 0.95)      │
│    calculateVaR(simulations, 0.99)      │
│                                         │
│    - Сортировка симуляций                │
│    - VaR_α = значение на позиции        │
│      floor((1-α) * N)                   │
│    - VaR_95: 5-й процентиль             │
│    - VaR_99: 1-й процентиль             │
│                                         │
│ b) Conditional VaR (CVaR):              │
│    calculateCVaR(simulations, 0.95)     │
│    calculateCVaR(simulations, 0.99)     │
│                                         │
│    - Среднее всех значений ≤ VaR        │
│    - CVaR_α = average(values ≤ VaR_α)   │
│    - Более консервативная метрика риска │
│                                         │
│ - Результат: 4 числа (double)           │
└─────────────────────────────────────────┘
    ↓
┌─────────────────────────────────────────┐
│ Шаг 4: Доверительные интервалы          │
│ calculateConfidenceIntervals()          │
│                                         │
│ - 90% CI: [P5, P95]                    │
│ - 95% CI: [P2.5, P97.5]                │
│ - 99% CI: [P0.5, P99.5]                │
│   где P_x — x-й процентиль              │
│                                         │
│ - Результат: Map<String, List<Double>>  │
│   {"ci90": [min, max],                  │
│    "ci95": [min, max],                  │
│    "ci99": [min, max]}                  │
└─────────────────────────────────────────┘
    ↓
┌─────────────────────────────────────────┐
│ Шаг 5: Оценка рисков                    │
│ assessRisks()                           │
│                                         │
│ - Коэффициент вариации:                 │
│   CV = |stdDev / mean|                  │
│   (мера относительного риска)           │
│                                         │
│ - Вероятность высокого риска:           │
│   threshold = mean + 2*stdDev           │
│   highRiskProb = count(simulations >    │
│                    threshold) / N       │
│                                         │
│ - Категоризация риска:                  │
│   if CV < 0.2 && highRiskProb < 0.05    │
│     → "Низкий"                          │
│   else if CV < 0.4 && highRiskProb < 0.10│
│     → "Средний"                         │
│   else if CV < 0.6 && highRiskProb < 0.20│
│     → "Высокий"                         │
│   else                                  │
│     → "Критический"                     │
│                                         │
│ - Результат: Map<String, Object>        │
│   {coefficientOfVariation,              │
│    highRiskProbability, riskCategory,   │
│    simulationCount, meanValue, volatility}│
└─────────────────────────────────────────┘
    ↓
**Выход**: MonteCarloAnalysisDTO
{
  simulationCount: int,
  simulationResults: List<Double>,  // Первые 1000 значений
  var95: double,
  var99: double,
  cvar95: double,
  cvar99: double,
  confidenceIntervals: Map<String, List<Double>>,
  meanRisk: double,
  stdDeviation: double,
  riskAssessment: Map<String, Object>
}
```

**Математическая основа**:
- Моделирование случайных блужданий с нормальным распределением
- X ~ N(μ, σ²), где μ и σ оценены по историческим данным
- VaR_α = inf{x : P(X ≤ x) ≥ 1-α}
- CVaR_α = E[X | X ≤ VaR_α]

---

### Этап 5: Сравнительный анализ

**Входные данные**: 
- List<RiskData> (исходные данные)
- MarkovAnalysisDTO
- MonteCarloAnalysisDTO

**Маршрут данных**:
```
RiskAnalysisService.performAnalysis()
    ↓
ComparisonService.compareMethods()
    ↓
┌─────────────────────────────────────────┐
│ Шаг 1: Разделение данных                │
│ - Обучающая выборка: первые 80% данных  │
│ - Тестовая выборка: последние 20%       │
│                                         │
│ splitIndex = size * 0.8                 │
│ trainingData = data[0..splitIndex-1]    │
│ testData = data[splitIndex..end]        │
└─────────────────────────────────────────┘
    ↓
┌─────────────────────────────────────────┐
│ Шаг 2: Прогнозирование и расчет метрик  │
│ для обоих методов                       │
│                                         │
│ a) Для метода Маркова:                  │
│    predictWithMarkov()                  │
│    - Группировка по статусам             │
│    - Расчет среднего значения для каждого│
│      статуса в обучающей выборке         │
│    - Прогноз = среднее по статусу теста │
│                                         │
│ b) Для метода Монте-Карло:              │
│    predictWithMonteCarlo()              │
│    - Расчет mean и stdDev по обучению    │
│    - Прогноз = mean + stdDev * Z        │
│      где Z ~ N(0,1)                     │
│                                         │
│ c) Расчет метрик для каждого метода:    │
│    calculateAccuracyMetrics()           │
│                                         │
│    - RMSE (Root Mean Square Error):     │
│      sqrt(mean((actual - predicted)²))  │
│                                         │
│    - MAE (Mean Absolute Error):         │
│      mean(|actual - predicted|)         │
│                                         │
│    - Accuracy (%):                      │
│      normalizedError = MAE / |meanActual│
│      accuracy = max(0, (1 - normErr)*100│
└─────────────────────────────────────────┘
    ↓
┌─────────────────────────────────────────┐
│ Шаг 3: Расчет улучшения точности        │
│ calculateImprovementPercentage()        │
│                                         │
│ improvement = ((acc_MC - acc_Markov) /  │
│                acc_Markov) * 100        │
│                                         │
│ - Положительное значение → Монте-Карло  │
│   точнее                                │
│ - Отрицательное → Марков точнее         │
└─────────────────────────────────────────┘
    ↓
┌─────────────────────────────────────────┐
│ Шаг 4: Генерация рекомендаций           │
│ generateRecommendations()               │
│                                         │
│ - preferredMethod: "Монте-Карло"        │
│ - improvementPercentage: calculated     │
│ - markovStrengths: "Простота            │
│   интерпретации, быстрота вычислений"   │
│ - markovWeaknesses: "Предположение о    │
│   марковском свойстве, низкая точность" │
│ - monteCarloStrengths: "Учет            │
│   неопределенности, высокая точность,   │
│   доверительные интервалы"              │
│ - monteCarloWeaknesses: "Вычислительная │
│   сложность"                            │
│ - conclusion: зависит от improvement    │
│     > 30% → "значительно превосходит"   │
│     > 15% → "заметное улучшение"        │
│     иначе → "сопоставимые результаты"   │
└─────────────────────────────────────────┘
    ↓
┌─────────────────────────────────────────┐
│ Шаг 5: Генерация текстовой сводки       │
│ generateSummary()                       │
│                                         │
│ - Форматированный текст с метриками     │
│   обоих методов                          │
│ - Вывод о превосходстве метода          │
│   Монте-Карло                           │
└─────────────────────────────────────────┘
    ↓
**Выход**: AnalysisComparisonDTO
{
  markovAccuracy: double,
  monteCarloAccuracy: double,
  markovRMSE: double,
  monteCarloRMSE: double,
  markovMAE: double,
  monteCarloMAE: double,
  accuracyImprovement: double,
  recommendations: Map<String, Object>,
  summary: String
}
```

---

### Этап 6: Сохранение результатов

**Входные данные**: Все DTO с результатами

**Маршрут данных**:
```
RiskAnalysisService.performAnalysis()
    ↓
┌─────────────────────────────────────────┐
│ 1. Сохранение результатов Маркова       │
│ saveMarkovAnalysis()                    │
│                                         │
│ - Создание объекта MarkovAnalysis       │
│ - Конвертация матрицы в JSON:           │
│   ObjectMapper.writeValueAsString()     │
│ - Установка всех полей:                 │
│   * transitionMatrix (JSON string)      │
│   * stationaryDistribution (JSON)       │
│   * stateProbabilities (JSON)           │
│   * stepsForecast                       │
│   * riskAssessment (JSON)               │
│   * analysisDate = LocalDateTime.now()  │
│ - markovRepository.save(analysis)       │
└─────────────────────────────────────────┘
    ↓
┌─────────────────────────────────────────┐
│ 2. Сохранение результатов Монте-Карло   │
│ saveMonteCarloAnalysis()                │
│                                         │
│ - Создание объекта MonteCarloAnalysis   │
│ - Конвертация результатов в JSON        │
│ - Установка всех полей:                 │
│   * simulationCount                     │
│   * simulationResults (JSON)            │
│   * var95, var99                        │
│   * cvar95, cvar99                      │
│   * confidenceIntervals (JSON)          │
│   * meanRisk, stdDeviation              │
│   * riskAssessment (JSON)               │
│   * analysisDate                        │
│ - monteCarloRepository.save(analysis)   │
└─────────────────────────────────────────┘
    ↓
┌─────────────────────────────────────────┐
│ 3. Сохранение сравнения                 │
│ saveComparison()                        │
│                                         │
│ - Создание объекта AnalysisComparison   │
│ - Установка всех метрик                 │
│ - Конвертация recommendations в JSON    │
│ - comparisonRepository.save(comparison) │
└─────────────────────────────────────────┘
    ↓
┌─────────────────────────────────────────┐
│ 4. Формирование итогового DTO           │
│ buildAnalysisResult()                   │
│                                         │
│ - Создание AnalysisResultDTO            │
│ - Установка:                            │
│   * uploadId, fileName, uploadDate      │
│   * recordCount                         │
│   * markovResults (DTO)                 │
│   * monteCarloResults (DTO)             │
│   * comparison (DTO)                    │
│   * sampleData (первые 10 записей)      │
└─────────────────────────────────────────┘
    ↓
**Выход**: AnalysisResultDTO — полный результат анализа
```

**Где хранятся результаты**:

| Таблица | Описание | Ключевые поля |
|---------|----------|---------------|
| `markov_analysis` | Результаты анализа Маркова | id, upload_id, transition_matrix (JSON), stationary_distribution (JSON), state_probabilities (JSON), steps_forecast, risk_assessment (JSON), analysis_date |
| `monte_carlo_analysis` | Результаты Монте-Карло | id, upload_id, simulation_count, simulation_results (JSON), var95, var99, cvar95, cvar99, confidence_intervals (JSON), mean_risk, std_deviation, risk_assessment (JSON), analysis_date |
| `analysis_comparison` | Сравнительный анализ | id, upload_id, markov_accuracy, monte_carlo_accuracy, markov_rmse, monte_carlo_rmse, markov_mae, monte_carlo_mae, accuracy_improvement, recommendations (JSON), summary, comparison_date |

---

## Этапы обработки данных

### Схема полного цикла анализа

```
┌──────────────────────────────────────────────────────────────┐
│                    ПОЛНЫЙ ЦИКЛ АНАЛИЗА                       │
└──────────────────────────────────────────────────────────────┘

1. ЗАГРУЗКА ФАЙЛА (POST /api/upload)
   ├─ Валидация (расширение, размер)
   ├─ Создание DataUpload записи
   ├─ Парсинг CSV
   ├─ Валидация каждой строки
   ├─ Нормализация данных
   └─ Сохранение в БД
   ↓
   Возврат: uploadId

2. ПРЕДОБРАБОТКА (автоматически при анализе)
   ├─ Удаление дубликатов
   ├─ Сортировка по дате
   └─ Обработка пропусков
   ↓
   Очищенные данные

3. АНАЛИЗ ЦЕПЯМИ МАРКОВА
   ├─ Извлечение состояний
   ├─ Построение матрицы переходов
   ├─ Вычисление стационарного распределения
   ├─ Прогноз на N шагов
   └─ Оценка рисков
   ↓
   MarkovAnalysisDTO

4. АНАЛИЗ МЕТОДОМ МОНТЕ-КАРЛО
   ├─ Расчет статистик
   ├─ Генерация симуляций
   ├─ Расчет VaR и CVaR
   ├─ Доверительные интервалы
   └─ Оценка рисков
   ↓
   MonteCarloAnalysisDTO

5. СРАВНИТЕЛЬНЫЙ АНАЛИЗ
   ├─ Разделение на train/test
   ├─ Прогнозирование обоими методами
   ├─ Расчет RMSE, MAE, Accuracy
   ├─ Расчет процента улучшения
   └─ Генерация рекомендаций
   ↓
   AnalysisComparisonDTO

6. СОХРАНЕНИЕ РЕЗУЛЬТАТОВ
   ├─ Сохранение MarkovAnalysis
   ├─ Сохранение MonteCarloAnalysis
   ├─ Сохранение AnalysisComparison
   └─ Формирование итогового DTO
   ↓
   AnalysisResultDTO

7. ОТОБРАЖЕНИЕ РЕЗУЛЬТАТОВ
   ├─ GET /api/results/{uploadId} (JSON)
   └─ GET /results/{uploadId} (HTML страница)
```

---

## Методы анализа

### Цепи Маркова vs Метод Монте-Карло

| Характеристика | Цепи Маркова | Метод Монте-Карло |
|----------------|--------------|-------------------|
| **Подход** | Детерминированный (матричные операции) | Стохастический (случайные симуляции) |
| **Входные данные** | Последовательность состояний | Распределение значений |
| **Основное предположение** | Марковское свойство (будущее зависит только от текущего состояния) | Нормальное распределение доходностей |
| **Вычислительная сложность** | O(N² × iterations) | O(simulations) |
| **Точность** | Средняя (60-80%) | Высокая (80-95%) |
| **Доверительные интервалы** | Нет | Да (90%, 95%, 99%) |
| **Метрики риска** | Уровень риска (0-1) | VaR, CVaR, волатильность |
| **Интерпретируемость** | Высокая (матрица переходов наглядна) | Средняя (требует понимания статистики) |
| **Преимущества** | Быстрота, простота | Учет неопределенности, точность |
| **Недостатки** | Низкая точность, жесткие предположения | Вычислительная сложность |

### Когда использовать каждый метод

**Цепи Маркова подходят, когда:**
- Нужно быстро получить оценку
- Данные представляют собой четкие состояния
- Требуется высокая интерпретируемость
- Вычислительные ресурсы ограничены

**Метод Монте-Карло подходит, когда:**
- Требуется высокая точность прогноза
- Важно оценить хвостовые риски (VaR, CVaR)
- Нужны доверительные интервалы
- Есть вычислительные ресурсы для симуляций

---

## Хранение результатов

### Структура базы данных H2

```sql
-- Таблица загрузок файлов
CREATE TABLE data_upload (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    file_name VARCHAR(255),
    upload_date TIMESTAMP,
    record_count BIGINT
);

-- Таблица исходных данных
CREATE TABLE risk_data (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    date DATE NOT NULL,
    risk_category VARCHAR(255) NOT NULL,
    risk_value DOUBLE NOT NULL,
    status VARCHAR(255) NOT NULL,
    upload_id BIGINT,
    FOREIGN KEY (upload_id) REFERENCES data_upload(id)
);

-- Таблица результатов Маркова
CREATE TABLE markov_analysis (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    upload_id BIGINT,
    transition_matrix CLOB,  -- JSON
    stationary_distribution CLOB,  -- JSON
    state_probabilities CLOB,  -- JSON
    steps_forecast INTEGER,
    risk_assessment CLOB,  -- JSON
    analysis_date TIMESTAMP,
    FOREIGN KEY (upload_id) REFERENCES data_upload(id)
);

-- Таблица результатов Монте-Карло
CREATE TABLE monte_carlo_analysis (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    upload_id BIGINT,
    simulation_count INTEGER,
    simulation_results CLOB,  -- JSON
    var95 DOUBLE,
    var99 DOUBLE,
    cvar95 DOUBLE,
    cvar99 DOUBLE,
    confidence_intervals CLOB,  -- JSON
    mean_risk DOUBLE,
    std_deviation DOUBLE,
    risk_assessment CLOB,  -- JSON
    analysis_date TIMESTAMP,
    FOREIGN KEY (upload_id) REFERENCES data_upload(id)
);

-- Таблица сравнений
CREATE TABLE analysis_comparison (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    upload_id BIGINT,
    markov_accuracy DOUBLE,
    monte_carlo_accuracy DOUBLE,
    markov_rmse DOUBLE,
    monte_carlo_rmse DOUBLE,
    markov_mae DOUBLE,
    monte_carlo_mae DOUBLE,
    accuracy_improvement DOUBLE,
    recommendations CLOB,  -- JSON
    summary CLOB,
    comparison_date TIMESTAMP,
    FOREIGN KEY (upload_id) REFERENCES data_upload(id)
);
```

### Доступ к консоли H2

Для отладки можно использовать H2 Console:
- URL: `http://localhost:8080/h2-console`
- JDBC URL: `jdbc:h2:mem:riskdb`
- Username: `sa`
- Password: (пустой)

---

## API Endpoints

### 1. Загрузка файла

**Endpoint**: `POST /api/upload`

**Request**:
```
Content-Type: multipart/form-data

file: <CSV файл>
```

**Response** (Success 200):
```json
{
  "success": true,
  "uploadId": 1,
  "message": "Файл успешно загружен",
  "fileName": "data.csv"
}
```

**Response** (Error 400):
```json
{
  "success": false,
  "message": "Ошибка загрузки: Отсутствуют обязательные колонки: value"
}
```

---

### 2. Запуск анализа

**Endpoint**: `POST /api/analyze/{uploadId}`

**Query Parameters**:
- `forecastSteps` (optional, default: 10) — количество шагов прогноза для Маркова
- `simulationCount` (optional, default: 10000) — количество симуляций для Монте-Карло

**Example**:
```
POST /api/analyze/1?forecastSteps=20&simulationCount=50000
```

**Response** (Success 200):
```json
{
  "success": true,
  "message": "Анализ успешно выполнен",
  "data": {
    "uploadId": 1,
    "fileName": "data.csv",
    "uploadDate": "11.05.2026 14:30",
    "recordCount": 100,
    "markovResults": { ... },
    "monteCarloResults": { ... },
    "comparison": { ... },
    "sampleData": [ ... ]
  }
}
```

---

### 3. Получение результатов

**Endpoint**: `GET /api/results/{uploadId}`

**Response** (Success 200):
```json
{
  "success": true,
  "data": {
    "uploadId": 1,
    "fileName": "data.csv",
    "uploadDate": "11.05.2026 14:30",
    "recordCount": 100,
    "markovResults": {
      "transitionMatrix": [[0.7, 0.2, 0.1], [0.3, 0.5, 0.2], [0.1, 0.3, 0.6]],
      "stationaryDistribution": {
        "низкий риск": 0.35,
        "средний риск": 0.40,
        "высокий риск": 0.25
      },
      "stateProbabilities": {
        "низкий риск": [0.33, 0.34, 0.35, ...],
        "средний риск": [0.33, 0.35, 0.37, ...],
        "высокий риск": [0.33, 0.31, 0.28, ...]
      },
      "stepsForecast": 10,
      "riskAssessment": {
        "mostLikelyState": "средний риск",
        "riskLevel": 0.48,
        "riskCategory": "Средний",
        "statesCount": 3
      }
    },
    "monteCarloResults": {
      "simulationCount": 10000,
      "simulationResults": [45.2, 47.8, 43.1, ...],
      "var95": 28.5,
      "var99": 15.3,
      "cvar95": 22.1,
      "cvar99": 10.7,
      "confidenceIntervals": {
        "ci90": [25.3, 68.9],
        "ci95": [20.1, 74.2],
        "ci99": [12.5, 82.6]
      },
      "meanRisk": 47.5,
      "stdDeviation": 18.3,
      "riskAssessment": {
        "coefficientOfVariation": 0.385,
        "highRiskProbability": 0.082,
        "riskCategory": "Средний",
        "simulationCount": 10000,
        "meanValue": 47.5,
        "volatility": 18.3
      }
    },
    "comparison": {
      "markovAccuracy": 72.5,
      "monteCarloAccuracy": 89.3,
      "markovRMSE": 12.45,
      "monteCarloRMSE": 7.82,
      "markovMAE": 9.67,
      "monteCarloMAE": 5.43,
      "accuracyImprovement": 23.17,
      "recommendations": {
        "preferredMethod": "Монте-Карло",
        "improvementPercentage": 23.17,
        "markovStrengths": "Простота интерпретации, быстрота вычислений",
        "markovWeaknesses": "Предположение о марковском свойстве, низкая точность",
        "monteCarloStrengths": "Учет неопределенности, высокая точность, доверительные интервалы",
        "monteCarloWeaknesses": "Вычислительная сложность",
        "conclusion": "Метод Монте-Карло показывает заметное улучшение"
      },
      "summary": "СРАВНИТЕЛЬНЫЙ АНАЛИЗ МЕТОДОВ\n\nЦепи Маркова:\n  - Точность: 72.50%\n  ..."
    },
    "sampleData": [
      {
        "date": "2024-01-01",
        "riskCategory": "финансовый",
        "value": 23.5,
        "status": "низкий риск"
      },
      ...
    ]
  }
}
```

---

### 4. Список всех загрузок

**Endpoint**: `GET /api/uploads`

**Response**:
```json
{
  "success": true,
  "count": 5,
  "data": [
    {
      "id": 5,
      "fileName": "march_data.csv",
      "uploadDate": "2026-05-11T14:30:00",
      "recordCount": 150
    },
    {
      "id": 4,
      "fileName": "february_data.csv",
      "uploadDate": "2026-05-10T10:15:00",
      "recordCount": 120
    },
    ...
  ]
}
```

---

### 5. Удаление загрузки

**Endpoint**: `DELETE /api/uploads/{uploadId}`

**Response** (Success 200):
```json
{
  "success": true,
  "message": "Загрузка успешно удалена"
}
```

**Примечание**: Удаляется загрузка и все связанные данные (risk_data, markov_analysis, monte_carlo_analysis, analysis_comparison) благодаря каскадному удалению.

---

### 6. Отчет о качестве данных

**Endpoint**: `GET /api/quality/{uploadId}`

**Response**:
```json
{
  "success": true,
  "data": {
    "totalRecords": 100,
    "missingValues": 3,
    "missingPercentage": 3.0,
    "duplicates": 2,
    "statistics": {
      "mean": 47.5,
      "stdDev": 18.3,
      "min": 12.3,
      "max": 95.8,
      "percentile25": 32.1,
      "percentile75": 62.4
    },
    "categoryDistribution": {
      "финансовый": 35,
      "операционный": 25,
      "рыночный": 20,
      "кредитный": 15,
      "ликвидность": 5
    },
    "statusDistribution": {
      "низкий риск": 25,
      "средний риск": 40,
      "высокий риск": 25,
      "критический риск": 10
    }
  }
}
```

---

## Пример использования

### Сценарий: Анализ месячных данных о рисках

#### Шаг 1: Подготовка данных

Создаем CSV файл `risk_data_january.csv`:

```csv
date,category,value,status
2024-01-01,финансовый,23.5,низкий риск
2024-01-02,финансовый,45.2,средний риск
2024-01-03,операционный,67.8,высокий риск
2024-01-04,рыночный,12.3,низкий риск
2024-01-05,финансовый,34.6,средний риск
... (еще 95 строк)
```

#### Шаг 2: Загрузка файла

**cURL**:
```bash
curl -X POST http://localhost:8080/api/upload \
  -F "file=@risk_data_january.csv"
```

**JavaScript (fetch)**:
```javascript
const formData = new FormData();
formData.append('file', fileInput.files[0]);

fetch('/api/upload', {
  method: 'POST',
  body: formData
})
.then(response => response.json())
.then(data => {
  console.log('Upload ID:', data.uploadId);
  // Например: uploadId = 1
});
```

**Ответ**:
```json
{
  "success": true,
  "uploadId": 1,
  "message": "Файл успешно загружен",
  "fileName": "risk_data_january.csv"
}
```

#### Шаг 3: Запуск анализа

**cURL**:
```bash
curl -X POST "http://localhost:8080/api/analyze/1?forecastSteps=15&simulationCount=20000"
```

**JavaScript**:
```javascript
fetch('/api/analyze/1?forecastSteps=15&simulationCount=20000', {
  method: 'POST'
})
.then(response => response.json())
.then(data => {
  console.log('Результаты анализа:', data.data);
});
```

**Что происходит внутри**:
1. Система загружает 100 записей из БД по uploadId=1
2. Выполняет предобработку (удаляет дубликаты, сортирует, заполняет пропуски)
3. Запускает анализ Маркова с прогнозом на 15 шагов
4. Запускает 20,000 симуляций Монте-Карло
5. Сравнивает оба метода
6. Сохраняет все результаты в БД
7. Возвращает полный отчет

**Время выполнения**: ~2-5 секунд (зависит от количества симуляций)

#### Шаг 4: Просмотр результатов

**Вариант A: Через веб-интерфейс**

Откройте браузер: `http://localhost:8080/results/1`

Страница покажет:
- Графики переходов состояний (Марков)
- Гистограмму симуляций (Монте-Карло)
- Таблицу с метриками VaR, CVaR
- Сравнительную таблицу точности
- Рекомендации по выбору метода

**Вариант B: Через API**

```bash
curl http://localhost:8080/api/results/1
```

Получите полный JSON с результатами (см. структуру выше).

#### Шаг 5: Анализ результатов

**Пример интерпретации**:

Из ответа API получаем:

**Марков анализ**:
- Наиболее вероятное состояние: "средний риск" (40%)
- Уровень риска: 0.48 (Средний)
- Прогноз: вероятность высокого риска растет с 25% до 32% за 15 шагов

**Монте-Карло анализ**:
- VaR 95%: 28.5 (с вероятностью 95% потери не превысят 28.5)
- CVaR 95%: 22.1 (средние потери в худших 5% случаев)
- Волатильность: 18.3
- Категория риска: Средний

**Сравнение**:
- Точность Маркова: 72.5%
- Точность Монте-Карло: 89.3%
- Улучшение: 23.17%
- Вывод: Метод Монте-Карло показывает заметное улучшение

**Рекомендации**:
- Использовать метод Монте-Карло для окончательных решений
- Метод Маркова подходит для быстрой предварительной оценки
- Обратите внимание на растущую вероятность высокого риска

#### Шаг 6: Экспорт и дальнейшие действия

**Просмотр истории**:
```bash
curl http://localhost:8080/api/uploads
```

**Получение отчета о качестве**:
```bash
curl http://localhost:8080/api/quality/1
```

**Удаление старых данных**:
```bash
curl -X DELETE http://localhost:8080/api/uploads/1
```

---

## Troubleshooting

### Частые ошибки

#### 1. "Отсутствуют обязательные колонки"

**Причина**: CSV файл не содержит одну из required колонок (date, category, value, status)

**Решение**: Проверьте заголовки CSV файла. Они должны быть точно: `date,category,value,status`

#### 2. "Слишком много ошибок в файле"

**Причина**: Более 100 строк не прошли валидацию

**Решение**: 
- Проверьте формат дат
- Убедитесь, что значения числовые
- Проверьте корректность категорий и статусов

#### 3. "Нет данных для анализа"

**Причина**: Все строки были отбракованы при валидации

**Решение**: Используйте пример файла [sample_data.csv](file:///Users/georgi/Downloads/method/src/main/resources/static/sample_data.csv) как шаблон

#### 4. "Анализ Маркова не найден"

**Причина**: Попытка получить результаты до запуска анализа

**Решение**: Сначала выполните `POST /api/analyze/{uploadId}`, затем запрашивайте результаты

#### 5. Файл не загружается (>10MB)

**Причина**: Превышен лимит размера файла

**Решение**: Разбейте данные на несколько файлов или увеличьте лимит в application.properties:
```properties
spring.servlet.multipart.max-file-size=50MB
spring.servlet.multipart.max-request-size=50MB
```

---

## Конфигурация

### Основные настройки

Файл: [application.properties](file:///Users/georgi/Downloads/method/src/main/resources/application.properties)

```properties
# Порт приложения
server.port=8080

# База данных H2
spring.datasource.url=jdbc:h2:mem:riskdb
spring.h2.console.enabled=true
spring.h2.console.path=/h2-console

# JPA настройки
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true

# Загрузка файлов
spring.servlet.multipart.max-file-size=10MB
spring.servlet.multipart.max-request-size=10MB

# Логирование
logging.level.com.bank.method=DEBUG
```

### Изменение параметров анализа

**Количество шагов прогноза Маркова** (по умолчанию: 10):
```java
// В AnalysisController.analyze()
@RequestParam(required = false, defaultValue = "10") Integer forecastSteps
```

**Количество симуляций Монте-Карло** (по умолчанию: 10000):
```java
// В AnalysisController.analyze()
@RequestParam(required = false, defaultValue = "10000") Integer simulationCount
```

Для изменения дефолтных значений измените `defaultValue` в контроллере.

---


## Дополнительные ресурсы

- **Пример данных**: [sample_data.csv](file:///Users/georgi/Downloads/method/src/main/resources/static/sample_data.csv)
- **Консоль БД**: http://localhost:8080/h2-console
- **Главная страница**: http://localhost:8080

---