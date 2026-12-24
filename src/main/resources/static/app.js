const $app = document.getElementById('app');
const $nav = document.getElementById('nav');
const $userBox = document.getElementById('userBox');

const state = {
  token: localStorage.getItem('token') || '',
  user: JSON.parse(localStorage.getItem('user') || 'null')
};

let pendingEvidences = [];

const STATUS = {
  DRAFT: '草稿', SUBMITTED: '已提交', UNDER_REVIEW: '审核中', APPROVED: '已通过',
  REJECTED: '已驳回', WITHDRAWN: '已撤回', PENDING: '待发布', PUBLISHED: '已发布', BROKEN: '已被打破'
};
const STATUS_CLASS = {
  SUBMITTED: 's-submitted', UNDER_REVIEW: 's-review', APPROVED: 's-approved',
  REJECTED: 's-rejected', WITHDRAWN: 's-withdrawn', PUBLISHED: 's-published',
  BROKEN: 's-broken', PENDING: 's-pending', DRAFT: 's-draft'
};

function esc(s) {
  return String(s == null ? '' : s).replace(/[&<>"']/g, function (c) {
    return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c];
  });
}

function toast(msg) {
  const t = document.createElement('div');
  t.className = 'toast';
  t.textContent = msg;
  document.body.appendChild(t);
  setTimeout(function () { t.remove(); }, 2600);
}

async function api(path, options) {
  options = options || {};
  const opts = { method: options.method || 'GET', headers: {} };
  if (state.token) opts.headers['Authorization'] = 'Bearer ' + state.token;
  if (options.body instanceof FormData) {
    opts.body = options.body;
  } else if (options.body !== undefined) {
    opts.headers['Content-Type'] = 'application/json';
    opts.body = JSON.stringify(options.body);
  }
  const res = await fetch(path, opts);
  let data = null;
  try { data = await res.json(); } catch (e) { data = null; }
  if (res.status === 401) { doLogout(); throw new Error('未登录或登录已失效'); }
  if (!res.ok) { throw new Error((data && data.message) || ('HTTP ' + res.status)); }
  if (data && data.code !== undefined && data.code !== 200) {
    throw new Error(data.message || '操作失败');
  }
  return data ? data.data : null;
}

function currentSeg() {
  const h = location.hash || '#/records';
  const path = h.slice(1).split('?')[0];
  return path.split('/').filter(Boolean);
}
function query(key) {
  const h = location.hash || '';
  const qs = h.split('?')[1];
  if (!qs) return null;
  return new URLSearchParams(qs).get(key);
}
function navigate(h) { location.hash = h; }
function goRecord(id) { navigate('#/record/' + id); }
function goSubmit(recordId) { navigate(recordId ? '#/submit?recordId=' + recordId : '#/submit'); }
function roleText(r) {
  return r === 'CHALLENGER' ? '挑战者' : (r === 'ADJUDICATOR' ? '审核员' : '管理员');
}

function doLogout() {
  state.token = ''; state.user = null;
  localStorage.removeItem('token'); localStorage.removeItem('user');
  navigate('#/login');
}

function renderNav() {
  const role = state.user ? state.user.role : null;
  const seg = currentSeg()[0] || '';
  const links = [];
  if (state.token) {
    links.push(['#/records', '纪录大厅'], ['#/ranking', '排行榜']);
    if (role === 'CHALLENGER') links.push(['#/submit', '发起挑战'], ['#/my', '我的申请']);
    if (role === 'ADJUDICATOR') links.push(['#/pending', '待审核']);
    if (role === 'ADMIN') links.push(['#/dashboard', '数据概览'], ['#/categories', '分类管理'], ['#/users', '用户管理'], ['#/add-record', '新增纪录']);
    links.push(['#/notifications', '我的通知']);
  }
  $nav.innerHTML = links.map(function (l) {
    const active = seg === l[0].slice(2).split('/')[0] ? ' active' : '';
    return '<a href="' + l[0] + '" class="' + active + '">' + l[1] + '</a>';
  }).join('');
  if (state.user) {
    $userBox.innerHTML = '<span>' + esc(state.user.username) + '</span><span class="role">' +
      esc(roleText(state.user.role)) + '</span><button class="btn" onclick="App.logout()">退出</button>';
  } else {
    $userBox.innerHTML = '';
  }
}

function guard(role, fn) {
  if (state.user && state.user.role === role) { fn(); }
  else { $app.innerHTML = '<p class="empty">无权限访问该页面</p>'; }
}

function render() {
  renderNav();
  if (!state.token) { renderLogin(); return; }
  const seg = currentSeg();
  switch (seg[0]) {
    case 'records': renderRecords(); break;
    case 'record': renderRecordDetail(seg[1]); break;
    case 'ranking': renderRanking(); break;
    case 'submit': renderSubmit(query('recordId')); break;
    case 'my': guard('CHALLENGER', renderMy); break;
    case 'pending': guard('ADJUDICATOR', renderPending); break;
    case 'categories': guard('ADMIN', renderCategories); break;
    case 'users': guard('ADMIN', renderUsers); break;
    case 'dashboard': guard('ADMIN', renderDashboard); break;
    case 'add-record': guard('ADMIN', renderAddRecord); break;
    case 'notifications': renderNotifications(); break;
    default: navigate('#/records');
  }
}

function renderLogin() {
  $app.innerHTML = '<div class="auth"><div class="auth-box card">' +
    '<h1>🏆 世界纪录管理系统</h1><div id="authForm"></div></div></div>';
  showLoginForm();
}
function showLoginForm() {
  document.getElementById('authForm').innerHTML =
    '<form onsubmit="return App.loginSubmit(event)">' +
    '<h2>登录</h2>' +
    '<label>用户名</label><input name="username" required>' +
    '<label>密码</label><input name="password" type="password" required>' +
    '<button class="btn primary" type="submit">登录</button>' +
    '<p class="muted">没有账号？<a href="javascript:App.showRegisterForm()">去注册</a></p></form>';
}
function showRegisterForm() {
  document.getElementById('authForm').innerHTML =
    '<form onsubmit="return App.registerSubmit(event)">' +
    '<h2>注册</h2>' +
    '<label>用户名</label><input name="username" required>' +
    '<label>密码</label><input name="password" type="password" minlength="8" required>' +
    '<label>真实姓名</label><input name="realName">' +
    '<label>邮箱</label><input name="email">' +
    '<label>手机号</label><input name="phone">' +
    '<button class="btn primary" type="submit">注册</button>' +
    '<p class="muted">已有账号？<a href="javascript:App.showLoginForm()">去登录</a></p></form>';
}

async function renderRecords() {
  $app.innerHTML = '<h1>纪录大厅</h1>' +
    '<div class="toolbar"><input id="kw" placeholder="搜索纪录名称 / 保持者">' +
    '<select id="cat"><option value="">全部分类</option></select>' +
    '<button class="btn primary" onclick="App.searchRecords()">搜索</button></div>' +
    '<div id="list" class="grid"></div>';
  try {
    const cats = await api('/api/categories');
    const sel = document.getElementById('cat');
    sel.innerHTML = '<option value="">全部分类</option>' + cats.map(function (c) {
      return '<option value="' + c.id + '">' + esc(c.name) + '</option>';
    }).join('');
  } catch (e) { }
  await searchRecords();
}
async function searchRecords() {
  try {
    const kw = document.getElementById('kw').value || '';
    const cat = document.getElementById('cat').value || '';
    const qs = 'keyword=' + encodeURIComponent(kw) + (cat ? '&categoryId=' + cat : '');
    const records = await api('/api/records?' + qs);
    document.getElementById('list').innerHTML = records.length
      ? records.map(recordCard).join('')
      : '<p class="empty">暂无纪录</p>';
  } catch (e) { toast(e.message); }
}
function recordCard(r) {
  return '<div class="card" onclick="App.goRecord(' + r.id + ')">' +
    '<h3>' + esc(r.title) + '</h3>' +
    '<div class="value">' + esc(r.recordValue) + (r.unit ? esc(r.unit) : '') + '</div>' +
    '<div class="meta">保持者：' + esc(r.holderName || '未知') + ' · ' + esc(r.achievedDate || '') + '</div></div>';
}

async function renderRecordDetail(id) {
  $app.innerHTML = '<p class="empty">加载中...</p>';
  try {
    const r = await api('/api/records/' + id);
    $app.innerHTML = '<div class="card"><h1>' + esc(r.title) + '</h1>' +
      '<div class="value big">' + esc(r.recordValue) + (r.unit ? esc(r.unit) : '') + '</div>' +
      '<p>保持者：' + esc(r.holderName || '未知') + '</p>' +
      '<p>达成日期：' + esc(r.achievedDate || '') + '</p>' +
      '<p>发布时间：' + esc(r.publishTime || '') + '</p>' +
      '<p><span class="badge ' + (STATUS_CLASS[r.status] || '') + '">' + (STATUS[r.status] || r.status) + '</span></p>' +
      '<div class="row">' +
      (state.user && state.user.role === 'CHALLENGER' ? '<button class="btn primary" onclick="App.goSubmit(' + r.id + ')">挑战此纪录</button>' : '') +
      '<button class="btn" onclick="history.back()">返回</button></div></div>';
  } catch (e) { $app.innerHTML = '<p class="empty">' + esc(e.message) + '</p>'; }
}

async function renderRanking() {
  $app.innerHTML = '<h1>排行榜</h1><div id="list"></div>';
  try {
    const list = await api('/api/records/ranking');
    document.getElementById('list').innerHTML = list.length
      ? list.map(function (r, i) {
          return '<div class="card row" onclick="App.goRecord(' + r.id + ')">' +
            '<div><strong>#' + (i + 1) + ' ' + esc(r.title) + '</strong></div>' +
            '<div class="value" style="font-size:20px;margin:0">' + esc(r.recordValue) + (r.unit ? esc(r.unit) : '') + '</div></div>';
        }).join('')
      : '<p class="empty">暂无纪录</p>';
  } catch (e) { toast(e.message); }
}
async function renderSubmit(recordId) {
  pendingEvidences = [];
  $app.innerHTML = '<h1>发起挑战</h1><div class="card"><form onsubmit="return App.submitApplication(event)">' +
    '<label>目标纪录</label><select name="recordId" id="recSel"></select>' +
    '<label>挑战成绩</label><input name="challengeValue" required placeholder="请输入实际挑战成绩">' +
    '<p class="muted" id="currentRecordTip">当前纪录成绩：</p>' +
    '<label>挑战描述</label><textarea name="description"></textarea>' +
    '<label>证据材料（可选，先上传后提交）</label>' +
    '<div class="upload-row"><input type="file" id="evFile"><button type="button" class="btn" onclick="App.uploadEvidence()">上传证据</button></div>' +
    '<ul id="evList" class="ev-list"></ul>' +
    '<button class="btn primary" type="submit" style="margin-top:14px">提交申请</button></form></div>';
  try {
    const records = await api('/api/records');
    const recSel = document.getElementById('recSel');
    recSel.innerHTML = records.map(function (r) {
      return '<option value="' + r.id + '"' + (String(r.id) === String(recordId) ? ' selected' : '') + '>' +
        esc(r.title) + '（' + esc(r.recordValue) + (r.unit ? esc(r.unit) : '') + '）</option>';
    }).join('');
    const refreshRecordTip = function () {
      const tip = document.getElementById('currentRecordTip');
      const selectedId = Number(recSel.value);
      const selected = records.find(function (r) { return Number(r.id) === selectedId; });
      tip.textContent = selected
        ? ('当前纪录成绩：' + selected.recordValue + (selected.unit || '') + '，请输入你实际测得的成绩')
        : '当前纪录成绩：';
    };
    recSel.onchange = refreshRecordTip;
    refreshRecordTip();
  } catch (e) { toast(e.message); }
}
async function uploadEvidence() {
  const file = document.getElementById('evFile').files[0];
  if (!file) { toast('请先选择文件'); return; }
  try {
    const fd = new FormData();
    fd.append('file', file);
    const item = await api('/api/evidence/upload', { method: 'POST', body: fd });
    pendingEvidences.push(item);
    renderEvidenceList();
    toast('证据上传成功');
  } catch (e) { toast(e.message); }
}
function renderEvidenceList() {
  const ul = document.getElementById('evList');
  if (!ul) return;
  ul.innerHTML = pendingEvidences.map(function (e, i) {
    return '<li>' + esc(e.fileName) + ' · SHA-256 ' + esc((e.sha256 || '').slice(0, 16)) +
      '… <span class="del" onclick="App.removeEvidence(' + i + ')">移除</span></li>';
  }).join('');
}
function removeEvidence(i) {
  pendingEvidences.splice(i, 1);
  renderEvidenceList();
}
async function submitApplication(e) {
  e.preventDefault();
  const f = e.target;
  try {
    const challengeValue = f.challengeValue.value.trim();
    if (!challengeValue || challengeValue.indexOf('例如') !== -1) {
      toast('请输入实际挑战成绩，不要填写示例');
      return false;
    }
    const body = {
      recordId: Number(f.recordId.value),
      challengeValue: challengeValue,
      description: f.description.value,
      evidences: pendingEvidences
    };
    await api('/api/applications', { method: 'POST', body: body });
    toast('申请提交成功');
    navigate('#/my');
  } catch (err) { toast(err.message); }
  return false;
}

async function renderMy() {
  $app.innerHTML = '<h1>我的申请</h1><div id="list"></div>';
  try {
    const list = await api('/api/applications/my');
    document.getElementById('list').innerHTML = list.length
      ? list.map(applicationRow).join('')
      : '<p class="empty">暂无申请</p>';
  } catch (e) { toast(e.message); }
}
function applicationRow(a) {
  const canWithdraw = a.status === 'SUBMITTED' || a.status === 'UNDER_REVIEW';
  return '<div class="card">' +
    '<div class="row"><div><strong>#' + a.id + '</strong> ' + esc(a.recordTitle || '') +
    ' <span class="badge ' + (STATUS_CLASS[a.status] || '') + '">' + (STATUS[a.status] || a.status) + '</span></div>' +
    (canWithdraw ? '<button class="btn" onclick="App.withdraw(' + a.id + ')">撤销</button>' : '') + '</div>' +
    '<div class="meta">挑战成绩：' + esc(a.challengeValue) + '</div>' +
    (a.rejectReason ? '<div class="warn">驳回原因：' + esc(a.rejectReason) + '</div>' : '') +
    '</div>';
}
async function withdraw(id) {
  if (!confirm('确定撤销该申请？')) return;
  try {
    await api('/api/applications/' + id + '/withdraw', { method: 'PUT' });
    toast('已撤销'); renderMy();
  } catch (e) { toast(e.message); }
}

async function renderPending() {
  $app.innerHTML = '<h1>待审核申请</h1><div id="list"></div>';
  try {
    const list = await api('/api/applications/pending');
    document.getElementById('list').innerHTML = list.length
      ? list.map(pendingRow).join('')
      : '<p class="empty">暂无待审核申请</p>';
  } catch (e) { toast(e.message); }
}
function pendingRow(a) {
  const evs = (a.evidences || []).map(function (e) {
    return '<button type="button" class="ev-link" onclick="App.downloadEvidence(' + e.id + ')">' + esc(e.fileName) + '</button>';
  }).join('、');
  return '<div class="card">' +
    '<div class="row"><div><strong>#' + a.id + '</strong> ' + esc(a.recordTitle || '') +
    ' <span class="badge ' + (STATUS_CLASS[a.status] || '') + '">' + (STATUS[a.status] || a.status) + '</span></div>' +
    '<div>' +
    (a.status === 'SUBMITTED' ? '<button class="btn" onclick="App.acceptReview(' + a.id + ')">受理</button> ' : '') +
    '<button class="btn primary" onclick="App.openCertify(' + a.id + ')">认证裁决</button></div></div>' +
    '<div class="meta">挑战成绩：' + esc(a.challengeValue) + ' · 证据：' + (evs || '无') + '</div></div>';
}
async function acceptReview(id) {
  try { await api('/api/applications/' + id + '/review', { method: 'PUT' }); toast('已受理'); renderPending(); }
  catch (e) { toast(e.message); }
}
async function openCertify(id) {
  const modal = document.createElement('div');
  modal.className = 'modal';
  modal.innerHTML = '<div class="modal-box"><h3>认证裁决 #' + id + '</h3>' +
    '<div id="certEvidence" class="meta" style="margin-bottom:8px">证据加载中...</div>' +
    '<form onsubmit="return App.certifySubmit(event, ' + id + ')">' +
    '<label>裁决结果</label><select name="decision"><option value="APPROVED">通过</option><option value="REJECTED">驳回</option></select>' +
    '<label>认证成绩（通过时填写）</label><input name="certifiedValue" placeholder="例如 4分00秒">' +
    '<label>裁决意见</label><textarea name="comment"></textarea>' +
    '<div class="row" style="margin-top:14px"><button class="btn primary" type="submit">提交裁决</button>' +
    '<button class="btn" type="button" onclick="this.closest(\'.modal\').remove()">取消</button></div></form></div>';
  document.body.appendChild(modal);
  try {
    const detail = await api('/api/applications/' + id);
    const box = modal.querySelector('#certEvidence');
    if (box) {
      box.innerHTML = (detail.evidences || []).length
        ? '证据：' + detail.evidences.map(function (e) {
            return '<button type="button" class="ev-link" onclick="App.downloadEvidence(' + e.id + ')">' + esc(e.fileName) + '</button>';
          }).join('、')
        : '证据：无';
    }
  } catch (e) {
    const box = modal.querySelector('#certEvidence');
    if (box) box.innerHTML = '证据：加载失败';
  }
}
async function certifySubmit(e, id) {
  e.preventDefault();
  const f = e.target;
  try {
    await api('/api/applications/' + id + '/certification', {
      method: 'POST',
      body: { decision: f.decision.value, certifiedValue: f.certifiedValue.value, comment: f.comment.value }
    });
    f.closest('.modal').remove();
    toast('裁决完成'); navigate('#/pending');
  } catch (err) { toast(err.message); }
  return false;
}

async function renderCategories() {
  $app.innerHTML = '<h1>分类管理</h1><div class="card"><form onsubmit="return App.addCategory(event)" class="row">' +
    '<input name="name" placeholder="分类名称" required style="flex:2">' +
    '<input name="description" placeholder="描述" style="flex:2">' +
    '<input name="sort" type="number" value="0" style="flex:1">' +
    '<button class="btn primary" type="submit">新增</button></form></div><div id="list"></div>';
  await loadCategories();
}
async function loadCategories() {
  try {
    const list = await api('/api/categories');
    document.getElementById('list').innerHTML = list.map(function (c) {
      return '<div class="card row"><div><strong>' + esc(c.name) + '</strong> <span class="muted">' + esc(c.description || '') + '</span></div>' +
        '<div><button class="btn" onclick="App.editCategory(' + c.id + ')">编辑</button> ' +
        '<button class="btn danger" onclick="App.deleteCategory(' + c.id + ')">删除</button></div></div>';
    }).join('');
  } catch (e) { toast(e.message); }
}
async function addCategory(e) {
  e.preventDefault();
  const f = e.target;
  try {
    await api('/api/categories', { method: 'POST', body: { name: f.name.value, description: f.description.value, sort: Number(f.sort.value) || 0 } });
    toast('已新增'); f.reset(); loadCategories();
  } catch (err) { toast(err.message); }
  return false;
}
function editCategory(id) {
  const name = prompt('新的分类名称：');
  if (!name) return;
  const desc = prompt('分类描述：', '');
  const sort = parseInt(prompt('排序号：', '0') || '0', 10);
  api('/api/categories/' + id, { method: 'PUT', body: { name: name, description: desc, sort: sort } })
    .then(function () { toast('已保存'); loadCategories(); })
    .catch(function (e) { toast(e.message); });
}
async function deleteCategory(id) {
  if (!confirm('确定删除该分类？')) return;
  try { await api('/api/categories/' + id, { method: 'DELETE' }); toast('已删除'); loadCategories(); }
  catch (e) { toast(e.message); }
}

async function renderUsers() {
  $app.innerHTML = '<h1>用户管理</h1><div id="list"></div>';
  try {
    const list = await api('/api/users');
    document.getElementById('list').innerHTML = list.map(function (u) {
      return '<div class="card row">' +
        '<div><strong>' + esc(u.username) + '</strong> ' + esc(u.realName) +
        ' <span class="badge">' + esc(u.role) + '</span>' +
        (u.status === 0 ? ' <span class="badge s-rejected">已禁用</span>' : '') + '</div>' +
        '<div><select onchange="App.changeRole(' + u.id + ', this.value)">' +
        '<option value="CHALLENGER"' + (u.role === 'CHALLENGER' ? ' selected' : '') + '>挑战者</option>' +
        '<option value="ADJUDICATOR"' + (u.role === 'ADJUDICATOR' ? ' selected' : '') + '>审核员</option>' +
        '<option value="ADMIN"' + (u.role === 'ADMIN' ? ' selected' : '') + '>管理员</option></select> ' +
        '<button class="btn" onclick="App.changeStatus(' + u.id + ', ' + (u.status === 0 ? 1 : 0) + ')">' + (u.status === 0 ? '启用' : '禁用') + '</button></div></div>';
    }).join('');
  } catch (e) { toast(e.message); }
}
function changeRole(id, role) {
  api('/api/users/' + id + '/role', { method: 'PUT', body: { role: role } })
    .then(function () { toast('已修改角色'); })
    .catch(function (e) { toast(e.message); });
}
function changeStatus(id, status) {
  api('/api/users/' + id + '/status', { method: 'PUT', body: { status: status } })
    .then(function () { toast('已更新'); renderUsers(); })
    .catch(function (e) { toast(e.message); });
}

async function renderDashboard() {
  $app.innerHTML = '<p class="empty">加载中...</p>';
  try {
    const s = await api('/api/admin/stats');
    $app.innerHTML = '<h1>数据概览</h1><div class="grid stats">' +
      statCard(s.userCount, '用户数') + statCard(s.recordCount, '纪录数') +
      statCard(s.applicationCount, '申请总数') + statCard(s.pendingCount, '待审核') + '</div>';
  } catch (e) { toast(e.message); }
}
function statCard(n, label) {
  return '<div class="card"><div class="big">' + n + '</div><div>' + label + '</div></div>';
}

async function renderAddRecord() {
  $app.innerHTML = '<h1>新增纪录</h1><div class="card"><form onsubmit="return App.addRecord(event)">' +
    '<label>分类</label><select name="categoryId" id="addCat"></select>' +
    '<label>纪录名称</label><input name="title" required>' +
    '<label>纪录成绩</label><input name="recordValue" required placeholder="例如 4分00秒">' +
    '<label>单位</label><input name="unit" placeholder="例如 秒">' +
    '<label>保持者</label><input name="holderName">' +
    '<label>达成日期</label><input name="achievedDate" type="date">' +
    '<button class="btn primary" type="submit" style="margin-top:14px">发布纪录</button></form></div>';
  try {
    const cats = await api('/api/categories');
    document.getElementById('addCat').innerHTML = cats.map(function (c) {
      return '<option value="' + c.id + '">' + esc(c.name) + '</option>';
    }).join('');
  } catch (e) { toast(e.message); }
}
async function addRecord(e) {
  e.preventDefault();
  const f = e.target;
  try {
    await api('/api/records', {
      method: 'POST',
      body: {
        categoryId: Number(f.categoryId.value),
        title: f.title.value,
        recordValue: f.recordValue.value,
        unit: f.unit.value,
        holderName: f.holderName.value,
        achievedDate: f.achievedDate.value || null
      }
    });
    toast('发布成功'); navigate('#/records');
  } catch (err) { toast(err.message); }
  return false;
}

async function renderNotifications() {
  $app.innerHTML = '<h1>我的通知</h1><div id="list"></div>';
  try {
    const list = await api('/api/notifications/my');
    document.getElementById('list').innerHTML = list.length
      ? list.map(function (n) {
          return '<div class="card' + (n.isRead ? '' : ' unread') + '">' +
            '<div class="row"><strong>' + esc(n.title) + '</strong><span class="muted">' + esc(n.createTime || '') + '</span></div>' +
            '<div>' + esc(n.content || '') + '</div>' +
            (!n.isRead ? '<button class="btn" style="margin-top:8px" onclick="App.markRead(' + n.id + ')">标为已读</button>' : '') + '</div>';
        }).join('')
      : '<p class="empty">暂无通知</p>';
  } catch (e) { toast(e.message); }
}
async function markRead(id) {
  try { await api('/api/notifications/' + id + '/read', { method: 'PUT' }); renderNotifications(); }
  catch (e) { toast(e.message); }
}

async function downloadEvidence(id) {
  try {
    const headers = {};
    if (state.token) headers['Authorization'] = 'Bearer ' + state.token;
    const res = await fetch('/api/evidence/' + id + '/download', { headers: headers });
    if (res.status === 401) { doLogout(); toast('未登录或登录已失效'); return; }
    if (!res.ok) {
      let msg = '下载失败';
      try { const j = await res.json(); msg = j.message || msg; } catch (err) {}
      toast(msg);
      return;
    }
    const contentType = res.headers.get('Content-Type') || '';
    if (contentType.indexOf('application/json') !== -1) {
      let msg = '下载失败';
      try { const j = await res.json(); msg = j.message || msg; } catch (err) {}
      toast(msg);
      return;
    }
    const blob = await res.blob();
    const disposition = res.headers.get('Content-Disposition') || '';
    let filename = 'evidence';
    const star = disposition.match(/filename\*=UTF-8''([^;]+)/i);
    if (star) {
      filename = decodeURIComponent(star[1]);
    } else {
      const plain = disposition.match(/filename="?([^";]+)"?/i);
      if (plain) filename = plain[1];
    }
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(function () { URL.revokeObjectURL(url); }, 5000);
  } catch (e) {
    toast(e.message);
  }
}
window.App = {
  logout: doLogout, loginSubmit: loginSubmit, registerSubmit: registerSubmit,
  showLoginForm: showLoginForm, showRegisterForm: showRegisterForm,
  searchRecords: searchRecords, goRecord: goRecord, goSubmit: goSubmit,
  uploadEvidence: uploadEvidence, removeEvidence: removeEvidence, submitApplication: submitApplication,
  withdraw: withdraw, acceptReview: acceptReview, openCertify: openCertify, certifySubmit: certifySubmit,
  addCategory: addCategory, editCategory: editCategory, deleteCategory: deleteCategory,
  changeRole: changeRole, changeStatus: changeStatus, addRecord: addRecord, markRead: markRead, downloadEvidence: downloadEvidence
};

async function loginSubmit(e) {
  e.preventDefault();
  const f = e.target;
  try {
    const data = await api('/api/auth/login', { method: 'POST', body: { username: f.username.value, password: f.password.value } });
    state.token = data.token;
    state.user = { userId: data.userId, username: data.username, role: data.role };
    localStorage.setItem('token', data.token);
    localStorage.setItem('user', JSON.stringify(state.user));
    toast('登录成功');
    navigate('#/records');
  } catch (err) { toast(err.message); }
  return false;
}
async function registerSubmit(e) {
  e.preventDefault();
  const f = e.target;
  try {
    await api('/api/auth/register', {
      method: 'POST',
      body: { username: f.username.value, password: f.password.value, realName: f.realName.value, email: f.email.value, phone: f.phone.value }
    });
    toast('注册成功，请登录');
    showLoginForm();
  } catch (err) { toast(err.message); }
  return false;
}

window.addEventListener('hashchange', render);
render();
