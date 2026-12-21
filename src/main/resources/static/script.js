const API_URL = "/api/students";

const VALIDATED_FIELDS = [
    "studentNumber",
    "firstName",
    "middleName",
    "lastName",
    "email",
    "contactNumber",
    "dateOfBirth",
    "address",
    "course",
    "yearLevel",
    "status"
];

const STATUS_BADGE_MAP = {
    ACTIVE: "bg-success-subtle text-success border border-success-subtle",
    INACTIVE: "bg-secondary-subtle text-secondary border border-secondary-subtle",
    GRADUATED: "bg-info-subtle text-info-emphasis border border-info-subtle",
    DROPPED: "bg-danger-subtle text-danger border border-danger-subtle"
};

const state = {
    page: 0,
    size: 10,
    q: "",
    course: "",
    yearLevel: "",
    status: "",
    sortBy: "id",
    sortDir: "desc",
    pendingDeleteId: null,
    viewingStudentId: null
};

let studentModal;
let viewModal;
let deleteModal;
let searchDebounceTimer;

document.addEventListener("DOMContentLoaded", () => {
    studentModal = new bootstrap.Modal(document.getElementById("studentModal"));
    viewModal = new bootstrap.Modal(document.getElementById("viewStudentModal"));
    deleteModal = new bootstrap.Modal(document.getElementById("deleteModal"));

    bindEvents();
    refreshAll();
});

function bindEvents() {
    document.getElementById("addStudentBtn").addEventListener("click", openAddModal);
    document.getElementById("saveStudentBtn").addEventListener("click", saveStudent);
    document.getElementById("confirmDeleteBtn").addEventListener("click", confirmDeleteStudent);
    document.getElementById("exportCsvBtn").addEventListener("click", exportCsv);
    document.getElementById("clearFiltersBtn").addEventListener("click", clearFilters);

    document.getElementById("editFromViewBtn").addEventListener("click", () => {
        if (state.viewingStudentId != null) {
            viewModal.hide();
            editStudent(state.viewingStudentId);
        }
    });

    document.getElementById("searchInput").addEventListener("input", (e) => {
        clearTimeout(searchDebounceTimer);
        searchDebounceTimer = setTimeout(() => {
            state.q = e.target.value.trim();
            state.page = 0;
            loadStudents();
        }, 250);
    });

    document.getElementById("courseFilter").addEventListener("change", (e) => {
        state.course = e.target.value;
        state.page = 0;
        loadStudents();
    });

    document.getElementById("yearFilter").addEventListener("change", (e) => {
        state.yearLevel = e.target.value;
        state.page = 0;
        loadStudents();
    });

    document.getElementById("statusFilter").addEventListener("change", (e) => {
        state.status = e.target.value;
        state.page = 0;
        loadStudents();
    });

    document.getElementById("sortSelect").addEventListener("change", (e) => {
        const [sortBy, sortDir] = e.target.value.split(":");
        state.sortBy = sortBy;
        state.sortDir = sortDir;
        state.page = 0;
        loadStudents();
    });

    document.getElementById("pageSizeSelect").addEventListener("change", (e) => {
        state.size = Number(e.target.value);
        state.page = 0;
        loadStudents();
    });
}

function buildFilterParams(includePagination = true) {
    const params = new URLSearchParams();
    if (state.q) params.set("q", state.q);
    if (state.course) params.set("course", state.course);
    if (state.yearLevel) params.set("yearLevel", state.yearLevel);
    if (state.status) params.set("status", state.status);

    if (includePagination) {
        params.set("page", String(state.page));
        params.set("size", String(state.size));
        params.set("sortBy", state.sortBy);
        params.set("sortDir", state.sortDir);
    }
    return params;
}

async function refreshAll() {
    await Promise.all([loadStudents(), loadStats(), loadCourses()]);
}

async function loadStats() {
    try {
        const response = await fetch(`${API_URL}/stats`);
        if (!response.ok) return;
        const stats = await response.json();

        document.getElementById("statTotal").textContent = stats.totalStudents ?? 0;
        document.getElementById("statActive").textContent = stats.activeStudents ?? 0;
        document.getElementById("statGraduated").textContent = stats.graduatedStudents ?? 0;
        document.getElementById("statCourses").textContent = stats.totalCourses ?? 0;
    } catch {
        // Non-blocking stats refresh
    }
}

async function loadCourses() {
    try {
        const response = await fetch(`${API_URL}/courses`);
        if (!response.ok) return;
        const courses = await response.json();
        const select = document.getElementById("courseFilter");
        const currentValue = state.course;

        select.replaceChildren();
        const defaultOpt = document.createElement("option");
        defaultOpt.value = "";
        defaultOpt.textContent = "All Courses";
        select.appendChild(defaultOpt);

        courses.forEach(course => {
            const option = document.createElement("option");
            option.value = course;
            option.textContent = course;
            if (course === currentValue) {
                option.selected = true;
            }
            select.appendChild(option);
        });
    } catch {
        // Non-blocking course filter refresh
    }
}

async function loadStudents() {
    const tbody = document.getElementById("studentTableBody");
    const loadingEl = document.getElementById("loadingState");
    const emptyEl = document.getElementById("emptyState");

    loadingEl.classList.remove("d-none");
    emptyEl.classList.add("d-none");
    tbody.replaceChildren();

    try {
        const params = buildFilterParams(true);
        const response = await fetch(`${API_URL}?${params.toString()}`);

        if (!response.ok) {
            throw new Error("Failed to load students");
        }

        const data = await response.json();
        const students = data.content || [];

        loadingEl.classList.add("d-none");
        updateSummary(data);
        renderPagination(data);

        if (students.length === 0) {
            emptyEl.classList.remove("d-none");
            return;
        }

        students.forEach(student => {
            tbody.appendChild(createStudentRow(student));
        });
    } catch (error) {
        loadingEl.classList.add("d-none");
        showAlert(error.message || "Unable to load students", "danger");
    }
}

function createStudentRow(student) {
    const tr = document.createElement("tr");

    // Student number
    const numTd = document.createElement("td");
    const numSpan = document.createElement("span");
    numSpan.className = "fw-semibold text-nowrap";
    numSpan.textContent = student.studentNumber;
    numTd.appendChild(numSpan);
    tr.appendChild(numTd);

    // Name & Email
    const nameTd = document.createElement("td");
    const nameDiv = document.createElement("div");
    nameDiv.className = "student-name";
    nameDiv.textContent = formatFullName(student);
    const emailDiv = document.createElement("div");
    emailDiv.className = "student-email";
    emailDiv.textContent = student.email;
    nameTd.append(nameDiv, emailDiv);
    tr.appendChild(nameTd);

    // Contact
    const contactTd = document.createElement("td");
    contactTd.className = "text-nowrap";
    contactTd.textContent = student.contactNumber || "—";
    tr.appendChild(contactTd);

    // Course
    const courseTd = document.createElement("td");
    const courseBadge = document.createElement("span");
    courseBadge.className = "badge bg-light text-dark border";
    courseBadge.textContent = student.course;
    courseTd.appendChild(courseBadge);
    tr.appendChild(courseTd);

    // Year Level
    const yearTd = document.createElement("td");
    yearTd.textContent = `Year ${student.yearLevel}`;
    tr.appendChild(yearTd);

    // Status
    const statusTd = document.createElement("td");
    const statusBadge = document.createElement("span");
    const status = student.status || "ACTIVE";
    statusBadge.className = `badge rounded-pill badge-status ${STATUS_BADGE_MAP[status] || STATUS_BADGE_MAP.ACTIVE}`;
    statusBadge.textContent = status;
    statusTd.appendChild(statusBadge);
    tr.appendChild(statusTd);

    // Actions
    const actionsTd = document.createElement("td");
    actionsTd.className = "text-end text-nowrap";

    const viewBtn = document.createElement("button");
    viewBtn.type = "button";
    viewBtn.className = "btn btn-sm btn-outline-secondary me-1";
    viewBtn.textContent = "View";
    viewBtn.addEventListener("click", () => viewStudent(student.id));

    const editBtn = document.createElement("button");
    editBtn.type = "button";
    editBtn.className = "btn btn-sm btn-outline-warning me-1";
    editBtn.textContent = "Edit";
    editBtn.addEventListener("click", () => editStudent(student.id));

    const deleteBtn = document.createElement("button");
    deleteBtn.type = "button";
    deleteBtn.className = "btn btn-sm btn-outline-danger";
    deleteBtn.textContent = "Delete";
    deleteBtn.addEventListener("click", () => promptDeleteStudent(student));

    actionsTd.append(viewBtn, editBtn, deleteBtn);
    tr.appendChild(actionsTd);

    return tr;
}

function updateSummary(pageData) {
    const summaryEl = document.getElementById("resultsSummary");
    const total = pageData.totalElements ?? 0;

    if (total === 0) {
        summaryEl.textContent = "Showing 0 students";
        return;
    }

    const start = pageData.page * pageData.size + 1;
    const end = Math.min(start + (pageData.content?.length || 0) - 1, total);
    summaryEl.textContent = `Showing ${start}–${end} of ${total} student${total === 1 ? "" : "s"}`;
}

function renderPagination(pageData) {
    const container = document.getElementById("paginationControls");
    container.replaceChildren();

    const totalPages = pageData.totalPages ?? 0;
    const current = pageData.page ?? 0;

    if (totalPages <= 1) return;

    const addItem = (label, targetPage, disabled = false, active = false) => {
        const li = document.createElement("li");
        li.className = `page-item${disabled ? " disabled" : ""}${active ? " active" : ""}`;
        const btn = document.createElement("button");
        btn.type = "button";
        btn.className = "page-link";
        btn.textContent = label;
        if (!disabled && !active) {
            btn.addEventListener("click", () => {
                state.page = targetPage;
                loadStudents();
            });
        }
        li.appendChild(btn);
        container.appendChild(li);
    };

    addItem("Prev", current - 1, current === 0);

    const startPage = Math.max(0, current - 2);
    const endPage = Math.min(totalPages - 1, current + 2);
    for (let i = startPage; i <= endPage; i++) {
        addItem(String(i + 1), i, false, i === current);
    }

    addItem("Next", current + 1, current >= totalPages - 1);
}

function clearFilters() {
    state.q = "";
    state.course = "";
    state.yearLevel = "";
    state.status = "";
    state.sortBy = "id";
    state.sortDir = "desc";
    state.page = 0;

    document.getElementById("searchInput").value = "";
    document.getElementById("courseFilter").value = "";
    document.getElementById("yearFilter").value = "";
    document.getElementById("statusFilter").value = "";
    document.getElementById("sortSelect").value = "id:desc";

    loadStudents();
}

function exportCsv() {
    const params = buildFilterParams(false);
    const query = params.toString();
    window.location.href = query ? `${API_URL}/export?${query}` : `${API_URL}/export`;
}

function clearErrors() {
    VALIDATED_FIELDS.forEach(field => {
        const input = document.getElementById(field);
        const error = document.getElementById(`${field}Error`);
        if (input) input.classList.remove("is-invalid");
        if (error) error.textContent = "";
    });
}

function displayErrors(errors) {
    clearErrors();
    Object.entries(errors).forEach(([field, message]) => {
        const input = document.getElementById(field);
        const error = document.getElementById(`${field}Error`);
        if (input && error) {
            error.textContent = message;
            input.classList.add("is-invalid");
        }
    });
}

function openAddModal() {
    document.getElementById("studentForm").reset();
    document.getElementById("studentId").value = "";
    document.getElementById("status").value = "ACTIVE";
    document.getElementById("modalTitle").textContent = "Add Student";
    clearErrors();
    studentModal.show();
}

async function saveStudent() {
    clearErrors();
    const saveBtn = document.getElementById("saveStudentBtn");
    const id = document.getElementById("studentId").value;

    const rawYear = document.getElementById("yearLevel").value.trim();
    const student = {
        studentNumber: document.getElementById("studentNumber").value,
        firstName: document.getElementById("firstName").value,
        middleName: document.getElementById("middleName").value,
        lastName: document.getElementById("lastName").value,
        email: document.getElementById("email").value,
        contactNumber: document.getElementById("contactNumber").value,
        dateOfBirth: document.getElementById("dateOfBirth").value || null,
        address: document.getElementById("address").value,
        course: document.getElementById("course").value,
        yearLevel: rawYear === "" ? 0 : Number(rawYear),
        status: document.getElementById("status").value
    };

    saveBtn.disabled = true;
    saveBtn.textContent = "Saving...";

    try {
        const response = await fetch(id ? `${API_URL}/${id}` : API_URL, {
            method: id ? "PUT" : "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(student)
        });

        const data = await response.json().catch(() => ({}));

        if (!response.ok) {
            if ((response.status === 422 || response.status === 409) && data.messages && Object.keys(data.messages).length > 0) {
                displayErrors(data.messages);
                return;
            }
            throw new Error(data.message || data.detail || "Unable to save student.");
        }

        studentModal.hide();
        showAlert(id ? "Student updated successfully!" : "Student added successfully!", "success");
        await refreshAll();
    } catch (error) {
        showAlert(error.message || "Unable to save student.", "danger");
    } finally {
        saveBtn.disabled = false;
        saveBtn.textContent = "Save Student";
    }
}

async function viewStudent(id) {
    try {
        const response = await fetch(`${API_URL}/${id}`);
        if (!response.ok) {
            throw new Error("Student not found");
        }
        const student = await response.json();
        state.viewingStudentId = student.id;

        const body = document.getElementById("viewStudentBody");
        body.replaceChildren();

        const grid = document.createElement("div");
        grid.className = "row g-3";

        const details = [
            ["Student Number", student.studentNumber],
            ["Status", student.status || "ACTIVE"],
            ["Full Name", formatFullName(student)],
            ["Email", student.email],
            ["Contact Number", student.contactNumber || "—"],
            ["Date of Birth", student.dateOfBirth || "—"],
            ["Course", student.course],
            ["Year Level", `Year ${student.yearLevel}`],
            ["Address", student.address || "—"],
            ["Created", formatTimestamp(student.createdAt)],
            ["Last Updated", formatTimestamp(student.updatedAt)]
        ];

        details.forEach(([label, value], index) => {
            const col = document.createElement("div");
            col.className = index === 8 ? "col-12" : "col-md-6";

            const labelEl = document.createElement("div");
            labelEl.className = "detail-label";
            labelEl.textContent = label;

            const valueEl = document.createElement("div");
            valueEl.className = "detail-value";
            valueEl.textContent = value;

            col.append(labelEl, valueEl);
            grid.appendChild(col);
        });

        body.appendChild(grid);
        viewModal.show();
    } catch (error) {
        showAlert(error.message || "Unable to load student details.", "danger");
    }
}

async function editStudent(id) {
    try {
        const response = await fetch(`${API_URL}/${id}`);
        if (!response.ok) {
            throw new Error("Student not found");
        }
        const student = await response.json();

        document.getElementById("studentId").value = student.id;
        document.getElementById("studentNumber").value = student.studentNumber || "";
        document.getElementById("firstName").value = student.firstName || "";
        document.getElementById("middleName").value = student.middleName || "";
        document.getElementById("lastName").value = student.lastName || "";
        document.getElementById("email").value = student.email || "";
        document.getElementById("contactNumber").value = student.contactNumber || "";
        document.getElementById("dateOfBirth").value = student.dateOfBirth || "";
        document.getElementById("address").value = student.address || "";
        document.getElementById("course").value = student.course || "";
        document.getElementById("yearLevel").value = student.yearLevel ?? "";
        document.getElementById("status").value = student.status || "ACTIVE";

        document.getElementById("modalTitle").textContent = "Edit Student";
        clearErrors();
        studentModal.show();
    } catch (error) {
        showAlert(error.message || "Unable to load student.", "danger");
    }
}

function promptDeleteStudent(student) {
    state.pendingDeleteId = student.id;
    document.getElementById("deleteStudentName").textContent =
        `${formatFullName(student)} (${student.studentNumber})`;
    deleteModal.show();
}

async function confirmDeleteStudent() {
    if (state.pendingDeleteId == null) return;

    const btn = document.getElementById("confirmDeleteBtn");
    btn.disabled = true;

    try {
        const response = await fetch(`${API_URL}/${state.pendingDeleteId}`, {
            method: "DELETE"
        });

        if (!response.ok) {
            throw new Error("Unable to delete student");
        }

        deleteModal.hide();
        state.pendingDeleteId = null;
        showAlert("Student deleted successfully!", "success");
        await refreshAll();
    } catch (error) {
        showAlert(error.message || "Unable to delete student.", "danger");
    } finally {
        btn.disabled = false;
    }
}

function formatFullName(student) {
    return [student.firstName, student.middleName, student.lastName]
        .filter(Boolean)
        .join(" ");
}

function formatTimestamp(isoString) {
    if (!isoString) return "—";
    const date = new Date(isoString);
    return Number.isNaN(date.getTime()) ? "—" : date.toLocaleString();
}

function showAlert(message, type) {
    const alertBox = document.getElementById("alertContainer");
    const alert = document.createElement("div");
    alert.className = `alert alert-${type} alert-dismissible fade show`;
    alert.setAttribute("role", "alert");
    alert.textContent = message;

    const closeButton = document.createElement("button");
    closeButton.type = "button";
    closeButton.className = "btn-close";
    closeButton.setAttribute("data-bs-dismiss", "alert");
    closeButton.setAttribute("aria-label", "Close");

    alert.appendChild(closeButton);
    alertBox.replaceChildren(alert);
}
