// MediTrack - Client-Side Validation & Enhancements

document.addEventListener("DOMContentLoaded", function () {
    console.log("MediTrack client scripts loaded.");

    // Mobile Sidebar Drawer Toggle
    const mobileMenuToggle = document.getElementById("mobileMenuToggle");
    const appSidebar = document.getElementById("appSidebar");
    const sidebarOverlay = document.getElementById("sidebarOverlay");

    function openSidebar() {
        if (appSidebar) appSidebar.classList.add("sidebar-open");
        if (sidebarOverlay) sidebarOverlay.classList.add("active");
        document.body.style.overflow = "hidden";
    }

    function closeSidebar() {
        if (appSidebar) appSidebar.classList.remove("sidebar-open");
        if (sidebarOverlay) sidebarOverlay.classList.remove("active");
        document.body.style.overflow = "";
    }

    if (mobileMenuToggle) {
        mobileMenuToggle.addEventListener("click", function (e) {
            e.stopPropagation();
            if (appSidebar && appSidebar.classList.contains("sidebar-open")) {
                closeSidebar();
            } else {
                openSidebar();
            }
        });
    }

    if (sidebarOverlay) {
        sidebarOverlay.addEventListener("click", closeSidebar);
    }

    // Close mobile menu on Escape key
    document.addEventListener("keydown", function (e) {
        if (e.key === "Escape") {
            closeSidebar();
        }
    });

    // Registration Form Validation (Stage 2)
    const registerForm = document.getElementById("registerForm");
    if (registerForm) {
        registerForm.addEventListener("submit", function (e) {
            const fullName = document.getElementById("fullName").value.trim();
            const email = document.getElementById("email").value.trim();
            const password = document.getElementById("password").value;
            const confirmPassword = document.getElementById("confirmPassword").value;

            const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

            if (!fullName || fullName.length < 2) {
                alert("Please enter your full name (at least 2 characters).");
                document.getElementById("fullName").focus();
                e.preventDefault();
                return;
            }

            if (!email || !emailRegex.test(email)) {
                alert("Please enter a valid email address.");
                document.getElementById("email").focus();
                e.preventDefault();
                return;
            }

            if (!password || password.length < 8) {
                alert("Password must be at least 8 characters long.");
                document.getElementById("password").focus();
                e.preventDefault();
                return;
            }

            if (password !== confirmPassword) {
                alert("Passwords do not match. Please re-enter.");
                document.getElementById("confirmPassword").focus();
                e.preventDefault();
                return;
            }
        });
    }

    // Login Form Validation (Stage 2)
    const loginForm = document.getElementById("loginForm");
    if (loginForm) {
        loginForm.addEventListener("submit", function (e) {
            const email = document.getElementById("email").value.trim();
            const password = document.getElementById("password").value;

            if (!email) {
                alert("Please enter your registered email address.");
                document.getElementById("email").focus();
                e.preventDefault();
                return;
            }

            if (!password) {
                alert("Please enter your password.");
                document.getElementById("password").focus();
                e.preventDefault();
                return;
            }
        });
    }

    // Health Profile Form Validation (Stage 3)
    const healthProfileForm = document.getElementById("healthProfileForm");
    if (healthProfileForm) {
        healthProfileForm.addEventListener("submit", function (e) {
            const fullName = document.getElementById("fullName").value.trim();
            const dob = document.getElementById("dateOfBirth").value;
            const phone = document.getElementById("phone").value.trim();
            const emergencyPhone = document.getElementById("emergencyContactNumber").value.trim();

            const phoneRegex = /^(\+91[\-\s]?)?[6-9]\d{9}$/;

            if (!fullName) {
                alert("Full Name is required.");
                document.getElementById("fullName").focus();
                e.preventDefault();
                return;
            }

            if (dob) {
                const selectedDate = new Date(dob);
                const today = new Date();
                today.setHours(23, 59, 59, 999);
                if (selectedDate > today) {
                    alert("Date of birth cannot be a future date.");
                    document.getElementById("dateOfBirth").focus();
                    e.preventDefault();
                    return;
                }
            }

            if (phone && !phoneRegex.test(phone)) {
                alert("Please enter a valid 10-digit mobile number.");
                document.getElementById("phone").focus();
                e.preventDefault();
                return;
            }

            if (emergencyPhone && !phoneRegex.test(emergencyPhone)) {
                alert("Please enter a valid 10-digit emergency contact phone number.");
                document.getElementById("emergencyContactNumber").focus();
                e.preventDefault();
                return;
            }

            const heightEl = document.getElementById("heightCm");
            const weightEl = document.getElementById("weightKg");
            if (heightEl && heightEl.value.trim() !== "") {
                const h = parseFloat(heightEl.value.trim());
                if (isNaN(h) || h <= 0 || h < 30 || h > 300) {
                    alert("Height must be a positive number between 30 and 300 cm.");
                    heightEl.focus();
                    e.preventDefault();
                    return;
                }
            }
            if (weightEl && weightEl.value.trim() !== "") {
                const w = parseFloat(weightEl.value.trim());
                if (isNaN(w) || w <= 0 || w < 1 || w > 500) {
                    alert("Weight must be a positive number between 1 and 500 kg.");
                    weightEl.focus();
                    e.preventDefault();
                    return;
                }
            }
        });
    }

    // Medical Record Form Validation (Stage 4)
    const medicalRecordForm = document.getElementById("medicalRecordForm");
    if (medicalRecordForm) {
        medicalRecordForm.addEventListener("submit", function (e) {
            const conditionName = document.getElementById("conditionName").value.trim();
            const visitDate = document.getElementById("visitDate").value;

            if (!conditionName) {
                alert("Condition / Illness Name is required.");
                document.getElementById("conditionName").focus();
                e.preventDefault();
                return;
            }

            if (!visitDate) {
                alert("Visit Date is required.");
                document.getElementById("visitDate").focus();
                e.preventDefault();
                return;
            }

            const selectedDate = new Date(visitDate);
            const today = new Date();
            today.setHours(23, 59, 59, 999);
            if (selectedDate > today) {
                alert("Visit Date cannot be a future date.");
                document.getElementById("visitDate").focus();
                e.preventDefault();
                return;
            }
        });
    }

    // Medicine Form Dynamic Timings & Validation (Stage 5)
    const medicineForm = document.getElementById("medicineForm");
    if (medicineForm) {
        const btnAddTime = document.getElementById("btnAddTime");
        const timesContainer = document.getElementById("scheduledTimesContainer");

        function updateRemoveButtons() {
            if (!timesContainer) return;
            const rows = timesContainer.querySelectorAll(".time-entry-row");
            rows.forEach(function (row) {
                const removeBtn = row.querySelector(".btn-remove-time");
                if (removeBtn) {
                    if (rows.length <= 1) {
                        removeBtn.disabled = true;
                        removeBtn.style.opacity = "0.5";
                        removeBtn.style.cursor = "not-allowed";
                    } else {
                        removeBtn.disabled = false;
                        removeBtn.style.opacity = "1";
                        removeBtn.style.cursor = "pointer";
                    }
                }
            });
        }

        if (btnAddTime && timesContainer) {
            btnAddTime.addEventListener("click", function () {
                const newRow = document.createElement("div");
                newRow.className = "time-entry-row";
                newRow.innerHTML = `
                    <span class="time-icon">&#x23F0;</span>
                    <input type="time" name="scheduledTimes" class="form-input time-input" required value="12:00">
                    <button type="button" class="btn btn-outline btn-remove-time" title="Remove this timing">&times;</button>
                `;

                newRow.querySelector(".btn-remove-time").addEventListener("click", function () {
                    newRow.remove();
                    updateRemoveButtons();
                });

                timesContainer.appendChild(newRow);
                updateRemoveButtons();
            });

            // Attach listeners to initial remove buttons
            timesContainer.querySelectorAll(".btn-remove-time").forEach(function (btn) {
                btn.addEventListener("click", function () {
                    const row = btn.closest(".time-entry-row");
                    if (row) {
                        row.remove();
                        updateRemoveButtons();
                    }
                });
            });

            updateRemoveButtons();
        }

        // Medicine Form Submit Validation
        medicineForm.addEventListener("submit", function (e) {
            const medicineName = document.getElementById("medicineName").value.trim();
            const dosage = document.getElementById("dosage").value.trim();
            const startDate = document.getElementById("startDate").value;
            const endDate = document.getElementById("endDate").value;

            if (!medicineName || medicineName.length < 2) {
                alert("Please enter a valid Medicine Name (at least 2 characters).");
                document.getElementById("medicineName").focus();
                e.preventDefault();
                return;
            }

            if (!dosage) {
                alert("Please enter the dosage (e.g. 500 mg, 1 tablet).");
                document.getElementById("dosage").focus();
                e.preventDefault();
                return;
            }

            if (!startDate) {
                alert("Start Date is required.");
                document.getElementById("startDate").focus();
                e.preventDefault();
                return;
            }

            if (startDate && endDate) {
                if (new Date(endDate) < new Date(startDate)) {
                    alert("End Date cannot be earlier than Start Date.");
                    document.getElementById("endDate").focus();
                    e.preventDefault();
                    return;
                }
            }

            // Ensure at least one valid time input
            const timeInputs = timesContainer.querySelectorAll("input[name='scheduledTimes']");
            let hasValidTime = false;
            timeInputs.forEach(function (ti) {
                if (ti.value && ti.value.trim() !== "") {
                    hasValidTime = true;
                }
            });

            if (!hasValidTime) {
                alert("Please specify at least one valid daily schedule timing.");
                e.preventDefault();
                return;
            }
        });
    }

    // Appointment Form Validation (Stage 6)
    const appointmentForm = document.getElementById("appointmentForm");
    if (appointmentForm) {
        appointmentForm.addEventListener("submit", function (e) {
            const doctorNameInput = document.getElementById("doctorName");
            if (!doctorNameInput) return;

            // If readonly (completed appointment note edit), skip scheduling validation
            if (doctorNameInput.hasAttribute("readonly")) {
                return;
            }

            const doctorName = doctorNameInput.value.trim();
            const dateInput = document.getElementById("appointmentDate");
            const timeInput = document.getElementById("appointmentTime");

            if (!doctorName || doctorName.length < 2) {
                alert("Please enter the Doctor's Name (at least 2 characters).");
                doctorNameInput.focus();
                e.preventDefault();
                return;
            }

            if (!dateInput || !dateInput.value) {
                alert("Please select the Appointment Date.");
                if (dateInput) dateInput.focus();
                e.preventDefault();
                return;
            }

            if (!timeInput || !timeInput.value) {
                alert("Please select the Appointment Time.");
                if (timeInput) timeInput.focus();
                e.preventDefault();
                return;
            }

            // Reject Past Date / Time for new/rescheduled appointments
            const selectedDateStr = dateInput.value;
            const selectedTimeStr = timeInput.value;

            const selectedDateTime = new Date(selectedDateStr + "T" + selectedTimeStr);
            const now = new Date();

            if (selectedDateTime < now) {
                alert("Appointment date and time cannot be in the past.");
                dateInput.focus();
                e.preventDefault();
                return;
            }
        });
    }

    // Medical Document Upload Validation (Stage 7)
    const docUploadForm = document.getElementById("docUploadForm");
    if (docUploadForm) {
        docUploadForm.addEventListener("submit", function (e) {
            const fileInput = document.getElementById("docFile");
            if (!fileInput || !fileInput.files || fileInput.files.length === 0) {
                alert("Please select a document file to upload.");
                if (fileInput) fileInput.focus();
                e.preventDefault();
                return;
            }

            const file = fileInput.files[0];
            const maxSizeBytes = 10 * 1024 * 1024; // 10 MB

            if (file.size > maxSizeBytes) {
                alert("File size exceeds 10 MB limit. Please select a smaller file.");
                fileInput.value = "";
                fileInput.focus();
                e.preventDefault();
                return;
            }

            const allowedExtensions = ["pdf", "jpg", "jpeg", "png"];
            const fileName = file.name.toLowerCase();
            const ext = fileName.substring(fileName.lastIndexOf(".") + 1);

            if (!allowedExtensions.includes(ext)) {
                alert("Invalid file format. Only PDF, JPG, and PNG documents are allowed.");
                fileInput.value = "";
                fileInput.focus();
                e.preventDefault();
                return;
            }
        });
    }
});
