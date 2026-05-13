// charts.js - JavaScript для отображения графиков анализа рисков

console.log('=== charts.js loaded ===');

// Get results from global variable
const results = window.analysisResults;

if (!results) {
    console.error('Results not found!');
} else {
    console.log('Results loaded:', results);
    console.log('Markov results:', results.markovResults);
    console.log('Monte Carlo results:', results.monteCarloResults);
    console.log('Comparison:', results.comparison);
}

// Store chart instances for export
const charts = {};

// Global color mapping for risk statuses
function getStatusColor(status) {
    const colorMap = {
        'критический риск': '#9c27b0',  // Фиолетовый
        'critical risk': '#9c27b0',
        'высокий риск': '#f44336',      // Красный
        'high risk': '#f44336',
        'средний риск': '#ff9800',      // Оранжево-желтый
        'medium risk': '#ff9800',
        'низкий риск': '#4caf50',       // Зеленый
        'low risk': '#4caf50'
    };
    
    const lowerStatus = status ? status.toLowerCase() : '';
    return colorMap[lowerStatus] || '#6c757d';  // Серый по умолчанию
}

// Export functions
function exportCharts(section) {
    const timestamp = new Date().toISOString().slice(0,10);
    
    if (section === 'markov') {
        downloadChart('markovPieChart', `markov_distribution_${timestamp}.png`);
        downloadChart('markovForecastChart', `markov_forecast_${timestamp}.png`);
    } else if (section === 'montecarlo') {
        downloadChart('monteCarloHistogram', `montecarlo_histogram_${timestamp}.png`);
        downloadChart('confidenceIntervalChart', `montecarlo_intervals_${timestamp}.png`);
    }
}

function downloadChart(canvasId, filename) {
    const canvas = document.getElementById(canvasId);
    if (canvas) {
        const link = document.createElement('a');
        link.download = filename;
        link.href = canvas.toDataURL('image/png', 1.0);
        link.click();
    }
}

function exportAllResults() {
    const timestamp = new Date().toISOString().slice(0,10);
    const canvasIds = [
        'markovPieChart',
        'markovForecastChart',
        'monteCarloHistogram',
        'confidenceIntervalChart',
        'accuracyComparisonChart'
    ];
    
    canvasIds.forEach((id, index) => {
        setTimeout(() => {
            downloadChart(id, `chart_${index + 1}_${timestamp}.png`);
        }, index * 300);
    });
    
    alert('Экспорт графиков начат. Проверьте папку загрузок.');
}

// Helper function to safely parse JSON data
function safeParse(data) {
    if (!data) return null;
    if (typeof data === 'string') {
        try {
            return JSON.parse(data);
        } catch (e) {
            console.error('JSON parse error:', e);
            return null;
        }
    }
    return data;
}

// Initialize charts when DOM is ready
document.addEventListener('DOMContentLoaded', function() {
    console.log('DOM ready, initializing charts...');
    initMarkovPieChart();
    initMarkovForecastChart();
    initMonteCarloHistogram();
    initConfidenceIntervalChart();
    initAccuracyComparisonChart();
});

// Markov Pie Chart - Stationary Distribution
function initMarkovPieChart() {
    try {
        const stationaryDist = safeParse(results?.markovResults?.stationaryDistribution);
        console.log('Stationary Distribution:', stationaryDist);
        
        if (stationaryDist && typeof stationaryDist === 'object' && Object.keys(stationaryDist).length > 0) {
            const pieLabels = Object.keys(stationaryDist);
            const pieData = Object.values(stationaryDist).map(v => parseFloat(v));
            
            // Use global color mapping function
            const backgroundColors = pieLabels.map(label => getStatusColor(label));
            
            charts.markovPie = new Chart(document.getElementById('markovPieChart'), {
                type: 'pie',
                data: {
                    labels: pieLabels,
                    datasets: [{
                        data: pieData,
                        backgroundColor: backgroundColors,
                        borderWidth: 2,
                        borderColor: '#fff'
                    }]
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    plugins: {
                        legend: { 
                            position: 'bottom',
                            labels: { padding: 15, font: { size: 12 } }
                        },
                        tooltip: {
                            callbacks: {
                                label: function(context) {
                                    const label = context.label || '';
                                    const value = context.parsed || 0;
                                    return `${label}: ${(value * 100).toFixed(1)}%`;
                                }
                            }
                        }
                    },
                    animation: {
                        animateRotate: true,
                        animateScale: true,
                        duration: 1000
                    }
                }
            });
            console.log('✓ Markov Pie Chart created');
        } else {
            console.error('✗ Stationary distribution is empty or null');
        }
    } catch (error) {
        console.error('✗ Error creating Markov Pie Chart:', error);
    }
}

// Markov Forecast Chart
function initMarkovForecastChart() {
    try {
        const stateProbs = safeParse(results?.markovResults?.stateProbabilities);
        console.log('State Probabilities:', stateProbs);
        
        if (stateProbs && typeof stateProbs === 'object' && Object.keys(stateProbs).length > 0) {
            const stepsForecast = results.markovResults.stepsForecast || 10;
            const forecastLabels = Array.from({length: stepsForecast + 1}, (_, i) => 'Step ' + i);
            
            const forecastDatasets = Object.entries(stateProbs).map(([state, probs]) => {
                const color = getStatusColor(state);
                
                return {
                    label: state,
                    data: probs.map(v => parseFloat(v)),
                    borderColor: color,
                    backgroundColor: color + '20',  // Add transparency for area fill
                    tension: 0.4,
                    borderWidth: 3,
                    pointRadius: 4,
                    pointHoverRadius: 6
                };
            });
            
            charts.markovForecast = new Chart(document.getElementById('markovForecastChart'), {
                type: 'line',
                data: {
                    labels: forecastLabels,
                    datasets: forecastDatasets
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    interaction: {
                        mode: 'index',
                        intersect: false
                    },
                    plugins: {
                        legend: { 
                            position: 'bottom',
                            labels: { padding: 15, font: { size: 11 } }
                        },
                        tooltip: {
                            backgroundColor: 'rgba(0, 0, 0, 0.8)',
                            titleFont: { size: 13 },
                            bodyFont: { size: 12 },
                            padding: 12,
                            cornerRadius: 8
                        }
                    },
                    scales: {
                        x: {
                            grid: { display: false },
                            title: { display: true, text: 'Шаги прогноза' }
                        },
                        y: {
                            beginAtZero: true,
                            max: 1,
                            ticks: {
                                callback: function(value) {
                                    return (value * 100).toFixed(0) + '%';
                                }
                            },
                            title: { display: true, text: 'Вероятность' }
                        }
                    },
                    animation: {
                        duration: 1500,
                        easing: 'easeInOutQuart'
                    }
                }
            });
            console.log('✓ Markov Forecast Chart created');
        } else {
            console.error('✗ State probabilities is empty or null');
        }
    } catch (error) {
        console.error('✗ Error creating Markov Forecast Chart:', error);
    }
}

// Monte Carlo Histogram
function initMonteCarloHistogram() {
    try {
        const simResults = safeParse(results?.monteCarloResults?.simulationResults);
        console.log('Simulation Results (first 10):', simResults?.slice(0, 10));
        
        if (simResults && Array.isArray(simResults) && simResults.length > 0) {
            const bins = 50;
            const min = Math.min(...simResults);
            const max = Math.max(...simResults);
            const binWidth = (max - min) / bins;
            
            const histogram = new Array(bins).fill(0);
            simResults.forEach(value => {
                const binIndex = Math.min(Math.floor((value - min) / binWidth), bins - 1);
                histogram[binIndex]++;
            });
            
            const histogramLabels = Array.from({length: bins}, (_, i) => 
                (min + i * binWidth).toFixed(2)
            );
            
            charts.monteCarloHist = new Chart(document.getElementById('monteCarloHistogram'), {
                type: 'bar',
                data: {
                    labels: histogramLabels,
                    datasets: [{
                        label: 'Частота',
                        data: histogram,
                        backgroundColor: 'rgba(156, 39, 176, 0.6)',  // Фиолетовый полупрозрачный
                        borderColor: 'rgba(156, 39, 176, 1)',        // Фиолетовый
                        borderWidth: 1
                    }]
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    plugins: {
                        legend: { display: false },
                        tooltip: {
                            backgroundColor: 'rgba(0, 0, 0, 0.8)',
                            padding: 12,
                            cornerRadius: 8,
                            callbacks: {
                                title: function(context) {
                                    return `Значение: ${context[0].label}`;
                                },
                                label: function(context) {
                                    return `Частота: ${context.parsed.y}`;
                                }
                            }
                        }
                    },
                    scales: {
                        x: { 
                            title: { display: true, text: 'Значение риска' },
                            ticks: { maxTicksLimit: 10 },
                            grid: { display: false }
                        },
                        y: { 
                            title: { display: true, text: 'Частота' },
                            beginAtZero: true
                        }
                    },
                    animation: {
                        duration: 1200,
                        easing: 'easeOutBounce'
                    }
                }
            });
            console.log('✓ Monte Carlo Histogram created');
        } else {
            console.error('✗ Simulation results is empty or null');
        }
    } catch (error) {
        console.error('✗ Error creating Monte Carlo Histogram:', error);
    }
}

// Confidence Interval Chart
function initConfidenceIntervalChart() {
    try {
        const ci = safeParse(results?.monteCarloResults?.confidenceIntervals);
        console.log('Confidence Intervals:', ci);
        
        if (ci && ci.ci90 && ci.ci95 && ci.ci99) {
            charts.confidenceInterval = new Chart(document.getElementById('confidenceIntervalChart'), {
                type: 'bar',
                data: {
                    labels: ['90%', '95%', '99%'],
                    datasets: [
                        {
                            label: 'Нижняя граница',
                            data: [ci.ci90[0], ci.ci95[0], ci.ci99[0]],
                            backgroundColor: 'rgba(76, 175, 80, 0.6)',   // Зеленый
                            borderColor: 'rgba(76, 175, 80, 1)',         // Зеленый
                            borderWidth: 2
                        },
                        {
                            label: 'Верхняя граница',
                            data: [ci.ci90[1], ci.ci95[1], ci.ci99[1]],
                            backgroundColor: 'rgba(244, 67, 54, 0.6)',   // Красный
                            borderColor: 'rgba(244, 67, 54, 1)',         // Красный
                            borderWidth: 2
                        }
                    ]
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    plugins: {
                        legend: { 
                            position: 'bottom',
                            labels: { padding: 15, font: { size: 12 } }
                        },
                        tooltip: {
                            backgroundColor: 'rgba(0, 0, 0, 0.8)',
                            padding: 12,
                            cornerRadius: 8,
                            callbacks: {
                                label: function(context) {
                                    return `${context.dataset.label}: ${context.parsed.y.toFixed(2)}`;
                                }
                            }
                        }
                    },
                    scales: {
                        y: {
                            beginAtZero: false,
                            title: { display: true, text: 'Значение' }
                        }
                    },
                    animation: {
                        duration: 1000
                    }
                }
            });
            console.log('✓ Confidence Interval Chart created');
        } else {
            console.error('✗ Confidence intervals is empty or null');
        }
    } catch (error) {
        console.error('✗ Error creating Confidence Interval Chart:', error);
    }
}

// Accuracy Comparison Chart
function initAccuracyComparisonChart() {
    try {
        const comparison = results?.comparison;
        console.log('Comparison:', comparison);
        
        if (comparison) {
            charts.accuracyComparison = new Chart(document.getElementById('accuracyComparisonChart'), {
                type: 'bar',
                data: {
                    labels: ['Точность (%)', 'RMSE', 'MAE'],
                    datasets: [
                        {
                            label: 'Цепи Маркова',
                            data: [
                                comparison.markovAccuracy,
                                comparison.markovRMSE,
                                comparison.markovMAE
                            ],
                            backgroundColor: 'rgba(156, 39, 176, 0.7)',  // Фиолетовый
                            borderColor: 'rgba(156, 39, 176, 1)',
                            borderWidth: 2
                        },
                        {
                            label: 'Монте-Карло',
                            data: [
                                comparison.monteCarloAccuracy,
                                comparison.monteCarloRMSE,
                                comparison.monteCarloMAE
                            ],
                            backgroundColor: 'rgba(76, 175, 80, 0.7)',  // Зеленый
                            borderColor: 'rgba(76, 175, 80, 1)',
                            borderWidth: 2
                        }
                    ]
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    plugins: {
                        legend: { 
                            position: 'bottom',
                            labels: { padding: 15, font: { size: 13 } }
                        },
                        tooltip: {
                            backgroundColor: 'rgba(0, 0, 0, 0.8)',
                            titleFont: { size: 14 },
                            bodyFont: { size: 13 },
                            padding: 12,
                            cornerRadius: 8,
                            callbacks: {
                                label: function(context) {
                                    return `${context.dataset.label}: ${context.parsed.y.toFixed(2)}`;
                                }
                            }
                        }
                    },
                    scales: {
                        x: {
                            grid: { display: false }
                        },
                        y: {
                            beginAtZero: true,
                            title: { display: true, text: 'Значение метрики' }
                        }
                    },
                    animation: {
                        duration: 1500,
                        easing: 'easeInOutCubic'
                    }
                }
            });
            console.log('✓ Accuracy Comparison Chart created');
        } else {
            console.error('✗ Comparison data is empty or null');
        }
    } catch (error) {
        console.error('✗ Error creating Accuracy Comparison Chart:', error);
    }
}

console.log('=== charts.js initialization complete ===');
