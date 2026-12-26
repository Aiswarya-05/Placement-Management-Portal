
import { useEffect, useState } from "react";

import {
    PieChart,
    Pie,
    Cell,
    Tooltip,
    Legend,
    ResponsiveContainer,
    BarChart,
    Bar,
    XAxis,
    YAxis,
    CartesianGrid
} from "recharts";

import "./AdminDashboard.css";
import { CompaniesPage, JobsPage, PlacementsPage, StudentsPage } from "./admin/AdminPages";
import { API_URL, handleUnauthorized } from "./admin/api";

const STATUSES = [
    "APPLIED",
    "UNDER_REVIEW",
    "SHORTLISTED",
    "SELECTED",
    "REJECTED"
];

const ALLOWED_TRANSITIONS = {
    APPLIED: ["UNDER_REVIEW", "SHORTLISTED", "REJECTED"],
    UNDER_REVIEW: ["SHORTLISTED", "SELECTED", "REJECTED"],
    SHORTLISTED: ["SELECTED", "REJECTED"],
    SELECTED: [],
    REJECTED: []
};

const CHART_COLORS = [
    "#64748b",
    "#f59e0b",
    "#3b82f6",
    "#16a34a",
    "#dc2626"
];

function AdminDashboard() {

    // ==============================
    // 1. STATES
    // ==============================

    const [applications, setApplications] = useState([]);

    const [dashboardStats, setDashboardStats] = useState({
        totalStudents: 0,
        totalCompanies: 0,
        totalJobs: 0,
        totalApplications: 0,
        shortlisted: 0,
        selected: 0,
        rejected: 0
    });

    const [loading, setLoading] = useState(true);
    const [statsLoading, setStatsLoading] = useState(true);

    const [error, setError] = useState("");
    const [notice, setNotice] = useState("");
    const [statsError, setStatsError] = useState("");

    const [updatingId, setUpdatingId] = useState(null);

    const [selectedStatuses, setSelectedStatuses] = useState({});

    const [appFilters, setAppFilters] = useState({
        keyword: "",
        status: ""
    });
    const [viewingApplication, setViewingApplication] = useState(null);

    const [activePage, setActivePage] = useState("Dashboard");

    const menuItems = [
        ["Dashboard", "📊"],
        ["Students", "♙"],
        ["Companies", "▣"],
        ["Jobs", "▤"],
        ["Placements", "◈"]
    ];

    // ==============================
    // 2. AUTHENTICATION
    // ==============================

    const getToken = () => {
        return localStorage.getItem("token");
    };

    const getHeaders = () => ({
        "Authorization": `Bearer ${getToken()}`,
        "Content-Type": "application/json"
    });

    const readError = async (response, fallback) => {
        const text = await response.text();

        try {
            const data = JSON.parse(text);
            return data.message || data.error || fallback;
        } catch {
            return text || fallback;
        }
    };

    const handleLogout = () => {
        localStorage.removeItem("token");
        window.location.reload();
    };

    // ==============================
    // 3. APPLICATION STATUS CHART DATA
    // ==============================

    const chartData = STATUSES.map(status => ({
        name: status.replace("_", " "),
        value: applications.filter(
            application =>
                (application.status || "APPLIED") === status
        ).length
    }));

    // ==============================
    // 4. COMPANY-WISE ANALYTICS
    // ==============================

    const companyAnalytics = Object.values(
        applications.reduce((acc, application) => {

            const company =
                application.companyName || "Unknown";

            if (!acc[company]) {
                acc[company] = {
                    company: company,
                    applications: 0,
                    selected: 0
                };
            }

            acc[company].applications++;

            if (application.status === "SELECTED") {
                acc[company].selected++;
            }

            return acc;

        }, {})
    );

    // ==============================
    // 5. FETCH DASHBOARD STATISTICS
    // ==============================

    const fetchDashboardStats = async () => {

        try {
            setStatsLoading(true);
            setStatsError("");

            const response = await fetch(
                `${API_URL}/api/admin/dashboard`,
                {
                    method: "GET",
                    headers: getHeaders()
                }
            );

            if (response.status === 401) {
                handleUnauthorized();
                return;
            }

            if (!response.ok) {
                throw new Error(
                    await readError(
                        response,
                        `Failed to fetch dashboard statistics: ${response.status}`
                    )
                );
            }

            const data = await response.json();

            setDashboardStats(data);

        } catch (err) {
            setStatsError(err.message);
        } finally {
            setStatsLoading(false);
        }
    };

    // ==============================
    // 6. FETCH ALL APPLICATIONS
    // ==============================

    const fetchApplications = async (filters = appFilters) => {

        try {
            setLoading(true);
            setError("");

            const params = new URLSearchParams();
            if (filters.keyword.trim()) params.set("keyword", filters.keyword.trim());
            if (filters.status) params.set("status", filters.status);
            const query = params.toString();

            const response = await fetch(
                `${API_URL}/api/admin/applications${query ? `?${query}` : ""}`,
                {
                    method: "GET",
                    headers: getHeaders()
                }
            );

            if (response.status === 401) {
                handleUnauthorized();
                return;
            }

            if (!response.ok) {
                throw new Error(
                    await readError(
                        response,
                        `Failed to fetch applications: ${response.status}`
                    )
                );
            }

            const data = await response.json();

            setApplications(data);

            const initialStatuses = {};

            data.forEach(application => {
                initialStatuses[application.id] =
                    application.status || "APPLIED";
            });

            setSelectedStatuses(initialStatuses);

        } catch (err) {
            setError(err.message);
        } finally {
            setLoading(false);
        }
    };

    // ==============================
    // 7. REFRESH DASHBOARD
    // ==============================

    const refreshDashboard = () => {
        setNotice("");
        fetchApplications(appFilters);
        fetchDashboardStats();
    };

    const handleApplicationSearch = (event) => {
        event.preventDefault();
        fetchApplications(appFilters);
    };

    const handleClearApplicationFilters = () => {
        const cleared = { keyword: "", status: "" };
        setAppFilters(cleared);
        fetchApplications(cleared);
    };

    // ==============================
    // 8. UPDATE APPLICATION STATUS
    // ==============================

    const updateStatus = async (applicationId) => {

        const newStatus = selectedStatuses[applicationId];

        if (!newStatus) {
            setError("Please select an application status.");
            return;
        }

        try {
            setUpdatingId(applicationId);
            setError("");
            setNotice("");

            const response = await fetch(
                `${API_URL}/api/admin/applications/${applicationId}/status`,
                {
                    method: "PUT",
                    headers: getHeaders(),

                    body: JSON.stringify({
                        status: newStatus
                    })
                }
            );

            if (response.status === 401) {
                handleUnauthorized();
                return;
            }

            if (!response.ok) {
                throw new Error(
                    await readError(response, "Status update failed")
                );
            }

            const updatedApplication = await response.json();

            // Update application table and charts
            setApplications(previous =>
                previous.map(application =>
                    application.id === applicationId
                        ? updatedApplication
                        : application
                )
            );
            setSelectedStatuses(previous => ({
                ...previous,
                [applicationId]: updatedApplication.status || newStatus
            }));
            if (viewingApplication?.id === applicationId) {
                setViewingApplication(updatedApplication);
            }

            // Refresh dashboard statistics
            await fetchDashboardStats();

            setNotice("Application status updated successfully.");

        } catch (err) {
            setError(err.message);
        } finally {
            setUpdatingId(null);
        }
    };

    // ==============================
    // 9. LOAD DASHBOARD
    // ==============================

    useEffect(() => {
        if (activePage !== "Dashboard") return;
        let active = true;
        const headers = {
            "Authorization": `Bearer ${localStorage.getItem("token")}`,
            "Content-Type": "application/json"
        };

        const loadDashboard = async () => {
            try {
                const [appsRes, statsRes] = await Promise.all([
                    fetch(`${API_URL}/api/admin/applications`, { method: "GET", headers }),
                    fetch(`${API_URL}/api/admin/dashboard`, { method: "GET", headers })
                ]);

                if (appsRes.status === 401 || statsRes.status === 401) {
                    handleUnauthorized();
                    return;
                }

                if (!appsRes.ok) {
                    throw new Error(await readError(appsRes, `Failed to fetch applications: ${appsRes.status}`));
                }
                const appsData = await appsRes.json();
                if (active) {
                    setApplications(appsData);
                    const initialStatuses = {};
                    appsData.forEach(application => {
                        initialStatuses[application.id] = application.status || "APPLIED";
                    });
                    setSelectedStatuses(initialStatuses);
                    setError("");
                }

                if (!statsRes.ok) {
                    throw new Error(await readError(statsRes, `Failed to fetch dashboard statistics: ${statsRes.status}`));
                }
                const statsData = await statsRes.json();
                if (active) {
                    setDashboardStats(statsData);
                    setStatsError("");
                }
            } catch (err) {
                if (active) {
                    setError(err.message);
                }
            } finally {
                if (active) {
                    setLoading(false);
                    setStatsLoading(false);
                }
            }
        };

        loadDashboard();
        return () => {
            active = false;
        };
    }, [activePage]);

    // ==============================
    // 10. STATUS CSS CLASS
    // ==============================

    const getStatusClass = (status) => {
        return (status || "APPLIED").toLowerCase();
    };

    // ==============================
    // 11. LOADING SCREEN
    // ==============================

    // ==============================
    // 12. MAIN DASHBOARD UI
    // ==============================

    return (

        <div className="admin-layout">

            {/* SIDEBAR */}

            <aside className="admin-sidebar">

                <div className="admin-brand">

                    <div className="admin-brand-icon">
                        🎓
                    </div>

                    <span>Placement Portal</span>

                </div>

                <p className="admin-menu-heading">
                    MAIN MENU
                </p>

                {menuItems.map(([name, icon]) => (
                    <button
                        key={name}
                        type="button"
                        className={`admin-nav-item ${activePage === name ? "active" : ""}`}
                        aria-current={activePage === name ? "page" : undefined}
                        onClick={() => setActivePage(name)}
                    >
                        <span>{icon}</span>
                        {name}
                    </button>
                ))}

                <div className="admin-sidebar-bottom">

                    <button onClick={handleLogout}>
                        🚪 Logout
                    </button>

                </div>

            </aside>

            {/* MAIN CONTENT */}

            <main className="admin-main">

                {/* TOPBAR */}

                <header className="admin-topbar">

                    <div>

                        <h2>{activePage}</h2>

                        <p>
                            Manage students, companies, jobs, placements, and applications
                        </p>

                    </div>

                    <div className="admin-profile">

                        <div className="admin-avatar">
                            A
                        </div>

                        <span>Administrator</span>

                    </div>

                </header>

                {/* DASHBOARD CONTENT */}

                <section className="admin-content">

                    {activePage === "Students" && <StudentsPage />}
                    {activePage === "Companies" && <CompaniesPage />}
                    {activePage === "Jobs" && <JobsPage />}
                    {activePage === "Placements" && <PlacementsPage />}

                    {activePage === "Dashboard" && loading && (
                        <div className="admin-loading">
                            Loading Admin Dashboard...
                        </div>
                    )}

                    {activePage === "Dashboard" && !loading && (
                    <>

                    {/* WELCOME */}

                    <div className="admin-welcome">

                        <p>OVERVIEW</p>

                        <h1>Welcome, Admin! 👋</h1>

                        <span>
                            Here's what's happening in your placement portal.
                        </span>

                    </div>

                    {/* ERROR MESSAGES */}

                    {notice && (
                        <div className="admin-success">
                            {notice}
                        </div>
                    )}

                    {error && (
                        <div className="admin-error">
                            {error}
                        </div>
                    )}

                    {statsError && (
                        <div className="admin-error">
                            Dashboard statistics: {statsError}
                        </div>
                    )}

                    {/* DASHBOARD STATISTICS */}

                    <div className="admin-stats-grid">

                        <div className="admin-stat-card">
                            <p>Total Students</p>
                            <h2>
                                {statsLoading ? "..." : dashboardStats.totalStudents}
                            </h2>
                        </div>

                        <div className="admin-stat-card">
                            <p>Total Companies</p>
                            <h2>
                                {statsLoading ? "..." : dashboardStats.totalCompanies}
                            </h2>
                        </div>

                        <div className="admin-stat-card">
                            <p>Total Jobs</p>
                            <h2>
                                {statsLoading ? "..." : dashboardStats.totalJobs}
                            </h2>
                        </div>

                        <div className="admin-stat-card">
                            <p>Total Applications</p>
                            <h2>
                                {statsLoading ? "..." : dashboardStats.totalApplications}
                            </h2>
                        </div>

                        <div className="admin-stat-card">
                            <p>Shortlisted</p>
                            <h2>
                                {statsLoading ? "..." : dashboardStats.shortlisted}
                            </h2>
                        </div>

                        <div className="admin-stat-card">
                            <p>Selected</p>
                            <h2>
                                {statsLoading ? "..." : dashboardStats.selected}
                            </h2>
                        </div>

                        <div className="admin-stat-card">
                            <p>Rejected</p>
                            <h2>
                                {statsLoading ? "..." : dashboardStats.rejected}
                            </h2>
                        </div>

                    </div>

                    {/* APPLICATION STATUS PIE CHART */}

                    <div className="admin-chart-card">

                        <div className="admin-chart-header">

                            <div>

                                <h2>
                                    Application Status Overview
                                </h2>

                                <p>
                                    Track student application progress
                                </p>

                            </div>

                            <span className="admin-chart-total">
                                Total: {applications.length}
                            </span>

                        </div>

                        <div className="admin-chart-container">

                            {applications.length === 0 ? (

                                <p className="admin-chart-empty">
                                    No application data available.
                                </p>

                            ) : (

                                <ResponsiveContainer
                                    width="100%"
                                    height={320}
                                >

                                    <PieChart>

                                        <Pie
                                            data={chartData}
                                            dataKey="value"
                                            nameKey="name"
                                            cx="50%"
                                            cy="50%"
                                            outerRadius={105}
                                            innerRadius={65}
                                            paddingAngle={3}
                                            label={({ percent }) =>
                                                `${(percent * 100).toFixed(0)}%`
                                            }
                                        >

                                            {chartData.map((entry, index) => (

                                                <Cell
                                                    key={entry.name}
                                                    fill={CHART_COLORS[index]}
                                                />

                                            ))}

                                        </Pie>

                                        <Tooltip />

                                        <Legend
                                            verticalAlign="bottom"
                                        />

                                    </PieChart>

                                </ResponsiveContainer>

                            )}

                        </div>

                    </div>

                    {/* COMPANY-WISE PLACEMENT ANALYTICS */}

                    <div className="admin-chart-card">

                        <div className="admin-chart-header">

                            <div>

                                <h2>
                                    Company-wise Placement Analytics
                                </h2>

                                <p>
                                    Compare applications and selected students
                                </p>

                            </div>

                        </div>

                        <div className="admin-chart-container">

                            {companyAnalytics.length === 0 ? (

                                <p className="admin-chart-empty">
                                    No company analytics available.
                                </p>

                            ) : (

                                <ResponsiveContainer
                                    width="100%"
                                    height={340}
                                >

                                    <BarChart
                                        data={companyAnalytics}
                                        margin={{
                                            top: 20,
                                            right: 20,
                                            left: 0,
                                            bottom: 10
                                        }}
                                    >

                                        <CartesianGrid
                                            strokeDasharray="3 3"
                                        />

                                        <XAxis
                                            dataKey="company"
                                        />

                                        <YAxis
                                            allowDecimals={false}
                                        />

                                        <Tooltip />

                                        <Legend />

                                        <Bar
                                            dataKey="applications"
                                            fill="#3b82f6"
                                            name="Applications"
                                            radius={[5, 5, 0, 0]}
                                        />

                                        <Bar
                                            dataKey="selected"
                                            fill="#16a34a"
                                            name="Selected"
                                            radius={[5, 5, 0, 0]}
                                        />

                                    </BarChart>

                                </ResponsiveContainer>

                            )}

                        </div>

                    </div>

                    {/* STUDENT APPLICATIONS TABLE */}

                    <div className="admin-table-card">

                        <div className="admin-table-header">

                            <div>

                                <h2>Student Applications</h2>

                                <p>
                                    View and manage student job applications
                                </p>

                            </div>

                            <button
                                className="admin-refresh-button"
                                onClick={refreshDashboard}
                                disabled={statsLoading || loading}
                            >
                                ↻ Refresh
                            </button>

                        </div>

                        <form className="admin-filter-bar" onSubmit={handleApplicationSearch}>
                            <input
                                type="search"
                                aria-label="Search applications"
                                placeholder="Search student, email, job, or company..."
                                value={appFilters.keyword}
                                onChange={(e) => setAppFilters({ ...appFilters, keyword: e.target.value })}
                            />
                            <select
                                aria-label="Filter applications by status"
                                value={appFilters.status}
                                onChange={(e) => setAppFilters({ ...appFilters, status: e.target.value })}
                            >
                                <option value="">All statuses</option>
                                {STATUSES.map(status => (
                                    <option key={status} value={status}>{status}</option>
                                ))}
                            </select>
                            <button className="admin-refresh-button" type="submit" disabled={loading}>Search</button>
                            <button className="admin-secondary-button" type="button" onClick={handleClearApplicationFilters} disabled={loading}>Clear</button>
                            <span className="admin-filter-count">
                                {applications.length} application{applications.length === 1 ? "" : "s"}
                            </span>
                        </form>

                        {viewingApplication && (
                            <div className="admin-detail-card">
                                <div className="admin-detail-header">
                                    <h3>Application #{viewingApplication.id} — {viewingApplication.studentName}</h3>
                                    <div className="admin-action-cell">
                                        <span className={`admin-status ${getStatusClass(viewingApplication.status)}`}>
                                            {viewingApplication.status || "APPLIED"}
                                        </span>
                                        <button className="admin-secondary-button" type="button" onClick={() => setViewingApplication(null)}>
                                            Close
                                        </button>
                                    </div>
                                </div>
                                <div className="admin-detail-grid">
                                    <div><span>Student Email</span><p>{viewingApplication.studentEmail || "Not specified"}</p></div>
                                    <div><span>Department / CGPA</span><p>{viewingApplication.department || "Not specified"} · {viewingApplication.cgpa ?? "N/A"}</p></div>
                                    <div><span>Job Title</span><p>{viewingApplication.jobTitle || "N/A"}</p></div>
                                    <div><span>Company</span><p>{viewingApplication.companyName || "N/A"}</p></div>
                                    <div><span>Location</span><p>{viewingApplication.location || "N/A"}</p></div>
                                    <div><span>Applied At</span><p>{viewingApplication.appliedAt ? new Date(viewingApplication.appliedAt).toLocaleString() : "N/A"}</p></div>
                                    <div className="admin-detail-full">
                                        <span>Status History</span>
                                        <ul className="admin-history">
                                            {(viewingApplication.statusHistory || []).map((event, index) => (
                                                <li key={`detail-${viewingApplication.id}-${index}`}>
                                                    {event.status} · {event.changedAt ? new Date(event.changedAt).toLocaleString() : "N/A"}
                                                </li>
                                            ))}
                                        </ul>
                                    </div>
                                </div>
                            </div>
                        )}

                        <div className="admin-table-wrapper">

                            <table className="admin-table">

                                <thead>

                                    <tr>
                                        <th>Application ID</th>
                                        <th>Student Name</th>
                                        <th>Student Email</th>
                                        <th>Department</th>
                                        <th>CGPA</th>
                                        <th>Job Title</th>
                                        <th>Company</th>
                                        <th>Location</th>
                                        <th>Applied At</th>
                                        <th>Status</th>
                                        <th>Status history</th>
                                        <th>Update Status</th>
                                    </tr>

                                </thead>

                                <tbody>

                                    {applications.length === 0 ? (

                                        <tr>

                                            <td
                                                colSpan="12"
                                                className="admin-empty"
                                            >
                                                No applications found.
                                            </td>

                                        </tr>

                                    ) : (

                                        applications.map(application => (

                                            <tr key={application.id}>

                                                <td>
                                                    {application.id}
                                                </td>

                                                <td>
                                                    {application.studentName || "Not specified"}
                                                </td>

                                                <td>
                                                    {application.studentEmail || "Not specified"}
                                                </td>

                                                <td>
                                                    {application.department || "Not specified"}
                                                </td>

                                                <td>
                                                    {application.cgpa ?? "N/A"}
                                                </td>

                                                <td>
                                                    {application.jobTitle || "N/A"}
                                                </td>

                                                <td>
                                                    {application.companyName || "N/A"}
                                                </td>

                                                <td>
                                                    {application.location || "N/A"}
                                                </td>

                                                <td>
                                                    {application.appliedAt
                                                        ? new Date(
                                                            application.appliedAt
                                                        ).toLocaleString()
                                                        : "N/A"}
                                                </td>

                                                <td>

                                                    <span
                                                        className={`admin-status ${getStatusClass(application.status)}`}
                                                    >
                                                        {application.status || "APPLIED"}
                                                    </span>

                                                </td>

                                                <td>
                                                    <ul className="admin-history">
                                                        {(application.statusHistory || []).map((event, index) => (
                                                            <li key={`${application.id}-${index}`}>
                                                                {event.status}
                                                                {" · "}
                                                                {event.changedAt
                                                                    ? new Date(event.changedAt).toLocaleString()
                                                                    : "N/A"}
                                                            </li>
                                                        ))}
                                                    </ul>
                                                </td>

                                                <td>

                                                    <div className="admin-action-cell">
                                                        <button
                                                            className="admin-secondary-button"
                                                            type="button"
                                                            onClick={() => setViewingApplication(application)}
                                                        >
                                                            View
                                                        </button>
                                                        {(() => {
                                                            const current = (application.status || "APPLIED").toUpperCase();
                                                            const nextOptions = ALLOWED_TRANSITIONS[current] || [];
                                                            if (nextOptions.length === 0) {
                                                                return (
                                                                    <span style={{ color: "#64748b", fontSize: "12px", fontWeight: 600 }}>
                                                                        Final
                                                                    </span>
                                                                );
                                                            }
                                                            return (
                                                                <>
                                                                    <select
                                                                        value={
                                                                            selectedStatuses[application.id] ||
                                                                            current
                                                                        }
                                                                        onChange={(e) =>
                                                                            setSelectedStatuses(previous => ({
                                                                                ...previous,
                                                                                [application.id]: e.target.value
                                                                            }))
                                                                        }
                                                                    >
                                                                        <option value={current}>{current}</option>
                                                                        {nextOptions.map(status => (
                                                                            <option key={status} value={status}>
                                                                                {status}
                                                                            </option>
                                                                        ))}
                                                                    </select>

                                                                    <button
                                                                        className="admin-update-button"
                                                                        disabled={
                                                                            updatingId === application.id ||
                                                                            (selectedStatuses[application.id] || current) === current
                                                                        }
                                                                        onClick={() =>
                                                                            updateStatus(application.id)
                                                                        }
                                                                    >
                                                                        {updatingId === application.id
                                                                            ? "Saving..."
                                                                            : "Update"}
                                                                    </button>
                                                                </>
                                                            );
                                                        })()}
                                                    </div>

                                                </td>

                                            </tr>

                                        ))

                                    )}

                                </tbody>

                            </table>

                        </div>

                    </div>
                    </>
                    )}

                </section>

            </main>

        </div>
    );
}

export default AdminDashboard;
