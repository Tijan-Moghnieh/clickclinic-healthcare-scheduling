const state = {
    token: localStorage.getItem("clickclinic.token"),
    user: JSON.parse(localStorage.getItem("clickclinic.user") || "null"),
    appointments: [],
    notifications: [],
    doctors: [],
    nurses: [],
    patients: [],
    nurseQueue: [],
    selectedSlot: null,
    patientMonth: new Date(),
    doctorMonth: new Date(),
    patientAvailabilityByDate: new Map(),
    doctorAvailabilityByDate: new Map(),
    doctorWeekStart: startOfWeek(new Date())
};

const $ = (selector) => document.querySelector(selector);
const $$ = (selector) => Array.from(document.querySelectorAll(selector));

function toast(message) {
    const el = $("#toast");
    if (!el) {
        return;
    }
    el.textContent = message;
    el.classList.add("show");
    window.setTimeout(() => el.classList.remove("show"), 3200);
}

async function api(path, options = {}) {
    const headers = {
        "Content-Type": "application/json",
        ...(options.headers || {})
    };
    if (state.token) {
        headers.Authorization = `Bearer ${state.token}`;
    }

    const controller = new AbortController();
    const timeout = window.setTimeout(() => controller.abort(), 12000);
    let response;
    try {
        response = await fetch(path, { ...options, headers, signal: controller.signal });
    } catch (error) {
        if (error.name === "AbortError") {
            throw new Error("Request timed out. Check that the Spring Boot app and PostgreSQL are running.");
        }
        throw new Error("Could not reach the server.");
    } finally {
        window.clearTimeout(timeout);
    }
    const text = await response.text();
    let data = null;
    try {
        data = text ? JSON.parse(text) : null;
    } catch (error) {
        data = { message: text };
    }
    if (!response.ok) {
        throw new Error(data?.message || `Request failed with status ${response.status}`);
    }
    return data;
}

function saveSession(auth) {
    state.token = auth.token;
    state.user = {
        id: auth.userId,
        name: auth.name,
        email: auth.email,
        role: auth.role
    };
    localStorage.setItem("clickclinic.token", state.token);
    localStorage.setItem("clickclinic.user", JSON.stringify(state.user));
}

function clearSession() {
    state.token = null;
    state.user = null;
    state.appointments = [];
    state.notifications = [];
    localStorage.removeItem("clickclinic.token");
    localStorage.removeItem("clickclinic.user");
}

function showView() {
    if (!$("#homeView") || !$("#dashboardView")) {
        return;
    }
    const hash = window.location.hash || "#home";
    $("#homeView").hidden = hash !== "#home";
    $("#dashboardView").hidden = hash !== "#dashboard" && hash !== "#appointments";

    if (!state.user && (hash === "#dashboard" || hash === "#appointments")) {
        $("#dashboardView").hidden = true;
        window.location.href = "/login.html";
    }
}

function renderSession() {
    $$("[data-private]").forEach((el) => {
        el.hidden = !state.user;
    });
    $$("[data-public]").forEach((el) => {
        el.hidden = !!state.user;
    });

    const title = state.user ? `Welcome, ${state.user.name}` : "Welcome";
    if ($("#welcomeTitle")) {
        $("#welcomeTitle").textContent = title;
    }
    if ($("#sessionStatus")) {
        $("#sessionStatus").textContent = state.user ? `${state.user.role} account` : "Not logged in";
    }

    if ($("#patientTools")) {
        $("#patientTools").hidden = !state.user || state.user.role !== "PATIENT";
    }
    if ($("#doctorTools")) {
        $("#doctorTools").hidden = !state.user || state.user.role !== "DOCTOR";
    }
    if ($("#nurseTools")) {
        $("#nurseTools").hidden = !state.user || state.user.role !== "NURSE";
    }

    showView();
}

function updateRoleFields() {
    const roleSelect = $("#roleSelect");
    if (!roleSelect) {
        return;
    }
    const role = roleSelect.value;
    $$("[data-role-field]").forEach((field) => {
        field.hidden = field.dataset.roleField !== role;
    });
}

function fillSelect(select, items, emptyLabel) {
    if (!select) {
        return;
    }
    select.innerHTML = "";
    if (emptyLabel) {
        select.add(new Option(emptyLabel, ""));
    }
    items.forEach((item) => {
        const detail = item.specialty || item.department || item.email;
        select.add(new Option(`${item.name} - ${detail}`, item.id));
    });
}

function fillNurseMessageSelects() {
    const recipientSelect = $("#nurseRecipientSelect");
    const appointmentSelect = $("#nurseAppointmentSelect");
    if (recipientSelect) {
        const recipients = [...state.patients, ...state.doctors];
        fillSelect(recipientSelect, recipients, "Select a patient or doctor");
    }
    if (appointmentSelect) {
        appointmentSelect.innerHTML = "";
        appointmentSelect.add(new Option("No related appointment", ""));
        state.nurseQueue.forEach((appointment) => {
            appointmentSelect.add(new Option(
                `${appointment.date} ${formatTime(appointment.time)} - ${appointment.patientName} with Dr. ${appointment.doctorName}`,
                appointment.id
            ));
        });
    }
}

function todayIso() {
    return new Date().toISOString().slice(0, 10);
}

function toIsoDate(date) {
    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, "0");
    const day = String(date.getDate()).padStart(2, "0");
    return `${year}-${month}-${day}`;
}

function monthLabel(date) {
    return date.toLocaleDateString(undefined, { month: "long", year: "numeric" });
}

function daysInMonth(monthDate) {
    const year = monthDate.getFullYear();
    const month = monthDate.getMonth();
    const first = new Date(year, month, 1);
    const days = [];
    for (let i = 0; i < first.getDay(); i += 1) {
        days.push(null);
    }
    const count = new Date(year, month + 1, 0).getDate();
    for (let day = 1; day <= count; day += 1) {
        days.push(new Date(year, month, day));
    }
    return days;
}

function startOfWeek(date) {
    const copy = new Date(date);
    copy.setHours(0, 0, 0, 0);
    copy.setDate(copy.getDate() - copy.getDay());
    return copy;
}

function addDays(date, days) {
    const copy = new Date(date);
    copy.setDate(copy.getDate() + days);
    return copy;
}

function weekDates(startDate = state.doctorWeekStart) {
    return Array.from({ length: 7 }, (_, index) => addDays(startDate, index));
}

function doctorLabel(doctor) {
    return `Dr. ${doctor.name}${doctor.specialty ? ` - ${doctor.specialty}` : ""}`;
}

function formatTime(time) {
    return time?.slice(0, 5) || "";
}

function clearSelectedSlot() {
    state.selectedSlot = null;
    if ($("#selectedDoctorId")) {
        $("#selectedDoctorId").value = "";
    }
    if ($("#selectedTime")) {
        $("#selectedTime").value = "";
    }
    if ($("#selectedSlotText")) {
        $("#selectedSlotText").textContent = "No time selected";
    }
    if ($("#bookButton")) {
        $("#bookButton").disabled = true;
    }
    $$(".time-button.selected, .old-style-slots label.selected").forEach((button) => button.classList.remove("selected"));
}

function setBookingDate(date) {
    const iso = typeof date === "string" ? date : toIsoDate(date);
    if ($("#bookingDate")) {
        $("#bookingDate").value = iso;
    }
    if ($("#selectedDateText")) {
        $("#selectedDateText").textContent = `Selected date: ${iso}`;
    }
}

function selectSlot(doctor, slot, button) {
    clearSelectedSlot();
    state.selectedSlot = { doctorId: doctor.id, doctorName: doctor.name, time: formatTime(slot.startTime) };
    $("#selectedTime").value = formatTime(slot.startTime);
    $("#selectedSlotText").textContent = `Selected: Dr. ${doctor.name} at ${formatTime(slot.startTime)}`;
    $("#bookButton").disabled = false;
    button.classList.add("selected");
}

async function renderScheduleBoard() {
    const board = $("#scheduleBoard");
    const date = $("#bookingDate")?.value;
    const doctorId = Number($("#doctorSelect")?.value || 0);
    if (!board || !state.user || state.user.role !== "PATIENT") {
        return;
    }
    clearSelectedSlot();
    if (!date) {
        board.innerHTML = `<p class="empty">Choose a date to see available times.</p>`;
        return;
    }
    if (!doctorId) {
        board.innerHTML = `<p class="empty">Choose a doctor first.</p>`;
        return;
    }

    board.innerHTML = `<p class="empty">Loading available times...</p>`;
    const doctor = state.doctors.find((item) => item.id === doctorId);
    let slots = [];
    try {
        slots = await api(`/api/doctors/${doctorId}/availability?date=${date}`);
    } catch (error) {
        board.innerHTML = `<p class="empty">Could not load available times: ${error.message}</p>`;
        return;
    }

    board.innerHTML = "";
    if (!slots.length) {
        board.innerHTML = `<p class="empty">${doctor ? doctorLabel(doctor) : "This doctor"} has no available times for this date.</p>`;
        return;
    }
    const card = document.createElement("article");
    card.className = "doctor-schedule";
    card.innerHTML = `
        <div>
            <strong>${doctor ? doctorLabel(doctor) : "Selected doctor"}</strong>
            <span class="meta">${slots.length} available time slot${slots.length === 1 ? "" : "s"}</span>
        </div>
        <div class="time-slots old-style-slots"></div>
    `;
    const grid = card.querySelector(".time-slots");
    slots.forEach((slot, index) => {
        const input = document.createElement("input");
        input.type = "radio";
        input.name = "timeChoice";
        input.id = `patient-time-${index}`;
        input.className = "time-slot-radio";
        input.value = formatTime(slot.startTime);
        const label = document.createElement("label");
        label.htmlFor = input.id;
        label.textContent = formatTime(slot.startTime);
        input.addEventListener("change", () => selectSlot(doctor, slot, label));
        grid.append(input, label);
    });
    board.append(card);
}

async function loadPatientMonthAvailability() {
    if (!state.user || state.user.role !== "PATIENT") {
        return;
    }
    const dates = daysInMonth(state.patientMonth).filter(Boolean).map(toIsoDate);
    const entries = await Promise.all(dates.map(async (date) => {
        let slots = [];
        try {
            slots = await api(`/api/doctors/availability?date=${date}`);
        } catch (error) {
            slots = [];
        }
        return [date, slots];
    }));
    state.patientAvailabilityByDate = new Map(entries);
}

async function renderPatientCalendar() {
    const calendar = $("#patientCalendar");
    if (!calendar || !state.user || state.user.role !== "PATIENT") {
        return;
    }
    $("#patientCalendarTitle").textContent = monthLabel(state.patientMonth);
    calendar.innerHTML = `<p class="empty calendar-loading">Loading calendar...</p>`;
    await loadPatientMonthAvailability();
    calendar.innerHTML = "";
    const selected = $("#bookingDate")?.value;

    daysInMonth(state.patientMonth).forEach((date) => {
        const cell = document.createElement(date ? "button" : "div");
        cell.className = "calendar-day";
        if (!date) {
            cell.classList.add("empty-day");
            calendar.append(cell);
            return;
        }

        const iso = toIsoDate(date);
        const slots = state.patientAvailabilityByDate.get(iso) || [];
        const uniqueDoctors = new Set(slots.map((slot) => slot.doctorId));
        cell.type = "button";
        cell.dataset.date = iso;
        cell.innerHTML = `
            <strong>${date.getDate()}</strong>
            <span>${slots.length ? `${uniqueDoctors.size} doctor${uniqueDoctors.size === 1 ? "" : "s"}` : "No slots"}</span>
        `;
        if (iso === selected) {
            cell.classList.add("selected");
        }
        if (slots.length) {
            cell.classList.add("has-slots");
        }
        cell.addEventListener("click", async () => {
            setBookingDate(iso);
            await renderScheduleBoard();
            await renderPatientCalendar();
        });
        calendar.append(cell);
    });
}

async function loadDoctorMonthAvailability() {
    if (!state.user || state.user.role !== "DOCTOR") {
        return;
    }
    const dates = daysInMonth(state.doctorMonth).filter(Boolean).map(toIsoDate);
    const entries = await Promise.all(dates.map(async (date) => {
        const slots = await api(`/api/doctors/${state.user.id}/availability?date=${date}`);
        return [date, slots];
    }));
    state.doctorAvailabilityByDate = new Map(entries);
}

function appointmentsByDate() {
    return state.appointments.reduce((map, appointment) => {
        if (!map.has(appointment.date)) {
            map.set(appointment.date, []);
        }
        map.get(appointment.date).push(appointment);
        return map;
    }, new Map());
}

function renderDoctorDayDetails(dateIso) {
    const details = $("#doctorDayDetails");
    if (!details) {
        return;
    }
    const slots = state.doctorAvailabilityByDate.get(dateIso) || [];
    const appointments = appointmentsByDate().get(dateIso) || [];
    const slotHtml = slots.length
        ? slots.map((slot) => `<span class="schedule-chip">${formatTime(slot.startTime)}</span>`).join("")
        : `<p class="empty">No open slots for this day.</p>`;
    const appointmentHtml = appointments.length
        ? appointments.map((appointment) => `
            <article class="list-item">
                <strong>${formatTime(appointment.time)} with ${appointment.patientName}</strong>
                <span class="meta">${appointment.status}${appointment.reason ? ` | ${appointment.reason}` : ""}</span>
            </article>
        `).join("")
        : `<p class="empty">No appointments booked for this day.</p>`;

    details.innerHTML = `
        <h3>${dateIso}</h3>
        <div class="day-detail-group">
            <strong>Available slots</strong>
            <div class="chip-row">${slotHtml}</div>
        </div>
        <div class="day-detail-group">
            <strong>Appointments</strong>
            <div class="list">${appointmentHtml}</div>
        </div>
    `;
}

async function renderDoctorCalendar() {
    const calendar = $("#doctorCalendar");
    if (!calendar || !state.user || state.user.role !== "DOCTOR") {
        return;
    }
    $("#doctorCalendarTitle").textContent = monthLabel(state.doctorMonth);
    calendar.innerHTML = `<p class="empty calendar-loading">Loading calendar...</p>`;
    await loadDoctorMonthAvailability();
    calendar.innerHTML = "";
    const appointmentMap = appointmentsByDate();

    daysInMonth(state.doctorMonth).forEach((date) => {
        const cell = document.createElement(date ? "button" : "div");
        cell.className = "calendar-day";
        if (!date) {
            cell.classList.add("empty-day");
            calendar.append(cell);
            return;
        }
        const iso = toIsoDate(date);
        const slots = state.doctorAvailabilityByDate.get(iso) || [];
        const appointments = appointmentMap.get(iso) || [];
        cell.type = "button";
        cell.innerHTML = `
            <strong>${date.getDate()}</strong>
            <span>${slots.length} open</span>
            <span>${appointments.length} booked</span>
        `;
        if (slots.length) {
            cell.classList.add("has-slots");
        }
        if (appointments.length) {
            cell.classList.add("has-appointments");
        }
        cell.addEventListener("click", () => renderDoctorDayDetails(iso));
        calendar.append(cell);
    });
}

function halfHourTimes() {
    const times = [];
    for (let hour = 9; hour < 17; hour += 1) {
        times.push(`${String(hour).padStart(2, "0")}:00`);
        times.push(`${String(hour).padStart(2, "0")}:30`);
    }
    return times;
}

async function renderDoctorSlotGrid() {
    const grid = $("#doctorSlotGrid");
    if (!grid || !state.user || state.user.role !== "DOCTOR") {
        return;
    }
    const dates = weekDates();
    $("#doctorWeekTitle").textContent = `${toIsoDate(dates[0])} to ${toIsoDate(dates[6])}`;
    grid.innerHTML = `<p class="empty">Loading weekly schedule...</p>`;
    const availabilityEntries = await Promise.all(dates.map(async (date) => {
        const iso = toIsoDate(date);
        const slots = await api(`/api/doctors/${state.user.id}/availability?date=${iso}`);
        return [iso, slots];
    }));
    const availabilityMap = new Map(availabilityEntries);
    const appointmentMap = appointmentsByDate();

    grid.innerHTML = "";
    dates.forEach((date) => {
        const iso = toIsoDate(date);
        const column = document.createElement("section");
        column.className = "slot-column";
        column.innerHTML = `
            <strong>${date.toLocaleDateString(undefined, { weekday: "short" })}</strong>
            <span class="meta">${iso}</span>
        `;
        halfHourTimes().forEach((time) => {
            const slot = (availabilityMap.get(iso) || []).find((item) => formatTime(item.startTime) === time);
            const booked = (appointmentMap.get(iso) || []).find((item) => formatTime(item.time) === time && item.status !== "CANCELLED");
            const button = document.createElement("button");
            button.type = "button";
            button.className = "doctor-time-slot";
            button.textContent = time;
            if (slot) {
                button.classList.add("available");
            }
            if (booked) {
                button.classList.add("booked");
                button.textContent = `${time} booked`;
                button.disabled = true;
            }
            button.addEventListener("click", () => toggleDoctorSlot(iso, time, Boolean(slot)));
            column.append(button);
        });
        grid.append(column);
    });
}

async function toggleDoctorSlot(date, time, isAvailable) {
    try {
        if (isAvailable) {
            await api("/api/doctors/availability/slot", {
                method: "DELETE",
                body: JSON.stringify({ date, time })
            });
            toast("Availability removed.");
        } else {
            await api("/api/doctors/availability/slot", {
                method: "POST",
                body: JSON.stringify({ date, time })
            });
            toast("Availability added.");
        }
        await refreshDashboard();
    } catch (error) {
        toast(error.message);
    }
}

function renderAppointments() {
    if (!$("#appointmentCount") || !$("#appointmentsList")) {
        return;
    }
    $("#appointmentCount").textContent = state.appointments.length;
    const list = $("#appointmentsList");
    list.innerHTML = "";
    if (!state.appointments.length) {
        list.innerHTML = `<p class="empty">No appointments yet.</p>`;
        return;
    }

    state.appointments.forEach((appointment) => {
        const item = document.createElement("article");
        item.className = "list-item";
        item.innerHTML = `
            <strong>${appointment.date} at ${appointment.time}</strong>
            <span class="meta">Patient: ${appointment.patientName} | Doctor: Dr. ${appointment.doctorName}</span>
            <span class="meta">Status: ${appointment.status}${appointment.nurseName ? ` | Nurse: ${appointment.nurseName}` : ""}</span>
            ${appointment.reason ? `<span>${appointment.reason}</span>` : ""}
            <div class="item-actions"></div>
        `;

        const actions = item.querySelector(".item-actions");
        if (appointment.status !== "CANCELLED" && appointment.status !== "COMPLETED") {
            const cancel = document.createElement("button");
            cancel.className = "small-button danger";
            cancel.textContent = "Cancel";
            cancel.addEventListener("click", () => cancelAppointment(appointment.id));
            actions.append(cancel);
        }
        if (state.user?.role === "NURSE" && appointment.status === "SCHEDULED") {
            const checkIn = document.createElement("button");
            checkIn.className = "small-button";
            checkIn.textContent = "Check in";
            checkIn.addEventListener("click", () => checkInAppointment(appointment.id));
            actions.append(checkIn);
        }
        if (state.user?.role === "DOCTOR" && appointment.status !== "COMPLETED") {
            const complete = document.createElement("button");
            complete.className = "small-button";
            complete.textContent = "Complete";
            complete.addEventListener("click", () => completeAppointment(appointment.id));
            actions.append(complete);
        }

        list.append(item);
    });
}

function renderNotifications() {
    if (!$("#notificationCount") || !$("#notificationsList")) {
        return;
    }
    $("#notificationCount").textContent = state.notifications.length;
    const list = $("#notificationsList");
    list.innerHTML = "";
    if (!state.notifications.length) {
        list.innerHTML = `<p class="empty">No notifications yet.</p>`;
        return;
    }

    state.notifications.forEach((notification) => {
        const item = document.createElement("article");
        item.className = "list-item";
        item.innerHTML = `
            <strong>${notification.read ? "Read" : "Unread"}</strong>
            <span>${notification.message}</span>
            <span class="meta">${new Date(notification.createdAt).toLocaleString()}</span>
            ${notification.read ? "" : `<div class="item-actions"><button class="small-button">Mark read</button></div>`}
        `;
        const button = item.querySelector("button");
        if (button) {
            button.addEventListener("click", () => markNotificationRead(notification.id));
        }
        list.append(item);
    });
    renderPatientNotifications();
}

function renderPatientNotifications() {
    const list = $("#patientNotificationsList");
    if (!list || !state.user || state.user.role !== "PATIENT") {
        return;
    }
    list.innerHTML = "";
    if (!state.notifications.length) {
        list.innerHTML = `<p class="empty">No care notifications yet.</p>`;
        return;
    }
    state.notifications.forEach((notification) => {
        const item = document.createElement("article");
        item.className = "list-item";
        item.innerHTML = `
            <strong>${notification.read ? "Read" : "Unread"}</strong>
            <span>${notification.message}</span>
            <span class="meta">${new Date(notification.createdAt).toLocaleString()}</span>
            ${notification.read ? "" : `<div class="item-actions"><button class="small-button">Mark read</button></div>`}
        `;
        const button = item.querySelector("button");
        if (button) {
            button.addEventListener("click", () => markNotificationRead(notification.id));
        }
        list.append(item);
    });
}

function renderNurseQueue() {
    const list = $("#nurseQueueList");
    if (!list || !state.user || state.user.role !== "NURSE") {
        return;
    }
    list.innerHTML = "";
    if (!state.nurseQueue.length) {
        list.innerHTML = `<p class="empty">No patients in the queue yet.</p>`;
        return;
    }

    state.nurseQueue.forEach((appointment) => {
        const item = document.createElement("article");
        item.className = "nurse-queue-item";
        item.innerHTML = `
            <div>
                <strong>${appointment.patientName}</strong>
                <span class="meta">${appointment.date} at ${formatTime(appointment.time)} with Dr. ${appointment.doctorName}</span>
                <span class="meta">Status: ${appointment.status}${appointment.nurseName ? ` | Nurse: ${appointment.nurseName}` : " | Unassigned"}</span>
                ${appointment.reason ? `<p>${appointment.reason}</p>` : ""}
            </div>
            <div class="item-actions"></div>
        `;
        const actions = item.querySelector(".item-actions");
        if (appointment.status === "SCHEDULED") {
            const checkIn = document.createElement("button");
            checkIn.className = "small-button";
            checkIn.textContent = "Check in patient";
            checkIn.addEventListener("click", () => checkInAppointment(appointment.id));
            actions.append(checkIn);
        }
        const messagePatient = document.createElement("button");
        messagePatient.className = "small-button";
        messagePatient.textContent = "Message patient";
        messagePatient.addEventListener("click", () => prefillNurseMessage(appointment.patientId, appointment.id));
        actions.append(messagePatient);

        const messageDoctor = document.createElement("button");
        messageDoctor.className = "small-button";
        messageDoctor.textContent = "Message doctor";
        messageDoctor.addEventListener("click", () => prefillNurseMessage(appointment.doctorId, appointment.id));
        actions.append(messageDoctor);
        list.append(item);
    });
}

function prefillNurseMessage(recipientId, appointmentId) {
    if ($("#nurseRecipientSelect")) {
        $("#nurseRecipientSelect").value = String(recipientId);
    }
    if ($("#nurseAppointmentSelect")) {
        $("#nurseAppointmentSelect").value = String(appointmentId);
    }
    $("#nurseMessageForm textarea[name='message']")?.focus();
}

async function loadUsers() {
    const [doctors, nurses, patients] = await Promise.all([
        api("/api/users?role=DOCTOR"),
        api("/api/users?role=NURSE"),
        api("/api/users?role=PATIENT")
    ]);
    state.doctors = doctors;
    state.nurses = nurses;
    state.patients = patients;
    if ($("#doctorCount")) {
        $("#doctorCount").textContent = doctors.length;
    }
    fillSelect($("#doctorSelect"), doctors, "Select a doctor");
    fillSelect($("#nurseSelect"), nurses, "No nurse required");
    fillSelect($("#patientSelect"), patients, "Select a patient");
    await renderScheduleBoard();
}

async function refreshDashboard() {
    if (!$("#dashboardView")) {
        renderSession();
        return;
    }
    if (!state.user) {
        renderSession();
        return;
    }

    try {
        await loadUsers();
        state.appointments = await api("/api/appointments/me");
        state.notifications = await api("/api/notifications/me");
        state.nurseQueue = state.user.role === "NURSE" ? await api("/api/appointments/nurse/queue") : [];
        renderAppointments();
        renderNotifications();
        renderNurseQueue();
        fillNurseMessageSelects();
        await renderPatientCalendar();
        await renderDoctorCalendar();
        await renderDoctorSlotGrid();
        renderSession();
    } catch (error) {
        toast(error.message);
    }
}

async function cancelAppointment(id) {
    try {
        await api(`/api/appointments/${id}/cancel`, { method: "PATCH" });
        toast("Appointment cancelled.");
        await refreshDashboard();
    } catch (error) {
        toast(error.message);
    }
}

async function checkInAppointment(id) {
    try {
        await api(`/api/appointments/${id}/check-in`, { method: "PATCH" });
        toast("Patient checked in.");
        await refreshDashboard();
    } catch (error) {
        toast(error.message);
    }
}

async function refreshNurseQueue() {
    if (!state.user || state.user.role !== "NURSE") {
        return;
    }
    try {
        state.nurseQueue = await api("/api/appointments/nurse/queue");
        renderNurseQueue();
        fillNurseMessageSelects();
        toast("Queue refreshed.");
    } catch (error) {
        toast(error.message);
    }
}

async function completeAppointment(id) {
    const notes = window.prompt("Add completion notes:", "");
    try {
        await api(`/api/appointments/${id}/complete`, {
            method: "PATCH",
            body: JSON.stringify({ notes })
        });
        toast("Appointment completed.");
        await refreshDashboard();
    } catch (error) {
        toast(error.message);
    }
}

async function markNotificationRead(id) {
    try {
        await api(`/api/notifications/${id}/read`, { method: "PATCH" });
        await refreshDashboard();
    } catch (error) {
        toast(error.message);
    }
}

async function refreshNotificationsOnly() {
    if (!state.user) {
        return;
    }
    try {
        state.notifications = await api("/api/notifications/me");
        renderNotifications();
        toast("Notifications refreshed.");
    } catch (error) {
        toast(error.message);
    }
}

function reportLabel(key) {
    return key
        .replace(/([A-Z])/g, " $1")
        .replace(/^./, (letter) => letter.toUpperCase());
}

async function renderDoctorReports() {
    const grid = $("#doctorReportGrid");
    if (!grid || !state.user || state.user.role !== "DOCTOR") {
        return;
    }
    grid.innerHTML = `<p class="empty">Loading reports...</p>`;
    try {
        const report = await api("/api/reports/doctor");
        grid.innerHTML = "";
        Object.entries(report).forEach(([key, value]) => {
            const card = document.createElement("article");
            card.className = "report-card";
            card.innerHTML = `
                <span>${value}</span>
                <small>${reportLabel(key)}</small>
            `;
            grid.append(card);
        });
    } catch (error) {
        grid.innerHTML = `<p class="empty">${error.message}</p>`;
    }
}

function showDoctorPanel(panel) {
    const schedulePanel = $("#doctorSchedulePanel");
    const reportsPanel = $("#doctorReportsPanel");
    if (!schedulePanel || !reportsPanel) {
        return;
    }
    const showingReports = panel === "reports";
    schedulePanel.hidden = showingReports;
    reportsPanel.hidden = !showingReports;
    $("#doctorScheduleTab")?.classList.toggle("active", !showingReports);
    $("#doctorReportsTab")?.classList.toggle("active", showingReports);
    if (showingReports) {
        renderDoctorReports();
    }
}

$("#loginForm")?.addEventListener("submit", async (event) => {
    event.preventDefault();
    const formElement = event.currentTarget;
    const form = new FormData(formElement);
    try {
        const auth = await api("/api/auth/login", {
            method: "POST",
            body: JSON.stringify(Object.fromEntries(form))
        });
        saveSession(auth);
        toast("Logged in.");
        window.location.href = "/#dashboard";
    } catch (error) {
        toast(error.message);
    }
});

$("#registerForm")?.addEventListener("submit", async (event) => {
    event.preventDefault();
    const formElement = event.currentTarget;
    const raw = Object.fromEntries(new FormData(formElement));
    const payload = Object.fromEntries(Object.entries(raw).filter(([, value]) => value !== ""));
    if (!isStrongPassword(payload.password)) {
        toast("Password must include uppercase, lowercase, number, and special character.");
        return;
    }
    if (payload.password !== payload.confirmPassword) {
        toast("Passwords do not match.");
        return;
    }
    try {
        const auth = await api("/api/auth/register", {
            method: "POST",
            body: JSON.stringify(payload)
        });
        saveSession(auth);
        toast("Account created.");
        window.location.href = "/#dashboard";
    } catch (error) {
        toast(error.message);
    }
});

$("#appointmentForm")?.addEventListener("submit", async (event) => {
    event.preventDefault();
    const formElement = event.currentTarget;
    const form = Object.fromEntries(new FormData(formElement));
    const payload = {
        doctorId: Number(form.doctorId),
        nurseId: form.nurseId ? Number(form.nurseId) : null,
        date: form.date,
        time: form.time,
        durationMinutes: 30,
        reason: form.reason
    };
    if (!payload.doctorId || !payload.time) {
        toast("Choose an available doctor time first.");
        return;
    }

    try {
        await api("/api/appointments", {
            method: "POST",
            body: JSON.stringify(payload)
        });
        formElement.reset();
        if ($("#bookingDate")) {
            $("#bookingDate").value = todayIso();
            setBookingDate(todayIso());
        }
        clearSelectedSlot();
        toast("Appointment booked.");
        await refreshDashboard();
    } catch (error) {
        toast(error.message);
    }
});

$("#availabilityForm")?.addEventListener("submit", async (event) => {
    event.preventDefault();
    const formElement = event.currentTarget;
    const payload = Object.fromEntries(new FormData(formElement));
    try {
        await api("/api/doctors/availability", {
            method: "POST",
            body: JSON.stringify(payload)
        });
        formElement.reset();
        toast("Availability added as 30-minute time slots.");
        await refreshDashboard();
    } catch (error) {
        toast(error.message);
    }
});

$("#recordForm")?.addEventListener("submit", async (event) => {
    event.preventDefault();
    const formElement = event.currentTarget;
    const form = Object.fromEntries(new FormData(formElement));
    const payload = {
        patientId: Number(form.patientId),
        diagnosis: form.diagnosis,
        treatment: form.treatment,
        notes: form.notes
    };
    try {
        await api("/api/medical-records", {
            method: "POST",
            body: JSON.stringify(payload)
        });
        formElement.reset();
        toast("Medical record created.");
    } catch (error) {
        toast(error.message);
    }
});

$("#nurseMessageForm")?.addEventListener("submit", async (event) => {
    event.preventDefault();
    const formElement = event.currentTarget;
    const form = Object.fromEntries(new FormData(formElement));
    const payload = {
        recipientId: Number(form.recipientId),
        appointmentId: form.appointmentId ? Number(form.appointmentId) : null,
        message: form.message
    };
    try {
        await api("/api/notifications", {
            method: "POST",
            body: JSON.stringify(payload)
        });
        formElement.reset();
        fillNurseMessageSelects();
        toast("Notification sent.");
        await refreshDashboard();
    } catch (error) {
        toast(error.message);
    }
});

$("#logoutButton")?.addEventListener("click", () => {
    clearSession();
    renderSession();
    renderAppointments();
    renderNotifications();
    window.location.hash = "#home";
    toast("Logged out.");
});

$("#refreshButton")?.addEventListener("click", refreshDashboard);
$("#refreshNurseQueueButton")?.addEventListener("click", refreshNurseQueue);
$("#refreshPatientNotificationsButton")?.addEventListener("click", refreshNotificationsOnly);
$("#roleSelect")?.addEventListener("change", updateRoleFields);
$("#bookingDate")?.addEventListener("change", renderScheduleBoard);
$("#doctorSelect")?.addEventListener("change", renderScheduleBoard);
$("#patientPrevMonth")?.addEventListener("click", async () => {
    state.patientMonth = new Date(state.patientMonth.getFullYear(), state.patientMonth.getMonth() - 1, 1);
    await renderPatientCalendar();
});
$("#patientNextMonth")?.addEventListener("click", async () => {
    state.patientMonth = new Date(state.patientMonth.getFullYear(), state.patientMonth.getMonth() + 1, 1);
    await renderPatientCalendar();
});
$("#doctorPrevMonth")?.addEventListener("click", async () => {
    state.doctorMonth = new Date(state.doctorMonth.getFullYear(), state.doctorMonth.getMonth() - 1, 1);
    await renderDoctorCalendar();
});
$("#doctorNextMonth")?.addEventListener("click", async () => {
    state.doctorMonth = new Date(state.doctorMonth.getFullYear(), state.doctorMonth.getMonth() + 1, 1);
    await renderDoctorCalendar();
});
$("#doctorPrevWeek")?.addEventListener("click", async () => {
    state.doctorWeekStart = addDays(state.doctorWeekStart, -7);
    await renderDoctorSlotGrid();
});
$("#doctorNextWeek")?.addEventListener("click", async () => {
    state.doctorWeekStart = addDays(state.doctorWeekStart, 7);
    await renderDoctorSlotGrid();
});
$("#doctorScheduleTab")?.addEventListener("click", () => showDoctorPanel("schedule"));
$("#doctorReportsTab")?.addEventListener("click", () => showDoctorPanel("reports"));
$("#refreshReportsButton")?.addEventListener("click", renderDoctorReports);
window.addEventListener("hashchange", showView);

function isStrongPassword(password = "") {
    return password.length >= 8
        && /[a-z]/.test(password)
        && /[A-Z]/.test(password)
        && /\d/.test(password)
        && /[^A-Za-z0-9]/.test(password);
}

function renderPasswordRules() {
    const password = $("#passwordInput")?.value || "";
    const rules = {
        length: password.length >= 8,
        lower: /[a-z]/.test(password),
        upper: /[A-Z]/.test(password),
        number: /\d/.test(password),
        special: /[^A-Za-z0-9]/.test(password)
    };
    Object.entries(rules).forEach(([rule, passed]) => {
        const el = $(`[data-rule="${rule}"]`);
        if (el) {
            el.dataset.valid = String(passed);
        }
    });
}

$("#passwordInput")?.addEventListener("input", renderPasswordRules);

updateRoleFields();
renderPasswordRules();
if ($("#bookingDate")) {
    setBookingDate($("#bookingDate").value || todayIso());
}
renderSession();
refreshDashboard();
