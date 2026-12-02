(() => {
  'use strict';

  /* ---------- helpers ---------- */
  const money = new Intl.NumberFormat('en-IE', { style: 'currency', currency: 'EUR' });
  const compact = new Intl.NumberFormat('en-IE', { notation: 'compact', maximumFractionDigits: 1 });
  const $ = (selector, root = document) => root.querySelector(selector);

  const COLORS = {
    HOUSING: '#3B5BDB', FOOD: '#0B7A5F', TRANSPORT: '#E8A33D', SHOPPING: '#C2334C',
    HEALTH: '#7B61C9', LEISURE: '#2AA3B8', EDUCATION: '#C97B4A', OTHER_EXPENSE: '#8791A5',
    SALARY: '#0B7A5F', FREELANCE: '#2AA3B8', INVESTMENT: '#7B61C9', OTHER_INCOME: '#8791A5'
  };
  const colorOf = (key) => COLORS[key] || '#8791A5';

  const esc = (value) => String(value ?? '').replace(/[&<>"']/g,
    (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

  const pad = (n) => String(n).padStart(2, '0');
  const currentMonth = () => { const d = new Date(); return `${d.getFullYear()}-${pad(d.getMonth() + 1)}`; };
  const shiftMonth = (month, delta) => {
    const [y, m] = month.split('-').map(Number);
    const d = new Date(y, m - 1 + delta, 1);
    return `${d.getFullYear()}-${pad(d.getMonth() + 1)}`;
  };
  const monthBounds = (month) => {
    const [y, m] = month.split('-').map(Number);
    return { from: `${month}-01`, to: `${month}-${pad(new Date(y, m, 0).getDate())}` };
  };
  const monthLabel = (month) => {
    const [y, m] = month.split('-').map(Number);
    return new Date(y, m - 1, 1).toLocaleDateString('en-GB', { month: 'long', year: 'numeric' });
  };
  const shortMonth = (month) => {
    const [y, m] = month.split('-').map(Number);
    return new Date(y, m - 1, 1).toLocaleDateString('en-GB', { month: 'short' });
  };
  const shortDate = (iso) => {
    const [y, m, d] = iso.split('-').map(Number);
    return new Date(y, m - 1, d).toLocaleDateString('en-GB', { day: 'numeric', month: 'short' });
  };
  const signed = (t) => `${t.type === 'INCOME' ? '+' : '−'}${money.format(t.amount)}`;

  async function api(path, options = {}) {
    const response = await fetch(`/api${path}`, {
      headers: { 'Content-Type': 'application/json' },
      ...options
    });
    if (response.status === 204) return null;
    const data = await response.json().catch(() => null);
    if (!response.ok) {
      const error = new Error((data && data.detail) || 'Something went wrong. Please try again.');
      error.fields = (data && data.errors) || {};
      throw error;
    }
    return data;
  }

  /* ---------- state ---------- */
  const state = {
    month: currentMonth(),
    categories: [],
    rows: [],          // transactions shown in the table
    recent: [],        // latest transactions of the month (unfiltered)
    filters: { q: '', type: '', category: '' },
    editingId: null,
    deletingId: null,
    charts: {}
  };

  const el = {
    monthLabel: $('#month-label'), prev: $('#prev'), next: $('#next'), add: $('#add-btn'),
    balance: $('#balance'), income: $('#income'), expense: $('#expense'),
    rateFill: $('#rate-fill'), rateText: $('#rate-text'),
    legend: $('#cat-legend'), recent: $('#recent'),
    body: $('#tx-body'), empty: $('#empty'), summary: $('#tx-summary'),
    fq: $('#flt-q'), ftype: $('#flt-type'), fcat: $('#flt-cat'),
    dialog: $('#tx-dialog'), form: $('#tx-form'), title: $('#dlg-title'), save: $('#save'),
    mCategory: $('#m-category'), formErr: $('#form-err'),
    delDialog: $('#del-dialog'), delText: $('#del-text'),
    toast: $('#toast')
  };

  /* ---------- data loading ---------- */
  async function refresh() {
    const { from, to } = monthBounds(state.month);
    const params = new URLSearchParams({ from, to });
    const filtered = new URLSearchParams(params);
    if (state.filters.q) filtered.set('q', state.filters.q);
    if (state.filters.type) filtered.set('type', state.filters.type);
    if (state.filters.category) filtered.set('category', state.filters.category);
    const hasFilters = filtered.toString() !== params.toString();

    try {
      const [stats, all, rows] = await Promise.all([
        api(`/stats?month=${state.month}`),
        api(`/transactions?${params}`),
        hasFilters ? api(`/transactions?${filtered}`) : null
      ]);
      state.recent = all.slice(0, 5);
      state.rows = rows || all;
      state.monthTotal = all.length;
      renderHeader();
      renderStats(stats);
      renderRecent();
      renderTable();
    } catch (error) {
      toast(error.message);
    }
  }

  /* ---------- rendering ---------- */
  function renderHeader() {
    el.monthLabel.textContent = monthLabel(state.month);
    el.next.disabled = state.month >= currentMonth();
  }

  function renderStats(stats) {
    el.balance.textContent = money.format(stats.balance);
    el.income.textContent = money.format(stats.income);
    el.expense.textContent = money.format(stats.expense);

    const rate = Number(stats.savingsRate);
    el.rateFill.style.width = `${Math.max(0, Math.min(100, rate))}%`;
    el.rateFill.classList.toggle('negative', rate < 0);
    if (Number(stats.income) === 0) {
      el.rateText.textContent = 'No income recorded this month.';
    } else if (rate >= 0) {
      el.rateText.textContent = `You kept ${rate.toFixed(1)}% of your income.`;
    } else {
      el.rateText.textContent = `Spending exceeded income by ${Math.abs(rate).toFixed(1)}%.`;
    }

    renderDonut(stats.expensesByCategory, Number(stats.expense));
    renderTrend(stats.trend);
  }

  function renderDonut(items, totalExpense) {
    const data = {
      labels: items.map((i) => i.label),
      datasets: [{ data: items.map((i) => Number(i.total)), backgroundColor: items.map((i) => colorOf(i.category)), borderWidth: 2, borderColor: '#fff' }]
    };
    if (state.charts.cat) {
      state.charts.cat.data = data;
      state.charts.cat.update();
    } else {
      state.charts.cat = new Chart($('#chart-cat'), {
        type: 'doughnut',
        data,
        options: {
          cutout: '68%', maintainAspectRatio: false,
          plugins: { legend: { display: false }, tooltip: { callbacks: { label: (c) => ` ${c.label}: ${money.format(c.parsed)}` } } }
        }
      });
    }
    el.legend.innerHTML = items.length
      ? items.map((i) => {
          const pct = totalExpense > 0 ? Math.round((Number(i.total) / totalExpense) * 100) : 0;
          return `<li><span class="dot" style="background:${colorOf(i.category)}"></span>
            <span class="name">${esc(i.label)}</span>
            <span><span class="val">${money.format(i.total)}</span><span class="pct">${pct}%</span></span></li>`;
        }).join('')
      : '<li class="muted">No expenses this month.</li>';
  }

  function renderTrend(trend) {
    const data = {
      labels: trend.map((t) => shortMonth(t.month)),
      datasets: [
        { label: 'Income', data: trend.map((t) => Number(t.income)), backgroundColor: '#0B7A5F', borderRadius: 6, maxBarThickness: 22 },
        { label: 'Expenses', data: trend.map((t) => Number(t.expense)), backgroundColor: '#C2334C', borderRadius: 6, maxBarThickness: 22 }
      ]
    };
    if (state.charts.trend) {
      state.charts.trend.data = data;
      state.charts.trend.update();
      return;
    }
    state.charts.trend = new Chart($('#chart-trend'), {
      type: 'bar',
      data,
      options: {
        maintainAspectRatio: false,
        plugins: {
          legend: { position: 'bottom', labels: { usePointStyle: true, boxWidth: 8, padding: 16 } },
          tooltip: { callbacks: { label: (c) => ` ${c.dataset.label}: ${money.format(c.parsed.y)}` } }
        },
        scales: {
          x: { grid: { display: false } },
          y: { beginAtZero: true, border: { display: false }, grid: { color: '#EEF0F5' }, ticks: { callback: (v) => compact.format(v) } }
        }
      }
    });
  }

  function renderRecent() {
    el.recent.innerHTML = state.recent.length
      ? state.recent.map((t) => `
          <li>
            <span class="dot" style="background:${colorOf(t.category)}"></span>
            <div><strong>${esc(t.title)}</strong><small>${shortDate(t.date)}, ${esc(t.categoryLabel)}</small></div>
            <span class="amt ${t.type === 'INCOME' ? 'pos' : 'neg'}">${signed(t)}</span>
          </li>`).join('')
      : '<li class="muted">Nothing here yet. Add your first transaction.</li>';
  }

  const ICON_EDIT = '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 20h4L19 9l-4-4L4 16v4zM13.5 6.5l4 4"/></svg>';
  const ICON_DELETE = '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M5 7h14M10 7V4h4v3M7 7l1 13h8l1-13"/></svg>';

  function renderTable() {
    el.empty.hidden = state.rows.length > 0;
    el.body.innerHTML = state.rows.map((t) => `
      <tr>
        <td class="date">${shortDate(t.date)}</td>
        <td class="title"><strong>${esc(t.title)}</strong>${t.note ? `<small>${esc(t.note)}</small>` : ''}</td>
        <td><span class="chip"><i style="background:${colorOf(t.category)}"></i>${esc(t.categoryLabel)}</span></td>
        <td class="num amt ${t.type === 'INCOME' ? 'pos' : 'neg'}">${signed(t)}</td>
        <td class="actions">
          <button type="button" class="icon-btn" data-edit="${t.id}" aria-label="Edit ${esc(t.title)}">${ICON_EDIT}</button>
          <button type="button" class="icon-btn delete" data-delete="${t.id}" aria-label="Delete ${esc(t.title)}">${ICON_DELETE}</button>
        </td>
      </tr>`).join('');

    const filtersOn = state.filters.q || state.filters.type || state.filters.category;
    if (state.rows.length === 0) {
      el.summary.textContent = '';
    } else {
      const net = state.rows.reduce((sum, t) => sum + (t.type === 'INCOME' ? 1 : -1) * Number(t.amount), 0);
      el.summary.textContent = `${state.rows.length} ${state.rows.length === 1 ? 'transaction' : 'transactions'}${filtersOn ? ' match your filters' : ''}, net ${net < 0 ? '−' : ''}${money.format(Math.abs(net))}`;
    }
  }

  /* ---------- category selects ---------- */
  function fillCategorySelect(select, type) {
    const options = state.categories.filter((c) => !type || c.type === type);
    select.innerHTML = options.map((c) => `<option value="${c.key}">${esc(c.label)}</option>`).join('');
  }

  function fillFilterCategories() {
    const income = state.categories.filter((c) => c.type === 'INCOME');
    const expense = state.categories.filter((c) => c.type === 'EXPENSE');
    const group = (label, list) => `<optgroup label="${label}">${list.map((c) => `<option value="${c.key}">${esc(c.label)}</option>`).join('')}</optgroup>`;
    el.fcat.innerHTML = `<option value="">All categories</option>${group('Expenses', expense)}${group('Income', income)}`;
  }

  /* ---------- transaction dialog ---------- */
  function clearErrors() {
    el.form.querySelectorAll('[data-err]').forEach((p) => { p.textContent = ''; });
    el.form.querySelectorAll('[aria-invalid]').forEach((i) => i.removeAttribute('aria-invalid'));
    el.formErr.textContent = '';
  }

  function showErrors(fields) {
    Object.entries(fields).forEach(([name, message]) => {
      const p = el.form.querySelector(`[data-err="${name}"]`);
      const input = el.form.elements[name];
      if (p) p.textContent = message;
      if (input && input.setAttribute) input.setAttribute('aria-invalid', 'true');
    });
  }

  function selectedType() {
    return el.form.querySelector('input[name="type"]:checked').value;
  }

  function openForm(transaction) {
    clearErrors();
    state.editingId = transaction ? transaction.id : null;
    el.title.textContent = transaction ? 'Edit transaction' : 'Add transaction';
    el.save.textContent = transaction ? 'Save changes' : 'Add transaction';
    el.form.reset();

    const type = transaction ? transaction.type : 'EXPENSE';
    el.form.querySelector(`input[name="type"][value="${type}"]`).checked = true;
    fillCategorySelect(el.mCategory, type);

    if (transaction) {
      el.form.elements.title.value = transaction.title;
      el.form.elements.amount.value = transaction.amount;
      el.form.elements.date.value = transaction.date;
      el.form.elements.category.value = transaction.category;
      el.form.elements.note.value = transaction.note || '';
    } else {
      const { from, to } = monthBounds(state.month);
      const today = new Date();
      const todayIso = `${today.getFullYear()}-${pad(today.getMonth() + 1)}-${pad(today.getDate())}`;
      el.form.elements.date.value = todayIso >= from && todayIso <= to ? todayIso : to;
    }
    el.dialog.showModal();
    el.form.elements.title.focus();
  }

  async function submitForm(event) {
    event.preventDefault();
    clearErrors();
    const data = new FormData(el.form);
    const body = {
      title: String(data.get('title')).trim(),
      amount: data.get('amount') === '' ? null : Number(data.get('amount')),
      type: data.get('type'),
      category: data.get('category') || null,
      date: data.get('date') || null,
      note: String(data.get('note')).trim() || null
    };
    const wasEdit = state.editingId !== null;
    el.save.disabled = true;
    try {
      if (wasEdit) {
        await api(`/transactions/${state.editingId}`, { method: 'PUT', body: JSON.stringify(body) });
      } else {
        await api('/transactions', { method: 'POST', body: JSON.stringify(body) });
      }
      el.dialog.close();
      state.month = body.date.slice(0, 7);
      toast(wasEdit ? 'Changes saved' : 'Transaction added');
      await refresh();
    } catch (error) {
      if (Object.keys(error.fields).length) showErrors(error.fields);
      else el.formErr.textContent = error.message;
    } finally {
      el.save.disabled = false;
    }
  }

  /* ---------- delete dialog ---------- */
  function askDelete(id) {
    const t = state.rows.find((row) => row.id === id);
    if (!t) return;
    state.deletingId = id;
    el.delText.textContent = `${t.title}, ${signed(t)} on ${shortDate(t.date)}. This cannot be undone.`;
    el.delDialog.showModal();
  }

  async function confirmDelete() {
    try {
      await api(`/transactions/${state.deletingId}`, { method: 'DELETE' });
      el.delDialog.close();
      toast('Transaction deleted');
      await refresh();
    } catch (error) {
      el.delDialog.close();
      toast(error.message);
    }
  }

  /* ---------- toast & routing ---------- */
  let toastTimer;
  function toast(message) {
    el.toast.textContent = message;
    el.toast.classList.add('show');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => el.toast.classList.remove('show'), 2600);
  }

  function route() {
    const view = location.hash === '#transactions' ? 'transactions' : 'overview';
    $('#view-overview').hidden = view !== 'overview';
    $('#view-transactions').hidden = view !== 'transactions';
    document.querySelectorAll('.rail nav a').forEach((a) => {
      if (a.dataset.view === view) a.setAttribute('aria-current', 'page');
      else a.removeAttribute('aria-current');
    });
    if (view === 'overview') Object.values(state.charts).forEach((chart) => chart.resize());
  }

  /* ---------- events ---------- */
  el.prev.addEventListener('click', () => { state.month = shiftMonth(state.month, -1); refresh(); });
  el.next.addEventListener('click', () => { state.month = shiftMonth(state.month, 1); refresh(); });
  el.add.addEventListener('click', () => openForm(null));

  let searchTimer;
  el.fq.addEventListener('input', () => {
    clearTimeout(searchTimer);
    searchTimer = setTimeout(() => { state.filters.q = el.fq.value.trim(); refresh(); }, 250);
  });
  el.ftype.addEventListener('change', () => { state.filters.type = el.ftype.value; refresh(); });
  el.fcat.addEventListener('change', () => { state.filters.category = el.fcat.value; refresh(); });

  el.form.addEventListener('submit', submitForm);
  el.form.querySelectorAll('input[name="type"]').forEach((radio) =>
    radio.addEventListener('change', () => fillCategorySelect(el.mCategory, selectedType())));
  $('#cancel').addEventListener('click', () => el.dialog.close());

  el.body.addEventListener('click', (event) => {
    const edit = event.target.closest('[data-edit]');
    const del = event.target.closest('[data-delete]');
    if (edit) openForm(state.rows.find((t) => t.id === Number(edit.dataset.edit)));
    if (del) askDelete(Number(del.dataset.delete));
  });
  $('#del-cancel').addEventListener('click', () => el.delDialog.close());
  $('#del-confirm').addEventListener('click', confirmDelete);

  window.addEventListener('hashchange', route);

  /* ---------- boot ---------- */
  (async function init() {
    Chart.defaults.font.family = 'Manrope, system-ui, sans-serif';
    Chart.defaults.color = '#566177';
    try {
      state.categories = await api('/categories');
    } catch (error) {
      toast(error.message);
    }
    fillFilterCategories();
    route();
    await refresh();
  })();
})();
