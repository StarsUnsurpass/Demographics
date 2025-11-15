const logArea = document.querySelector('#logArea');
const totalLabel = document.querySelector('#totalPopulation');
const statsArea = document.querySelector('#statsArea');
const queryResultBody = document.querySelector('#queryResult');
const queryForm = document.querySelector('#queryForm');
const manualForm = document.querySelector('#manualForm');

const dictSelects = {
    manualEthnicity: 'ethnicities',
    manualMarital: 'maritals',
    manualEducation: 'educations',
    manualHouseholdProvince: 'provinces',
    manualResidenceProvince: 'provinces',
    manualHouseholdType: 'householdTypes'
};

function appendLog(message) {
    const line = `[${new Date().toLocaleTimeString()}] ${message}\n`;
    logArea.textContent = (logArea.textContent ?? '') + line;
    logArea.scrollTop = logArea.scrollHeight;
}

async function requestJson(url, options = {}) {
    const fetchOptions = { ...options, headers: { ...(options.headers || {}) } };
    if (fetchOptions.body && !fetchOptions.headers['Content-Type']) {
        fetchOptions.headers['Content-Type'] = 'application/json';
    }
    const response = await fetch(url, fetchOptions);
    if (!response.ok) {
        const text = await response.text();
        throw new Error(text || response.statusText);
    }
    if (response.status === 204) {
        return null;
    }
    return response.json();
}

async function loadDictionaries() {
    const dicts = await requestJson('/api/dictionaries');
    const queryProvince = document.querySelector('#queryProvince');
    dicts.provinces.forEach(p => {
        queryProvince.insertAdjacentHTML('beforeend', `<option value="${p.name}">${p.name}</option>`);
    });

    Object.entries(dictSelects).forEach(([elementId, dictKey]) => {
        const select = document.getElementById(elementId);
        select.innerHTML = '';
        if (select.id === 'manualResidenceProvince') {
            select.insertAdjacentHTML('beforeend', `<option value="">-- 未选择 --</option>`);
        }
        dicts[dictKey].forEach(item => {
            select.insertAdjacentHTML('beforeend', `<option value="${item.id}">${item.name}</option>`);
        });
    });
    appendLog('字典数据加载完成');
}

async function refreshTotal() {
    const data = await requestJson('/api/total');
    totalLabel.textContent = data.total.toLocaleString();
    appendLog('已刷新总人口数量');
}

function renderQueryResult(list) {
    if (!list.length) {
        queryResultBody.innerHTML = `<tr><td colspan="10" style="text-align:center;">暂无符合条件的数据</td></tr>`;
        return;
    }
    queryResultBody.innerHTML = list.map(item => `
        <tr>
            <td>${item.id ?? '-'}</td>
            <td>${item.idCard ?? '-'}</td>
            <td>${item.name ?? '-'}</td>
            <td>${item.gender ?? '-'}</td>
            <td>${item.age ?? '-'}</td>
            <td>${item.ethnicityName ?? '-'}</td>
            <td>${item.educationLevel ?? '-'}</td>
            <td>${item.householdProvinceName ?? '-'}</td>
            <td>${item.collectorId ?? '-'}</td>
            <td>${item.dataSource ?? '-'}</td>
        </tr>
    `).join('');
}

async function executeQuery() {
    const params = new URLSearchParams(new FormData(queryForm));
    const data = await requestJson(`/api/population?${params.toString()}`);
    renderQueryResult(data);
    appendLog(`查询完成，共返回 ${data.length} 条记录`);
}

async function submitManual() {
    const formData = new FormData(manualForm);
    const formBody = new URLSearchParams(formData).toString();
    await requestJson('/api/population', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/x-www-form-urlencoded'
        },
        body: formBody
    });
    appendLog(`手工录入成功: ${formData.get('idCard')}`);
    manualForm.reset();
    manualForm.querySelector('input[name="dataSource"]').value = 'WEB_PORTAL';
}

async function loadBasicStats() {
    const stats = await requestJson('/api/statistics/basic');
    statsArea.textContent = [
        `总人口：${stats.total ?? 0}`,
        `男性：${stats.male ?? 0}`,
        `女性：${stats.female ?? 0}`,
        `性别比(男/女)：${stats.sexRatio ?? 0}`,
        `平均年龄：${stats.avgAge ?? 0}`
    ].join('\n');
    appendLog('基础统计数据加载完成');
}

document.querySelector('#refreshTotal').addEventListener('click', () => {
    refreshTotal().catch(err => appendLog(`刷新失败：${err.message}`));
});

document.querySelector('#loadStats').addEventListener('click', () => {
    loadBasicStats().catch(err => appendLog(`统计加载失败：${err.message}`));
});

document.querySelector('#executeQuery').addEventListener('click', () => {
    executeQuery().catch(err => appendLog(`查询失败：${err.message}`));
});

document.querySelector('#submitManual').addEventListener('click', () => {
    submitManual()
        .then(refreshTotal)
        .catch(err => appendLog(`录入失败：${err.message}`));
});

document.querySelector('#clearLog').addEventListener('click', () => {
    logArea.textContent = '';
});

manualForm.querySelector('input[name="birthDate"]').value = new Date().toISOString().slice(0, 10);

Promise.all([
    loadDictionaries(),
    refreshTotal()
]).catch(err => appendLog(`初始化失败：${err.message}`));
