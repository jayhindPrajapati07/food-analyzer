'use strict';

const $ = (id) => document.getElementById(id);
const esc = (s) => String(s ?? '').replace(/[&<>"']/g, (c) =>
  ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const round = (v, d = 0) => { const k = 10 ** d; return Math.round((v || 0) * k) / k; };

const NUTRIENTS = ['calories', 'proteinG', 'carbsG', 'fatG', 'fiberG', 'sugarG', 'sodiumMg'];
const MEAL_LABEL = { BREAKFAST: 'Breakfast', LUNCH: 'Lunch', DINNER: 'Dinner', SNACK: 'Snack' };

const state = {
  date: isoDate(new Date()),
  preview: null,      // analysis being reviewed: {mealName, source, confidence, description, items, base}
  editingId: null,    // meal id when editing an existing meal
};

function isoDate(d) {
  const z = new Date(d.getTime() - d.getTimezoneOffset() * 60000);
  return z.toISOString().slice(0, 10);
}

async function api(path, options = {}) {
  const res = await fetch(path, options);
  if (res.status === 204) return null;
  const body = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(body.detail || body.message || `Request failed (${res.status})`);
  return body;
}

function showError(msg) {
  const el = $('error');
  el.textContent = msg || '';
  el.hidden = !msg;
}

// ---------- dashboard ----------

async function loadDay() {
  const today = isoDate(new Date());
  const d = new Date(state.date + 'T00:00:00');
  $('dateLabel').textContent = state.date === today ? 'Today'
    : d.toLocaleDateString(undefined, { weekday: 'short', month: 'short', day: 'numeric' });
  $('nextDay').disabled = state.date >= today;

  const [day, week] = await Promise.all([
    api(`/api/summary/daily?date=${state.date}`),
    api(`/api/summary/weekly?end=${state.date}`),
  ]);
  renderEnergy(day);
  renderMacros(day);
  renderScore(day);
  renderMeals(day.meals);
  renderWeek(week);
}

function renderEnergy(day) {
  const consumed = day.consumed.calories, target = day.targets.calories;
  const pct = Math.min(consumed / target, 1);
  const ring = $('calRing');
  ring.style.strokeDashoffset = 326.7 * (1 - pct);
  ring.classList.toggle('over', consumed > target * 1.05);
  $('calConsumed').textContent = round(consumed);
  $('calTarget').textContent = target;
  const rem = target - consumed;
  $('calRemaining').textContent = rem >= 0 ? `${round(rem)} kcal left` : `${round(-rem)} kcal over`;
}

function renderMacros(day) {
  const c = day.consumed, t = day.targets;
  const rows = [
    ['Protein', c.proteinG, t.proteinG, 'g', 'var(--protein)'],
    ['Carbs', c.carbsG, t.carbsG, 'g', 'var(--carbs)'],
    ['Fat', c.fatG, t.fatG, 'g', 'var(--fat)'],
    ['Fibre', c.fiberG, t.fiberG, 'g', 'var(--fiber)'],
    ['Sugar (limit)', c.sugarG, t.sugarG, 'g', 'var(--muted)'],
    ['Sodium (limit)', c.sodiumMg, t.sodiumMg, 'mg', 'var(--muted)'],
  ];
  $('macroBars').innerHTML = rows.map(([name, v, goal, unit, color]) => {
    const pct = Math.min(100, goal ? (v / goal) * 100 : 0);
    const over = name.includes('limit') && v > goal;
    return `<div class="macro">
      <div class="macro-head"><span>${name}</span><span class="muted">${round(v)} / ${goal} ${unit}</span></div>
      <div class="meter"><div style="width:${pct}%;background:${over ? 'var(--danger)' : color}"></div></div>
    </div>`;
  }).join('');
  const s = day.macroSplit;
  $('macroSplit').textContent = c.calories > 0
    ? `Calories from protein ${s.proteinPct}% · carbs ${s.carbsPct}% · fat ${s.fatPct}%` : '';
}

function renderScore(day) {
  $('dayScore').textContent = day.foodScore ?? '–';
  $('dayGrade').textContent = day.foodGrade ?? '';
  $('dayInsights').innerHTML = day.insights.map((i) => `<li>${esc(i)}</li>`).join('');
}

function renderMeals(meals) {
  if (!meals.length) {
    $('meals').innerHTML = '<div class="empty">No meals logged for this day.</div>';
    return;
  }
  $('meals').innerHTML = meals.map((m) => {
    const time = m.loggedAt.slice(11, 16);
    const t = m.totals;
    return `<div class="meal" data-id="${m.id}">
      <div class="meal-head">
        <div>
          <div class="meal-title">${esc(m.mealName || MEAL_LABEL[m.mealType])}</div>
          <div class="muted small">${MEAL_LABEL[m.mealType]} · ${time} · ${esc(m.source)}</div>
        </div>
        <div style="text-align:right">
          <div><strong>${round(t.calories)}</strong> kcal</div>
          <span class="pill">${m.score} · ${esc(m.grade)}</span>
        </div>
      </div>
      <div class="meal-macros">
        <span><i class="dot" style="background:var(--protein)"></i>P ${round(t.proteinG)}g</span>
        <span><i class="dot" style="background:var(--carbs)"></i>C ${round(t.carbsG)}g</span>
        <span><i class="dot" style="background:var(--fat)"></i>F ${round(t.fatG)}g</span>
        <span><i class="dot" style="background:var(--fiber)"></i>Fibre ${round(t.fiberG)}g</span>
      </div>
      <details><summary>${m.items.length} item${m.items.length === 1 ? '' : 's'}</summary>
        <ul>${m.items.map((i) => `<li>${esc(i.name)} – ${esc(i.portion || '')} (${round(i.grams)} g, ${round(i.calories)} kcal)</li>`).join('')}</ul>
        ${m.insights.length ? `<ul class="insights">${m.insights.map((i) => `<li>${esc(i)}</li>`).join('')}</ul>` : ''}
      </details>
      <div class="actions">
        <button class="ghost" data-action="edit">Edit</button>
        <button class="ghost" data-action="delete">Delete</button>
      </div>
    </div>`;
  }).join('');
  state.meals = meals;
}

function renderWeek(week) {
  const max = Math.max(week.targets.calories * 1.2, ...week.days.map((d) => d.totals.calories));
  const targetPct = (week.targets.calories / max) * 100;
  $('weekChart').innerHTML = `<div class="target-line" style="bottom:calc(${targetPct}% * 0.82 + 22px)"></div>` +
    week.days.map((d) => {
      const h = (d.totals.calories / max) * 82;
      const label = new Date(d.date + 'T00:00:00').toLocaleDateString(undefined, { weekday: 'short' });
      const over = d.totals.calories > week.targets.calories * 1.05;
      return `<div class="day-col" title="${d.date}: ${round(d.totals.calories)} kcal, score ${d.foodScore ?? '–'}">
        <div class="day-bar ${over ? 'over' : ''}" style="height:${h}%">${d.mealCount ? `<span>${round(d.totals.calories)}</span>` : ''}</div>
        <div class="day-label">${label}</div>
      </div>`;
    }).join('');
  const a = week.dailyAverage;
  $('weekStats').textContent = week.daysLogged
    ? `Average on ${week.daysLogged} logged day(s): ${round(a.calories)} kcal · protein ${round(a.proteinG)} g · ` +
      `fibre ${round(a.fiberG)} g · food quality ${week.averageScore ?? '–'}. Dashed line = calorie target.`
    : 'No meals logged in the last 7 days.';
}

// ---------- analysis & preview ----------

$('photo').addEventListener('change', () => {
  const file = $('photo').files[0];
  const img = $('photoPreview');
  if (!file) { img.hidden = true; $('photoLabel').textContent = 'Add a photo'; return; }
  img.src = URL.createObjectURL(file);
  img.hidden = false;
  $('photoLabel').textContent = file.name;
});

$('analyzeForm').addEventListener('submit', async (e) => {
  e.preventDefault();
  showError('');
  const description = $('description').value.trim();
  const file = $('photo').files[0];
  if (!description && !file) { showError('Describe the meal or add a photo.'); return; }
  const fd = new FormData();
  if (description) fd.append('description', description);
  if (file) fd.append('image', file);
  const btn = $('analyzeBtn');
  btn.disabled = true;
  btn.textContent = 'Analyzing…';
  try {
    const a = await api('/api/analyze', { method: 'POST', body: fd });
    if (!a.items.length) throw new Error(a.notes || 'No foods recognised. Try being more specific.');
    state.editingId = null;
    openPreview({ ...a, description });
  } catch (err) {
    showError(err.message);
  } finally {
    btn.disabled = false;
    btn.textContent = 'Analyze';
  }
});

function openPreview(a) {
  state.preview = {
    mealName: a.mealName,
    source: a.source,
    confidence: a.confidence,
    description: a.description,
    items: a.items.map((i) => ({ ...i })),
    base: a.items.map((i) => ({ ...i })),
  };
  $('previewName').value = a.mealName || '';
  const meta = [a.source === 'AI' ? 'AI estimate' : a.source === 'DATABASE' ? 'Food database estimate' : a.source];
  if (a.confidence) meta.push(`confidence ${a.confidence.toLowerCase()}`);
  $('previewMeta').textContent = meta.join(' · ');
  $('previewNotes').textContent = a.notes || '';
  $('saveMeal').textContent = state.editingId ? 'Save changes' : 'Log meal';
  $('preview').hidden = false;
  renderPreview();
  $('preview').scrollIntoView({ behavior: 'smooth', block: 'nearest' });
}

function renderPreview() {
  const p = state.preview;
  $('previewItems').innerHTML = p.items.map((i, idx) => `<tr>
      <td class="item-name">${esc(i.name)}<small>${esc(i.portion || '')}</small></td>
      <td><input type="number" min="0" step="1" value="${round(i.grams)}" data-idx="${idx}"></td>
      <td>${round(i.calories)}</td><td>${round(i.proteinG, 1)}</td>
      <td>${round(i.carbsG, 1)}</td><td>${round(i.fatG, 1)}</td>
      <td><button class="x" data-remove="${idx}" title="Remove">✕</button></td>
    </tr>`).join('');
  const t = totals(p.items);
  $('previewTotals').innerHTML = `<td>Total</td><td>${round(t.grams)}</td><td>${round(t.calories)}</td>
    <td>${round(t.proteinG, 1)}</td><td>${round(t.carbsG, 1)}</td><td>${round(t.fatG, 1)}</td><td></td>`;
  $('previewScore').textContent = '…';
  scorePreview();
}

function totals(items) {
  const t = { grams: 0 };
  NUTRIENTS.forEach((k) => { t[k] = 0; });
  items.forEach((i) => { t.grams += i.grams; NUTRIENTS.forEach((k) => { t[k] += i[k]; }); });
  return t;
}

// Scores always come from the server so the preview matches what gets logged.
let scoreSeq = 0;
async function scorePreview() {
  const seq = ++scoreSeq;
  try {
    const r = await api('/api/score', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(state.preview.items),
    });
    if (seq !== scoreSeq || !state.preview) return;
    $('previewScore').textContent = `${r.score} · ${r.grade}`;
    $('previewInsights').innerHTML = r.insights.map((i) => `<li>${esc(i)}</li>`).join('');
  } catch (err) {
    if (seq === scoreSeq) $('previewScore').textContent = '–';
  }
}

$('previewItems').addEventListener('change', (e) => {
  const idx = e.target.dataset.idx;
  if (idx === undefined) return;
  const base = state.preview.base[idx];
  const grams = Math.max(0, Number(e.target.value) || 0);
  const factor = base.grams > 0 ? grams / base.grams : 0;
  const item = { ...base, grams };
  NUTRIENTS.forEach((k) => { item[k] = round(base[k] * factor, 1); });
  if (grams !== base.grams) item.portion = `${grams} g`;
  state.preview.items[idx] = item;
  renderPreview();
});

$('previewItems').addEventListener('click', (e) => {
  const idx = e.target.dataset.remove;
  if (idx === undefined) return;
  state.preview.items.splice(idx, 1);
  state.preview.base.splice(idx, 1);
  renderPreview();
});

$('cancelPreview').addEventListener('click', closePreview);

function closePreview() {
  state.preview = null;
  state.editingId = null;
  $('preview').hidden = true;
}

$('saveMeal').addEventListener('click', async () => {
  const p = state.preview;
  if (!p || !p.items.length) { showError('Add at least one item.'); return; }
  const time = $('mealTime').value || new Date().toTimeString().slice(0, 5);
  const body = {
    mealType: $('mealType').value,
    loggedAt: `${state.date}T${time}:00`,
    mealName: $('previewName').value.trim() || null,
    description: p.description || null,
    source: p.source,
    confidence: p.confidence,
    items: p.items,
  };
  const btn = $('saveMeal');
  btn.disabled = true;
  try {
    const path = state.editingId ? `/api/meals/${state.editingId}` : '/api/meals';
    await api(path, {
      method: state.editingId ? 'PUT' : 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(body),
    });
    closePreview();
    $('description').value = '';
    $('photo').value = '';
    $('photo').dispatchEvent(new Event('change'));
    showError('');
    await loadDay();
  } catch (err) {
    showError(err.message);
  } finally {
    btn.disabled = false;
  }
});

$('meals').addEventListener('click', async (e) => {
  const action = e.target.dataset.action;
  if (!action) return;
  const id = Number(e.target.closest('.meal').dataset.id);
  const meal = state.meals.find((m) => m.id === id);
  if (action === 'delete') {
    if (!confirm(`Delete "${meal.mealName || MEAL_LABEL[meal.mealType]}"?`)) return;
    await api(`/api/meals/${id}`, { method: 'DELETE' });
    await loadDay();
  } else if (action === 'edit') {
    state.editingId = id;
    $('mealType').value = meal.mealType;
    $('mealTime').value = meal.loggedAt.slice(11, 16);
    openPreview({ ...meal, notes: 'Editing a logged meal. Change grams or remove items, then save.' });
  }
});

// ---------- date nav & profile ----------

function shiftDay(delta) {
  const d = new Date(state.date + 'T00:00:00');
  d.setDate(d.getDate() + delta);
  state.date = isoDate(d);
  loadDay().catch((err) => showError(err.message));
}
$('prevDay').addEventListener('click', () => shiftDay(-1));
$('nextDay').addEventListener('click', () => shiftDay(1));

$('profileBtn').addEventListener('click', async () => {
  const { profile, targets } = await api('/api/profile');
  const form = $('profileForm');
  ['age', 'sex', 'heightCm', 'weightKg', 'activityLevel', 'goal'].forEach((k) => { form.elements[k].value = profile[k]; });
  showTargets(targets);
  $('profileDialog').showModal();
});

function showTargets(t) {
  $('targetsInfo').textContent = `BMR ${t.bmr} kcal · TDEE ${t.tdee} kcal → target ${t.calories} kcal, ` +
    `protein ${t.proteinG} g, carbs ${t.carbsG} g, fat ${t.fatG} g, fibre ${t.fiberG} g.`;
}

$('profileForm').addEventListener('submit', async (e) => {
  if (e.submitter?.value !== 'save') return;
  e.preventDefault();
  const f = e.target.elements;
  try {
    const { targets } = await api('/api/profile', {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        age: Number(f.age.value), sex: f.sex.value, heightCm: Number(f.heightCm.value),
        weightKg: Number(f.weightKg.value), activityLevel: f.activityLevel.value, goal: f.goal.value,
      }),
    });
    showTargets(targets);
    $('profileDialog').close();
    await loadDay();
  } catch (err) {
    $('targetsInfo').textContent = err.message;
  }
});

// ---------- init ----------

function defaultMealType() {
  const h = new Date().getHours();
  return h < 11 ? 'BREAKFAST' : h < 16 ? 'LUNCH' : h < 18 ? 'SNACK' : 'DINNER';
}

(async function init() {
  $('mealType').value = defaultMealType();
  $('mealTime').value = new Date().toTimeString().slice(0, 5);
  try {
    const s = await api('/api/status');
    $('aiStatus').textContent = s.aiEnabled
      ? `AI analysis on (${s.aiModel}) - photos and free-text supported.`
      : `AI off - text is matched against ${s.localFoods} built-in foods. Set GEMINI_API_KEY to enable photo analysis.`;
    await loadDay();
  } catch (err) {
    showError(err.message);
  }
})();
