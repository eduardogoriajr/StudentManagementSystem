const API_URL = "/api/students";

let modal;

document.addEventListener("DOMContentLoaded", () => {

    modal = new bootstrap.Modal(
        document.getElementById("studentModal")
    );

    loadStudents();

});

// GET - Load students
async function loadStudents() {

    try {

        const response = await fetch(API_URL);

        if (!response.ok) {
            throw new Error("Failed to load students");
        }

        const students = await response.json();

        const table = document.getElementById("studentTableBody");

        table.innerHTML = "";

        students.forEach(student => {

            table.innerHTML += `
                <tr>
                    <td>${student.id}</td>
                    <td>${student.studentNumber}</td>
                    <td>${student.firstName}</td>
                    <td>${student.middleName || ""}</td>
                    <td>${student.lastName}</td>
                    <td>${student.email}</td>
                    <td>${student.contactNumber || ""}</td>
                    <td>${student.course}</td>
                    <td>${student.yearLevel}</td>

                    <td>
                        <button class="btn btn-sm btn-warning"
                            onclick="editStudent(${student.id})">
                            Edit
                        </button>

                        <button class="btn btn-sm btn-danger"
                            onclick="deleteStudent(${student.id})">
                            Delete
                        </button>
                    </td>
                </tr>
            `;

        });

    } catch (error) {

        showAlert(error.message, "danger");

    }

}

// Clear validation errors
function clearErrors() {

    const fields = [
        "studentNumber",
        "firstName",
        "lastName",
        "email",
        "course",
        "yearLevel"
    ];

    fields.forEach(field => {

        document.getElementById(field + "Error").textContent = "";

        document.getElementById(field).classList.remove("is-invalid");

    });

}

// Display errors below inputs
function displayErrors(errors) {

    clearErrors();

    Object.entries(errors).forEach(([field, message]) => {

        const input = document.getElementById(field);
        const error = document.getElementById(field + "Error");

        if (input && error) {

            error.textContent = message;

            input.classList.add("is-invalid");

        }

    });

}

// Open Add Modal
function openAddModal() {

    document.getElementById("studentForm").reset();

    document.getElementById("studentId").value = "";

    document.getElementById("modalTitle").textContent = "Add Student";

    clearErrors();

    modal.show();

}

// POST / PUT - Save student
async function saveStudent() {

    clearErrors();

    const id = document.getElementById("studentId").value;

    const student = {

        studentNumber: document.getElementById("studentNumber").value,
        firstName: document.getElementById("firstName").value,
        middleName: document.getElementById("middleName").value,
        lastName: document.getElementById("lastName").value,
        email: document.getElementById("email").value,
        contactNumber: document.getElementById("contactNumber").value,
        course: document.getElementById("course").value,
        yearLevel: Number(document.getElementById("yearLevel").value)

    };

    try {

        const response = await fetch(
            id ? `${API_URL}/${id}` : API_URL,
            {
                method: id ? "PUT" : "POST",

                headers: {
                    "Content-Type": "application/json"
                },

                body: JSON.stringify(student)
            }
        );

        // Read response body once
        const data = await response.json();

        if (!response.ok) {

            // 422 - Required field validation
            if (response.status === 422 && data.messages) {

                displayErrors(data.messages);

                return;

            }

            // 409 - Duplicate validation
            if (response.status === 409 && data.messages) {

                displayErrors(data.messages);

                return;

            }

            throw new Error(
                data.detail || data.message || "Unable to save student."
            );

        }

        modal.hide();

        showAlert(
            id ? "Student updated successfully!" : "Student added successfully!",
            "success"
        );

        loadStudents();

    } catch (error) {

        showAlert(error.message, "danger");

    }

}

// GET - Load student for editing
async function editStudent(id) {

    try {

        const response = await fetch(`${API_URL}/${id}`);

        if (!response.ok) {
            throw new Error("Student not found");
        }

        const student = await response.json();

        document.getElementById("studentId").value = student.id;
        document.getElementById("studentNumber").value = student.studentNumber;
        document.getElementById("firstName").value = student.firstName;
        document.getElementById("middleName").value = student.middleName || "";
        document.getElementById("lastName").value = student.lastName;
        document.getElementById("email").value = student.email;
        document.getElementById("contactNumber").value = student.contactNumber || "";
        document.getElementById("course").value = student.course;
        document.getElementById("yearLevel").value = student.yearLevel;

        document.getElementById("modalTitle").textContent = "Edit Student";

        clearErrors();

        modal.show();

    } catch (error) {

        showAlert(error.message, "danger");

    }

}

// DELETE - Delete student
async function deleteStudent(id) {

    if (!confirm("Are you sure you want to delete this student?")) {
        return;
    }

    try {

        const response = await fetch(`${API_URL}/${id}`, {
            method: "DELETE"
        });

        if (!response.ok) {
            throw new Error("Unable to delete student");
        }

        showAlert("Student deleted successfully!", "success");

        loadStudents();

    } catch (error) {

        showAlert(error.message, "danger");

    }

}

// Display success and general alerts
function showAlert(message, type) {

    const alertBox = document.getElementById("alertContainer");

    const alert = document.createElement("div");

    alert.className = `alert alert-${type} alert-dismissible fade show`;

    alert.textContent = message;

    const closeButton = document.createElement("button");

    closeButton.type = "button";
    closeButton.className = "btn-close";
    closeButton.setAttribute("data-bs-dismiss", "alert");

    alert.appendChild(closeButton);

    alertBox.replaceChildren(alert);

}