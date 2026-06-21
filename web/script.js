/* -------------------------------------------------------------
   IPO Listing Gain Predictor - Frontend Controller (script.js)
   ------------------------------------------------------------- */

// Configuration Constant
const BASE_URL = window.location.origin;

// State management
let currentSortOrder = 'desc'; // Default: descending gains
let historicalChart = null;

// DOM Elements
const elSearchInput = document.getElementById('input-search');
const elCategoryFilter = document.getElementById('filter-category');
const elSortField = document.getElementById('select-sort');
const elSortOrderBtn = document.getElementById('btn-sort-order');
const elSortOrderIcon = document.getElementById('sort-order-icon');
const elSyncBtn = document.getElementById('btn-sync-data');
const elSyncIcon = document.getElementById('sync-icon');

// Stat Elements
const elTotalCount = document.getElementById('stat-total-count');
const elApplyCount = document.getElementById('stat-apply-count');
const elNeutralCount = document.getElementById('stat-neutral-count');
const elAvoidCount = document.getElementById('stat-avoid-count');
const elAvgGain = document.getElementById('stat-avg-gain');

// Top list & table elements
const elTopList = document.getElementById('top-ipos-list');
const elTableBody = document.getElementById('ipo-table-body');

// Correlation Elements
const elCorrGmpValue = document.getElementById('corr-gmp-value');
const elCorrGmpBar = document.getElementById('corr-gmp-bar');
const elCorrSubValue = document.getElementById('corr-sub-value');
const elCorrSubBar = document.getElementById('corr-sub-bar');

/**
 * Initialize dashboard on load
 */
document.addEventListener('DOMContentLoaded', () => {
    setupEventListeners();
    refreshAllData();
});

/**
 * Register event listeners for filters, search, and buttons
 */
function setupEventListeners() {
    // Search with debounce to prevent excessive backend API calls
    let searchTimeout = null;
    elSearchInput.addEventListener('input', () => {
        clearTimeout(searchTimeout);
        searchTimeout = setTimeout(() => {
            fetchIPOs();
        }, 300);
    });

    // Dropdowns
    elCategoryFilter.addEventListener('change', fetchIPOs);
    elSortField.addEventListener('change', fetchIPOs);

    // Toggle Sort Order
    elSortOrderBtn.addEventListener('click', () => {
        if (currentSortOrder === 'asc') {
            currentSortOrder = 'desc';
            elSortOrderIcon.textContent = '↓';
            elSortOrderBtn.setAttribute('title', 'Sorted Descending');
        } else {
            currentSortOrder = 'asc';
            elSortOrderIcon.textContent = '↑';
            elSortOrderBtn.setAttribute('title', 'Sorted Ascending');
        }
        fetchIPOs();
    });

    // Sync Live Data Button
    elSyncBtn.addEventListener('click', triggerSync);
}

/**
 * Pull all datasets from the backend server
 */
function refreshAllData() {
    fetchIPOs();
    fetchTop5Rankings();
    fetchHistoricalData();
}

/**
 * Fetch IPO list and current statistics
 */
async function fetchIPOs() {
    const searchVal = encodeURIComponent(elSearchInput.value);
    const catVal = encodeURIComponent(elCategoryFilter.value);
    const sortVal = encodeURIComponent(elSortField.value);
    
    const queryUrl = `${BASE_URL}/api/ipos?search=${searchVal}&category=${catVal}&sort=${sortVal}&order=${currentSortOrder}`;
    
    try {
        const response = await fetch(queryUrl);
        if (!response.ok) throw new Error('API server returned error');
        
        const data = await response.json();
        renderStats(data.stats);
        renderTable(data.ipos);
    } catch (err) {
        console.error('Error fetching IPOs:', err);
        elTableBody.innerHTML = `
            <tr>
                <td colspan="6" class="loading-state" style="color: #ef4444;">
                    ❌ Failed to communicate with Java backend API. Please make sure the server is running on port 8080.
                </td>
            </tr>
        `;
    }
}

/**
 * Fetch Top 5 IPOs based on PriorityQueue Heap
 */
async function fetchTop5Rankings() {
    try {
        const response = await fetch(`${BASE_URL}/api/ipos/top`);
        if (!response.ok) throw new Error('API error fetching top ranks');
        
        const topIPOs = await response.json();
        renderTopRankings(topIPOs);
    } catch (err) {
        console.error('Error fetching top IPOs:', err);
        elTopList.innerHTML = `<div class="loading-state" style="color: #ef4444;">Failed to fetch rankings</div>`;
    }
}

/**
 * Fetch historical data for comparison charts and statistics
 */
async function fetchHistoricalData() {
    try {
        const response = await fetch(`${BASE_URL}/api/ipos/historical`);
        if (!response.ok) throw new Error('API error fetching historical data');
        
        const data = await response.json();
        
        // Render Correlation metrics
        renderCorrelation(data.gmpListingCorrelation, data.subscriptionListingCorrelation);
        
        // Render Chart.js comparison
        renderChart(data.history);
    } catch (err) {
        console.error('Error fetching historical stats:', err);
    }
}

/**
 * Call the sync endpoint on backend to fetch and save live data
 */
async function triggerSync() {
    // Add loading indicator animations
    elSyncBtn.disabled = true;
    elSyncIcon.classList.add('spin');
    elSyncBtn.innerHTML = `<span id="sync-icon" class="sync-icon spin">🔄</span> Synchronizing...`;

    try {
        const response = await fetch(`${BASE_URL}/api/ipos/sync`);
        const result = await response.json();
        
        if (result.success) {
            console.log('[SYNC] Live data synced:', result.message);
            // Refresh dashboard
            refreshAllData();
        } else {
            alert('Synchronization failed: ' + result.message);
        }
    } catch (err) {
        console.error('Connection error during sync:', err);
        alert('Server connection lost. Could not execute live data synchronization.');
    } finally {
        // Reset button state
        elSyncBtn.disabled = false;
        const icon = document.getElementById('sync-icon');
        if (icon) icon.classList.remove('spin');
        elSyncBtn.innerHTML = `<span id="sync-icon" class="sync-icon">🔄</span> Sync Live Data`;
    }
}

/**
 * Render analytical KPI stats on the top dashboard cards
 */
function renderStats(stats) {
    if (!stats) return;
    elTotalCount.textContent = stats.totalCount || 0;
    elApplyCount.textContent = stats.applyCount || 0;
    elNeutralCount.textContent = stats.neutralCount || 0;
    elAvoidCount.textContent = stats.avoidCount || 0;
    elAvgGain.textContent = `${stats.averagePredictedGain || 0.0}%`;
}

/**
 * Render the main IPO predictions table
 */
function renderTable(ipos) {
    if (!ipos || ipos.length === 0) {
        elTableBody.innerHTML = `
            <tr>
                <td colspan="6" class="loading-state">🔍 No IPOs match the specified search or filter criteria.</td>
            </tr>
        `;
        return;
    }

    elTableBody.innerHTML = ipos.map(ipo => {
        // Find recommendation badge class
        let badgeClass = 'badge-gray';
        if (ipo.recommendation === 'Apply') badgeClass = 'badge-apply';
        else if (ipo.recommendation === 'Neutral') badgeClass = 'badge-neutral';
        else if (ipo.recommendation === 'Avoid') badgeClass = 'badge-avoid';

        // Add class styling based on category
        const catBadge = ipo.category === 'SME' ? 'badge-gray' : 'badge-indigo';

        return `
            <tr>
                <td><span class="ipo-table-name">${escapeHtml(ipo.ipoName)}</span></td>
                <td><span class="badge ${catBadge}">${escapeHtml(ipo.category)}</span></td>
                <td><strong>${ipo.gmpPercent.toFixed(1)}%</strong></td>
                <td>${ipo.subscriptionRate.toFixed(2)}x</td>
                <td style="color: var(--color-secondary); font-weight: 700;">${ipo.predictedGain.toFixed(1)}%</td>
                <td><span class="badge ${badgeClass}">${ipo.recommendation}</span></td>
            </tr>
        `;
    }).join('');
}

/**
 * Render Top 5 Rank Listings from Max Heap
 */
function renderTopRankings(topIPOs) {
    if (!topIPOs || topIPOs.length === 0) {
        elTopList.innerHTML = `<div class="loading-state">No rankings available. Try running sync.</div>`;
        return;
    }

    elTopList.innerHTML = topIPOs.map((ipo, idx) => {
        return `
            <li class="top-ranking-item">
                <div class="rank-details">
                    <span class="rank-badge">${idx + 1}</span>
                    <div>
                        <span class="rank-ipo-name">${escapeHtml(ipo.ipoName)}</span>
                        <span class="rank-ipo-category">${escapeHtml(ipo.category)}</span>
                    </div>
                </div>
                <div class="rank-metrics">
                    <span class="rank-gain-val">${ipo.predictedGain.toFixed(1)}% Gain</span>
                    <br/>
                    <small class="rank-gmp-label">GMP: ${ipo.gmpPercent.toFixed(1)}%</small>
                </div>
            </li>
        `;
    }).join('');
}

/**
 * Render Correlation Statistics on panels
 */
function renderCorrelation(gmpCorr, subCorr) {
    elCorrGmpValue.textContent = gmpCorr.toFixed(2);
    // Convert Pearson Correlation (-1 to +1) to percentage width for display
    const gmpPct = Math.max(0, Math.min(100, Math.round(Math.abs(gmpCorr) * 100)));
    elCorrGmpBar.style.width = `${gmpPct}%`;
    // Update color based on correlation strength
    setBarColor(elCorrGmpBar, gmpCorr);

    elCorrSubValue.textContent = subCorr.toFixed(2);
    const subPct = Math.max(0, Math.min(100, Math.round(Math.abs(subCorr) * 100)));
    elCorrSubBar.style.width = `${subPct}%`;
    setBarColor(elCorrSubBar, subCorr);
}

function setBarColor(barElement, value) {
    if (value >= 0.7) {
        barElement.style.background = 'linear-gradient(90deg, #10b981 0%, #059669 100%)'; // Strong green
    } else if (value >= 0.4) {
        barElement.style.background = 'linear-gradient(90deg, #3b82f6 0%, #1d4ed8 100%)'; // Moderate blue
    } else if (value >= 0.0) {
        barElement.style.background = 'linear-gradient(90deg, #f59e0b 0%, #d97706 100%)'; // Weak orange
    } else {
        barElement.style.background = 'linear-gradient(90deg, #ef4444 0%, #dc2626 100%)'; // Negative correlation red
    }
}

/**
 * Render comparison bar/line chart for historical dataset
 */
function renderChart(history) {
    if (!history || history.length === 0) return;

    const ctx = document.getElementById('historicalChart').getContext('2d');

    const labels = history.map(item => item.ipoName);
    const gmpData = history.map(item => item.gmpPercent);
    const subData = history.map(item => item.subscriptionRate);
    const listingGainData = history.map(item => item.actualListingGain);

    // Destroy existing chart if it exists
    if (historicalChart) {
        historicalChart.destroy();
    }

    // Chart.js styling variables matching CSS design system
    Chart.defaults.color = '#9ca3af';
    Chart.defaults.font.family = "'Inter', sans-serif";

    historicalChart = new Chart(ctx, {
        type: 'bar',
        data: {
            labels: labels,
            datasets: [
                {
                    label: 'Grey Market Premium (GMP %)',
                    data: gmpData,
                    type: 'line',
                    borderColor: '#a5b4fc', // Light Indigo
                    backgroundColor: 'rgba(165, 180, 252, 0.1)',
                    borderWidth: 2.5,
                    tension: 0.3,
                    yAxisID: 'y'
                },
                {
                    label: 'Actual Listing Gain (%)',
                    data: listingGainData,
                    backgroundColor: 'rgba(14, 165, 233, 0.55)', // Light blue bar with opacity
                    borderColor: '#0ea5e9',
                    borderWidth: 1.5,
                    borderRadius: 6,
                    yAxisID: 'y'
                }
            ]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            plugins: {
                legend: {
                    position: 'top',
                    labels: {
                        boxWidth: 16,
                        font: {
                            family: "'Outfit', sans-serif",
                            weight: '500',
                            size: 12
                        },
                        padding: 20
                    }
                },
                tooltip: {
                    backgroundColor: 'rgba(15, 23, 42, 0.9)',
                    titleColor: '#ffffff',
                    bodyColor: '#e2e8f0',
                    borderColor: 'rgba(255, 255, 255, 0.1)',
                    borderWidth: 1,
                    cornerRadius: 8,
                    padding: 12,
                    boxPadding: 4,
                    callbacks: {
                        label: function(context) {
                            return ` ${context.dataset.label}: ${context.raw.toFixed(1)}%`;
                        }
                    }
                }
            },
            scales: {
                x: {
                    grid: {
                        color: 'rgba(255, 255, 255, 0.04)'
                    },
                    ticks: {
                        font: {
                            size: 10
                        }
                    }
                },
                y: {
                    type: 'linear',
                    position: 'left',
                    grid: {
                        color: 'rgba(255, 255, 255, 0.04)'
                    },
                    ticks: {
                        callback: function(value) {
                            return value + '%';
                        }
                    }
                }
            }
        }
    });
}

/**
 * Escapes HTML characters to prevent XSS issues
 */
function escapeHtml(unsafeStr) {
    if (!unsafeStr) return '';
    return unsafeStr
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;")
        .replace(/'/g, "&#039;");
}
