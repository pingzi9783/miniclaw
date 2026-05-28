const state = {
  providers: [],
  tools: [],
  skills: [],
  tasks: [],
};

const els = {
  activeProvider: document.querySelector("#activeProvider"),
  activeModel: document.querySelector("#activeModel"),
  toolCount: document.querySelector("#toolCount"),
  taskCount: document.querySelector("#taskCount"),
  providerList: document.querySelector("#providerList"),
  skillList: document.querySelector("#skillList"),
  toolGrid: document.querySelector("#toolGrid"),
  taskRows: document.querySelector("#taskRows"),
  toolFilter: document.querySelector("#toolFilter"),
  taskForm: document.querySelector("#taskForm"),
  taskTitle: document.querySelector("#taskTitle"),
  taskInput: document.querySelector("#taskInput"),
  taskResult: document.querySelector("#taskResult"),
  quickAction: document.querySelector("#quickAction"),
  refreshBtn: document.querySelector("#refreshBtn"),
  runState: document.querySelector("#runState"),
};

async function loadState() {
  const response = await fetch("/api/state");
  if (!response.ok) {
    throw new Error(`加载状态失败：${response.status}`);
  }
  const data = await response.json();
  Object.assign(state, data);
  render();
}

function render() {
  els.activeProvider.textContent = state.provider || "-";
  els.activeModel.textContent = state.model || "-";
  els.toolCount.textContent = state.tools.length;
  els.taskCount.textContent = state.tasks.length;
  renderProviders();
  renderSkills();
  renderTools();
  renderTasks();
}

function renderProviders() {
  els.providerList.innerHTML = state.providers.map((provider) => `
    <article class="item">
      <div class="item-head">
        <strong>${escapeHtml(provider.name)}</strong>
        ${provider.active ? '<span class="pill">ACTIVE</span>' : '<span class="pill secondary">READY</span>'}
      </div>
      <p>${provider.active ? "当前 CLI 和 Web 任务会使用这个提供商。" : "已注册，可通过环境变量切换。"}</p>
    </article>
  `).join("");
}

function renderSkills() {
  if (state.skills.length === 0) {
    els.skillList.innerHTML = '<div class="empty">没有发现 skill 文件。</div>';
    return;
  }
  els.skillList.innerHTML = state.skills.map((skill) => `
    <article class="item">
      <div class="item-head">
        <strong>${escapeHtml(skill.name)}</strong>
        <span class="pill">skill.${escapeHtml(skill.id)}</span>
      </div>
      <p>${escapeHtml(skill.description)}</p>
      <p>${escapeHtml(skill.path)}</p>
    </article>
  `).join("");
}

function renderTools() {
  const query = els.toolFilter.value.trim().toLowerCase();
  const tools = state.tools.filter((tool) => {
    const haystack = `${tool.name} ${tool.description}`.toLowerCase();
    return haystack.includes(query);
  });
  if (tools.length === 0) {
    els.toolGrid.innerHTML = '<div class="empty">没有匹配的工具。</div>';
    return;
  }
  els.toolGrid.innerHTML = tools.map((tool) => `
    <article class="tool-card">
      <strong>${escapeHtml(tool.name)}</strong>
      <p>${escapeHtml(tool.description)}</p>
    </article>
  `).join("");
}

function renderTasks() {
  if (state.tasks.length === 0) {
    els.taskRows.innerHTML = '<tr><td colspan="4" class="empty">还没有任务记录。</td></tr>';
    return;
  }
  els.taskRows.innerHTML = [...state.tasks].reverse().map((task) => `
    <tr>
      <td><span class="status ${escapeHtml(task.status)}">${escapeHtml(task.status)}</span></td>
      <td>${escapeHtml(task.title)}</td>
      <td>${escapeHtml(shorten(task.input, 96))}</td>
      <td>${escapeHtml(shorten(task.result || task.error || "", 140))}</td>
    </tr>
  `).join("");
}

async function runTask(event) {
  event.preventDefault();
  const title = els.taskTitle.value.trim() || "web-request";
  const input = els.taskInput.value.trim();
  if (!input) {
    els.runState.textContent = "请输入内容";
    return;
  }

  setRunning(true);
  try {
    const response = await fetch("/api/tasks", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ title, input }),
    });
    const task = await response.json();
    if (!response.ok) {
      throw new Error(task.error || `运行失败：${response.status}`);
    }
    els.taskResult.textContent = task.error || task.result || "任务没有返回内容。";
    await loadState();
    els.runState.textContent = `完成：${task.status}`;
  } catch (error) {
    els.taskResult.textContent = error.message;
    els.runState.textContent = "运行失败";
  } finally {
    setRunning(false);
  }
}

function setRunning(running) {
  const button = els.taskForm.querySelector("button");
  button.disabled = running;
  els.runState.textContent = running ? "正在运行..." : els.runState.textContent;
}

function shorten(value, maxLength) {
  if (!value) {
    return "";
  }
  return value.length > maxLength ? `${value.slice(0, maxLength - 1)}...` : value;
}

function escapeHtml(value) {
  return String(value ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#039;");
}

els.taskForm.addEventListener("submit", runTask);
els.toolFilter.addEventListener("input", renderTools);
els.refreshBtn.addEventListener("click", async () => {
  els.runState.textContent = "正在刷新...";
  await loadState();
  els.runState.textContent = "已刷新";
});
els.quickAction.addEventListener("change", () => {
  if (els.quickAction.value) {
    els.taskInput.value = els.quickAction.value;
  } else {
    els.taskInput.value = "帮我解释一下 MiniClaw 是什么";
  }
});

loadState().catch((error) => {
  els.taskResult.textContent = error.message;
  els.runState.textContent = "页面初始化失败";
});
