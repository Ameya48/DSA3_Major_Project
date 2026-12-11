// State: courses and prerequisites sent to the Java backend
let courses = [];
let prerequisites = [];
let lastResult = null;

// Distinct palette for SCC bundles
const SCC_COLORS = [
    "#2563eb", "#059669", "#d97706", "#7c3aed",
    "#db2777", "#0891b2", "#4f46e5", "#65a30d"
];

// DOM Elements
const statusBanner = document.getElementById("statusBanner");
const statCourses = document.getElementById("statCourses");
const statPrereqs = document.getElementById("statPrereqs");
const statSccs = document.getElementById("statSccs");
const statSemesters = document.getElementById("statSemesters");

const addCourseForm = document.getElementById("addCourseForm");
const courseIdInput = document.getElementById("courseIdInput");
const courseNameInput = document.getElementById("courseNameInput");
const courseCreditsInput = document.getElementById("courseCreditsInput");

const addPrereqForm = document.getElementById("addPrereqForm");
const prereqFromSelect = document.getElementById("prereqFromSelect");
const prereqToSelect = document.getElementById("prereqToSelect");
const coreqCheckbox = document.getElementById("coreqCheckbox");

const courseList = document.getElementById("courseList");
const prereqList = document.getElementById("prereqList");
const courseCountLabel = document.getElementById("courseCountLabel");
const prereqCountLabel = document.getElementById("prereqCountLabel");

const sccContainer = document.getElementById("sccContainer");
const semesterContainer = document.getElementById("semesterContainer");
const originalGraphSvg = document.getElementById("originalGraphSvg");
const condensedGraphSvg = document.getElementById("condensedGraphSvg");

document.getElementById("loadSampleBtn").addEventListener("click", loadSampleData);
document.getElementById("clearAllBtn").addEventListener("click", () => {
    courses = [];
    prerequisites = [];
    refreshAll();
});

addCourseForm.addEventListener("submit", (e) => {
    e.preventDefault();
    const id = courseIdInput.value.trim();
    const name = courseNameInput.value.trim();
    const creditsVal = courseCreditsInput.value.trim();
    const credits = creditsVal ? parseInt(creditsVal, 10) : null;

    if (!id || !name) return;
    if (courses.some(c => c.id === id)) {
        showError(`Duplicate course ID: ${id}`);
        return;
    }

    courses.push({ id, name, credits });
    courseIdInput.value = "";
    courseNameInput.value = "";
    courseCreditsInput.value = "";
    refreshAll();
});

addPrereqForm.addEventListener("submit", (e) => {
    e.preventDefault();
    const from = prereqFromSelect.value;
    const to = prereqToSelect.value;
    if (!from || !to) return;
    if (from === to) {
        showError("Self-dependency is not allowed.");
        return;
    }

    const addEdge = (a, b) => {
        if (!prerequisites.some(p => p.from === a && p.to === b)) {
            prerequisites.push({ from: a, to: b });
        }
    };

    addEdge(from, to);
    if (coreqCheckbox.checked) {
        addEdge(to, from);
    }
    coreqCheckbox.checked = false;
    refreshAll();
});

function removeCourse(id) {
    courses = courses.filter(c => c.id !== id);
    prerequisites = prerequisites.filter(p => p.from !== id && p.to !== id);
    refreshAll();
}

function removePrerequisite(from, to) {
    prerequisites = prerequisites.filter(p => !(p.from === from && p.to === to));
    refreshAll();
}

function loadSampleData() {
    courses = [
        { id: "Physics I", name: "Physics I", credits: 3 },
        { id: "Physics Lab", name: "Physics Lab", credits: 1 },
        { id: "Physics II", name: "Physics II", credits: 3 },
        { id: "Mathematics I", name: "Mathematics I", credits: 4 },
        { id: "Mathematics II", name: "Mathematics II", credits: 4 }
    ];
    prerequisites = [
        { from: "Physics I", to: "Physics Lab" },
        { from: "Physics Lab", to: "Physics I" },
        { from: "Physics Lab", to: "Physics II" },
        { from: "Mathematics I", to: "Mathematics II" }
    ];
    refreshAll();
}

async function refreshAll() {
    renderManagementLists();
    hideStatus();

    if (courses.length === 0) {
        lastResult = {
            stats: { totalCourses: 0, totalPrerequisites: 0, totalSccs: 0, totalSemesters: 0 },
            sccs: [],
            courseToComponent: {},
            condensedEdges: [],
            topologicalOrder: [],
            semesters: []
        };
        renderResults(lastResult);
        return;
    }

    showLoading("Computing SCCs and topological schedule on Java backend...");
    try {
        const res = await fetch("/api/schedule", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ courses, prerequisites })
        });
        const data = await res.json();
        if (!res.ok) {
            showError(data.error || "Failed to compute schedule.");
            return;
        }
        hideStatus();
        lastResult = data;
        renderResults(data);
    } catch (err) {
        showError("Could not reach Java backend: " + err.message);
    }
}

function renderManagementLists() {
    courseCountLabel.textContent = courses.length;
    prereqCountLabel.textContent = prerequisites.length;

    // Populate dropdowns
    const optionsHtml = courses.map(c => `<option value="${escapeHtml(c.id)}">${escapeHtml(c.id)}</option>`).join("");
    prereqFromSelect.innerHTML = `<option value="">Prerequisite (A)</option>${optionsHtml}`;
    prereqToSelect.innerHTML = `<option value="">Target Course (B)</option>${optionsHtml}`;

    // Course list
    courseList.innerHTML = courses.length === 0
        ? `<li class="muted">No courses added yet.</li>`
        : courses.map(c => `
            <li>
                <span><strong>${escapeHtml(c.id)}</strong> — ${escapeHtml(c.name)}${c.credits != null ? ` (${c.credits} cr)` : ""}</span>
                <button class="btn-remove" onclick="removeCourse('${escapeJs(c.id)}')">Delete</button>
            </li>
        `).join("");

    // Prerequisite list
    prereqList.innerHTML = prerequisites.length === 0
        ? `<li class="muted">No prerequisites added yet.</li>`
        : prerequisites.map(p => `
            <li>
                <span><strong>${escapeHtml(p.from)}</strong> → <strong>${escapeHtml(p.to)}</strong></span>
                <button class="btn-remove" onclick="removePrerequisite('${escapeJs(p.from)}', '${escapeJs(p.to)}')">Remove</button>
            </li>
        `).join("");
}

function renderResults(data) {
    // 1. Dashboard stats
    statCourses.textContent = data.stats.totalCourses;
    statPrereqs.textContent = data.stats.totalPrerequisites;
    statSccs.textContent = data.stats.totalSccs;
    statSemesters.textContent = data.stats.totalSemesters;

    // 2. SCC Bundles
    if (data.sccs.length === 0) {
        sccContainer.innerHTML = `<p class="hint">Add courses to view SCC bundles.</p>`;
    } else {
        sccContainer.innerHTML = data.sccs.map((scc, idx) => {
            const color = SCC_COLORS[idx % SCC_COLORS.length];
            return `
                <div class="bundle-card" style="border-left-color: ${color}">
                    <div class="bundle-title">Bundle ${idx + 1}</div>
                    <div class="pill-group">
                        ${scc.map(id => `<span class="pill" style="background:${color}18;color:${color}">${escapeHtml(id)}</span>`).join("")}
                    </div>
                </div>
            `;
        }).join("");
    }

    // 3. Semester Schedule
    if (data.semesters.length === 0) {
        semesterContainer.innerHTML = `<p class="hint">Add courses to generate a semester schedule.</p>`;
    } else {
        semesterContainer.innerHTML = data.semesters.map((sem, idx) => `
            <div class="semester-card">
                <div class="semester-title">SEMESTER ${idx + 1}</div>
                <div class="pill-group">
                    ${sem.map(id => `<span class="pill">${escapeHtml(id)}</span>`).join("")}
                </div>
            </div>
        `).join("");
    }

    // 4. Original Directed Graph
    renderInteractiveGraph(
        originalGraphSvg,
        courses.map(c => ({
            id: c.id,
            label: c.id,
            color: SCC_COLORS[(data.courseToComponent[c.id] ?? 0) % SCC_COLORS.length]
        })),
        prerequisites.map(p => ({ from: p.from, to: p.to })),
        "orig"
    );

    // 5. Condensed DAG
    renderInteractiveGraph(
        condensedGraphSvg,
        data.sccs.map((scc, idx) => ({
            id: String(idx),
            label: `B${idx + 1}: ${scc.join(", ")}`,
            color: SCC_COLORS[idx % SCC_COLORS.length]
        })),
        data.condensedEdges.map(e => ({ from: String(e.from), to: String(e.to) })),
        "cond"
    );

    // 6. Interactive Algorithm Visualization
    tarjanStepIdx = 0;
    kahnStepIdx = 0;
    renderTarjanStep();
    renderKahnStep();
    renderCondensationFlow(data);
}

function renderTarjanStep() {
    const trace = lastResult?.tarjanTrace || [];
    if (trace.length === 0) {
        tarjanStepLabel.textContent = "0 / 0";
        tarjanVizBody.innerHTML = `<p class="hint">Run the scheduler to step through Tarjan's algorithm.</p>`;
        return;
    }
    const step = trace[tarjanStepIdx];
    tarjanStepLabel.textContent = `${tarjanStepIdx + 1} / ${trace.length}`;

    const rows = Object.keys(step.discoveryTime).map(id => `
        <tr>
            <td><strong>${escapeHtml(id)}</strong>${id === step.currentVertex ? " (current)" : ""}</td>
            <td>${step.discoveryTime[id]}</td>
            <td>${step.lowLink[id]}</td>
        </tr>
    `).join("");

    tarjanVizBody.innerHTML = `
        <div class="viz-action">${escapeHtml(step.action)}</div>
        <div><strong>Stack:</strong> [${step.stack.map(escapeHtml).join(", ")}]</div>
        <div><strong>Visited:</strong> [${step.visited.map(escapeHtml).join(", ")}]</div>
        <div><strong>SCCs Identified:</strong> ${step.sccsSoFar.length === 0 ? "None yet" : step.sccsSoFar.map(c => `[${c.map(escapeHtml).join(", ")}]`).join(" , ")}</div>
        <table class="viz-table">
            <thead><tr><th>Vertex</th><th>Discovery</th><th>Low-Link</th></tr></thead>
            <tbody>${rows}</tbody>
        </table>
    `;
}

function renderKahnStep() {
    const trace = lastResult?.kahnTrace || [];
    if (trace.length === 0) {
        kahnStepLabel.textContent = "0 / 0";
        kahnVizBody.innerHTML = `<p class="hint">Run the scheduler to step through Kahn's algorithm.</p>`;
        return;
    }
    const step = trace[kahnStepIdx];
    kahnStepLabel.textContent = `${kahnStepIdx + 1} / ${trace.length}`;

    const rows = step.indegrees.map((deg, idx) => `
        <tr>
            <td><strong>Bundle ${idx + 1}</strong>${step.selectedComponent === idx ? " (selected)" : ""}</td>
            <td>${deg}</td>
        </tr>
    `).join("");

    kahnVizBody.innerHTML = `
        <div class="viz-action">${escapeHtml(step.action)}</div>
        <div><strong>Semester:</strong> ${step.semester === 0 ? "Initialization" : `Semester ${step.semester}`}</div>
        <div><strong>Queue:</strong> [${step.queue.map(i => `Bundle ${i + 1}`).join(", ")}]</div>
        <div><strong>Topological Order:</strong> [${step.topologicalOrderSoFar.map(i => `Bundle ${i + 1}`).join(" → ")}]</div>
        <table class="viz-table">
            <thead><tr><th>Component</th><th>Indegree</th></tr></thead>
            <tbody>${rows}</tbody>
        </table>
    `;
}

function renderCondensationFlow(data) {
    if (!data || data.sccs.length === 0) {
        condensationVizBody.innerHTML = `<p class="hint">No graph data to condense.</p>`;
        return;
    }
    condensationVizBody.innerHTML = `
        <div class="flow-step">
            <strong>1. Original Graph</strong>
            <span>${data.stats.totalCourses} courses, ${data.stats.totalPrerequisites} directed edges</span>
        </div>
        <div class="flow-step">
            <strong>2. SCC Identification</strong>
            <span>${data.sccs.map(c => `[${c.map(escapeHtml).join(", ")}]`).join("<br>")}</span>
        </div>
        <div class="flow-step">
            <strong>3. Bundle Nodes</strong>
            <span>${data.sccs.map((c, i) => `Bundle ${i + 1} (${c.length} course${c.length > 1 ? "s" : ""})`).join("<br>")}</span>
        </div>
        <div class="flow-step">
            <strong>4. Condensed DAG</strong>
            <span>${data.condensedEdges.length === 0 ? "No inter-bundle edges" : data.condensedEdges.map(e => `Bundle ${e.from + 1} → Bundle ${e.to + 1}`).join("<br>")}</span>
        </div>
    `;
}

function renderInteractiveGraph(svg, nodes, edges, prefix) {
    svg.innerHTML = "";
    if (nodes.length === 0) return;

    const width = 600;
    const height = 360;
    const cx = width / 2;
    const cy = height / 2;
    const radius = Math.min(width, height) * 0.34;

    // Arrowhead marker
    const defs = createSvgEl("defs");
    const marker = createSvgEl("marker", {
        id: `${prefix}-arrow`,
        viewBox: "0 0 10 10",
        refX: "22",
        refY: "5",
        markerWidth: "6",
        markerHeight: "6",
        orient: "auto-start-reverse"
    });
    marker.appendChild(createSvgEl("path", { d: "M 0 1 L 10 5 L 0 9 z", fill: "#64748b" }));
    defs.appendChild(marker);
    svg.appendChild(defs);

    // Initial circular layout
    const pos = {};
    nodes.forEach((n, i) => {
        const angle = (2 * Math.PI * i) / nodes.length - Math.PI / 2;
        pos[n.id] = {
            x: nodes.length === 1 ? cx : cx + radius * Math.cos(angle),
            y: nodes.length === 1 ? cy : cy + radius * Math.sin(angle)
        };
    });

    const edgeLayer = createSvgEl("g");
    const nodeLayer = createSvgEl("g");
    svg.appendChild(edgeLayer);
    svg.appendChild(nodeLayer);

    const edgeEls = edges.map(e => {
        const line = createSvgEl("line", {
            stroke: "#64748b",
            "stroke-width": "2",
            "marker-end": `url(#${prefix}-arrow)`
        });
        edgeLayer.appendChild(line);
        return { line, from: e.from, to: e.to };
    });

    const updateEdges = () => {
        edgeEls.forEach(e => {
            const p1 = pos[e.from];
            const p2 = pos[e.to];
            if (!p1 || !p2) return;
            e.line.setAttribute("x1", p1.x);
            e.line.setAttribute("y1", p1.y);
            e.line.setAttribute("x2", p2.x);
            e.line.setAttribute("y2", p2.y);
        });
    };

    nodes.forEach(n => {
        const g = createSvgEl("g", { class: "graph-node" });
        const circle = createSvgEl("circle", {
            r: "20",
            fill: n.color,
            stroke: "#ffffff",
            "stroke-width": "2.5"
        });
        const text = createSvgEl("text", {
            "text-anchor": "middle",
            dy: "32",
            "font-size": "11",
            "font-weight": "600",
            fill: "#1e293b"
        });
        text.textContent = n.label;

        g.appendChild(circle);
        g.appendChild(text);
        g.setAttribute("transform", `translate(${pos[n.id].x}, ${pos[n.id].y})`);

        // Dragging support
        let dragging = false;
        g.addEventListener("mousedown", () => { dragging = true; });
        window.addEventListener("mouseup", () => { dragging = false; });
        svg.addEventListener("mousemove", (evt) => {
            if (!dragging) return;
            const rect = svg.getBoundingClientRect();
            pos[n.id].x = ((evt.clientX - rect.left) / rect.width) * width;
            pos[n.id].y = ((evt.clientY - rect.top) / rect.height) * height;
            g.setAttribute("transform", `translate(${pos[n.id].x}, ${pos[n.id].y})`);
            updateEdges();
        });

        nodeLayer.appendChild(g);
    });

    updateEdges();
}

function createSvgEl(tag, attrs = {}) {
    const el = document.createElementNS("http://www.w3.org/2000/svg", tag);
    for (const [k, v] of Object.entries(attrs)) {
        el.setAttribute(k, v);
    }
    return el;
}

function showLoading(msg) {
    statusBanner.textContent = msg;
    statusBanner.className = "status-banner loading";
}

function showError(msg) {
    statusBanner.textContent = msg;
    statusBanner.className = "status-banner error";
}

function hideStatus() {
    statusBanner.className = "status-banner hidden";
}

function escapeHtml(str) {
    return String(str).replace(/[&<>"']/g, s => ({
        "&": "&amp;", "<": "&lt;", ">": "&gt;", "\"": "&quot;", "'": "&#39;"
    }[s]));
}

function escapeJs(str) {
    return String(str).replace(/\\/g, "\\\\").replace(/'/g, "\\'");
}

let tarjanStepIdx = 0;
let kahnStepIdx = 0;

const tarjanPrevBtn = document.getElementById("tarjanPrevBtn");
const tarjanNextBtn = document.getElementById("tarjanNextBtn");
const tarjanStepLabel = document.getElementById("tarjanStepLabel");
const tarjanVizBody = document.getElementById("tarjanVizBody");

const kahnPrevBtn = document.getElementById("kahnPrevBtn");
const kahnNextBtn = document.getElementById("kahnNextBtn");
const kahnStepLabel = document.getElementById("kahnStepLabel");
const kahnVizBody = document.getElementById("kahnVizBody");
const condensationVizBody = document.getElementById("condensationVizBody");

tarjanPrevBtn.addEventListener("click", () => {
    if (tarjanStepIdx > 0) {
        tarjanStepIdx--;
        renderTarjanStep();
    }
});
tarjanNextBtn.addEventListener("click", () => {
    if (lastResult && tarjanStepIdx < lastResult.tarjanTrace.length - 1) {
        tarjanStepIdx++;
        renderTarjanStep();
    }
});

kahnPrevBtn.addEventListener("click", () => {
    if (kahnStepIdx > 0) {
        kahnStepIdx--;
        renderKahnStep();
    }
});
kahnNextBtn.addEventListener("click", () => {
    if (lastResult && kahnStepIdx < lastResult.kahnTrace.length - 1) {
        kahnStepIdx++;
        renderKahnStep();
    }
});

// Initialize with sample data on load
loadSampleData();
