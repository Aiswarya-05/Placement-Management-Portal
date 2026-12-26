
import { useEffect, useState } from "react";
import axios from "axios";
import { API_URL, handleUnauthorized } from "./admin/api";
import "./Dashboard.css";

const API = API_URL;

const DEFAULT_JOB_FILTERS = {
  keyword: "",
  skill: "",
  eligibility: "",
  location: "",
  jobType: "",
  companyId: "",
  minSalary: "",
  maxSalary: "",
  deadlineBefore: "",
  active: "true",
  sortBy: "newest"
};

const DEFAULT_APP_FILTERS = {
  keyword: "",
  status: ""
};

const APPLICATION_STEPS = ["APPLIED", "UNDER_REVIEW", "SHORTLISTED", "SELECTED"];

const getAuthHeaders = () => ({
  headers: {
    Authorization: `Bearer ${localStorage.getItem("token")}`
  }
});

const buildJobParams = (filters) => {
  const params = {};
  if (filters.keyword.trim()) params.keyword = filters.keyword.trim();
  if (filters.skill.trim()) params.skill = filters.skill.trim();
  if (filters.eligibility.trim()) params.eligibility = filters.eligibility.trim();
  if (filters.location.trim()) params.location = filters.location.trim();
  if (filters.jobType.trim()) params.jobType = filters.jobType.trim();
  if (filters.companyId) params.companyId = filters.companyId;
  if (filters.minSalary !== "") params.minSalary = filters.minSalary;
  if (filters.maxSalary !== "") params.maxSalary = filters.maxSalary;
  if (filters.deadlineBefore) params.deadlineBefore = filters.deadlineBefore;
  if (filters.active !== "") params.active = filters.active;
  if (filters.sortBy) params.sortBy = filters.sortBy;
  return params;
};

function Dashboard() {
  const [student, setStudent] = useState(null);
  const [editMode, setEditMode] = useState(false);
  const [profileSaving, setProfileSaving] = useState(false);
  const [profileMessage, setProfileMessage] = useState("");
  const [profileError, setProfileError] = useState("");

  const [profileForm, setProfileForm] = useState({
    name: "",
    department: "",
    cgpa: ""
  });
  const [loading, setLoading] = useState(() => Boolean(localStorage.getItem("token")));
  const [error, setError] = useState(() => (localStorage.getItem("token") ? "" : "Please login again."));

  const [activePage, setActivePage] = useState("Overview");

  const [jobs, setJobs] = useState([]);
  const [jobsLoading, setJobsLoading] = useState(false);
  const [jobsError, setJobsError] = useState("");
  const [jobFilters, setJobFilters] = useState(DEFAULT_JOB_FILTERS);
  const [selectedJob, setSelectedJob] = useState(null);
  const [appliedJobIds, setAppliedJobIds] = useState(new Set());

  const [companies, setCompanies] = useState([]);
  const [companiesLoading, setCompaniesLoading] = useState(false);
  const [companiesError, setCompaniesError] = useState("");

  const [placements, setPlacements] = useState([]);
  const [placementsLoading, setPlacementsLoading] = useState(false);
  const [placementsError, setPlacementsError] = useState("");

  const [applications, setApplications] = useState([]);
  const [applicationsLoading, setApplicationsLoading] = useState(false);
  const [applicationsError, setApplicationsError] = useState("");
  const [appFilters, setAppFilters] = useState(DEFAULT_APP_FILTERS);
  const [selectedApplication, setSelectedApplication] = useState(null);

  const [applyMessage, setApplyMessage] = useState({});
  const [applyingJob, setApplyingJob] = useState(null);

  const [dashboardStats, setDashboardStats] = useState(null);
  const [statsError, setStatsError] = useState("");

  const token = localStorage.getItem("token");

  // Redirect cleanly to login if any API returns 401
  useEffect(() => {
    const interceptorId = axios.interceptors.response.use(
      (response) => response,
      (err) => {
        if (err.response?.status === 401) {
          handleUnauthorized();
        }
        return Promise.reject(err);
      }
    );
    return () => {
      axios.interceptors.response.eject(interceptorId);
    };
  }, []);

  // Load student profile
  useEffect(() => {
    if (!token) return;
    let active = true;

    axios.get(`${API}/api/students/profile`, getAuthHeaders())
      .then(response => {
        if (!active) return;
        setStudent(response.data);
        setProfileForm({
          name: response.data.name || "",
          department: response.data.department || "",
          cgpa: response.data.cgpa ?? ""
        });
      })
      .catch(err => {
        if (!active) return;
        console.error("Profile error:", err);
        setError(
          `Unable to load student profile. HTTP ${
            err.response?.status || "Network Error"
          }`
        );
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [token]);

  // Load overview statistics from the database
  useEffect(() => {
    if (activePage !== "Overview" || !token) return;
    let active = true;

    axios.get(`${API}/api/students/dashboard`, getAuthHeaders())
      .then(response => {
        if (!active) return;
        setDashboardStats(response.data);
        setStatsError("");
      })
      .catch(err => {
        if (!active) return;
        console.error("Dashboard stats error:", err);
        setStatsError(
          err.response?.data?.message ||
          "Unable to load dashboard statistics."
        );
      });

    return () => {
      active = false;
    };
  }, [activePage, token]);

  const isDeadlinePassed = (job) => {
    if (!job?.applicationDeadline) return false;
    const today = new Date().toISOString().slice(0, 10);
    return job.applicationDeadline < today;
  };

  const canApplyToJob = (job) => {
    if (!job) return false;
    return job.active !== false && !isDeadlinePassed(job) && !appliedJobIds.has(job.id);
  };

  const loadJobs = (filters) => {
    if (
      filters.minSalary !== "" &&
      filters.maxSalary !== "" &&
      Number(filters.minSalary) > Number(filters.maxSalary)
    ) {
      setJobsError("Minimum salary cannot exceed maximum salary.");
      return;
    }

    setJobsLoading(true);
    setJobsError("");

    axios.get(`${API}/api/jobs`, { ...getAuthHeaders(), params: buildJobParams(filters) })
      .then(response => {
        setJobs(Array.isArray(response.data) ? response.data : []);
      })
      .catch(err => {
        console.error("Jobs error:", err);
        setJobsError(
          err.response?.data?.message ||
          `Unable to load jobs. HTTP ${
            err.response?.status || "Network Error"
          }`
        );
      })
      .finally(() => {
        setJobsLoading(false);
      });
  };

  // Load jobs
  useEffect(() => {
    if (activePage !== "Available Jobs") return;
    let active = true;
    const headers = getAuthHeaders();

    axios.get(`${API}/api/jobs`, { ...headers, params: buildJobParams(DEFAULT_JOB_FILTERS) })
      .then(response => {
        if (!active) return;
        setJobs(Array.isArray(response.data) ? response.data : []);
        setJobsError("");
      })
      .catch(err => {
        if (!active) return;
        console.error("Jobs error:", err);
        setJobsError(
          err.response?.data?.message ||
          `Unable to load jobs. HTTP ${
            err.response?.status || "Network Error"
          }`
        );
      })
      .finally(() => {
        if (active) setJobsLoading(false);
      });

    axios.get(`${API}/api/companies`, headers)
      .then(response => {
        if (active) setCompanies(Array.isArray(response.data) ? response.data : []);
      })
      .catch(() => {});

    axios.get(`${API}/api/applications/my-applications`, headers)
      .then(response => {
        if (!active) return;
        const list = Array.isArray(response.data) ? response.data : [];
        setAppliedJobIds(new Set(list.map(app => app.jobId)));
      })
      .catch(() => {});

    return () => {
      active = false;
    };
  }, [activePage]);

  // Load companies
  useEffect(() => {
    if (activePage !== "Companies") return;
    let active = true;

    axios.get(`${API}/api/companies`, getAuthHeaders())
      .then(response => {
        if (!active) return;
        setCompanies(Array.isArray(response.data) ? response.data : []);
        setCompaniesError("");
      })
      .catch(err => {
        if (!active) return;
        console.error("Companies error:", err);
        setCompaniesError(
          `Unable to load companies. HTTP ${
            err.response?.status || "Network Error"
          }`
        );
      })
      .finally(() => {
        if (active) setCompaniesLoading(false);
      });

    return () => {
      active = false;
    };
  }, [activePage]);

  // Load placements
  useEffect(() => {
    if (activePage !== "Placements") return;
    let active = true;

    axios.get(`${API}/api/placements`, getAuthHeaders())
      .then(response => {
        if (!active) return;
        setPlacements(Array.isArray(response.data) ? response.data : []);
        setPlacementsError("");
      })
      .catch(err => {
        if (!active) return;
        console.error("Placements error:", err);
        setPlacementsError(
          `Unable to load placements. HTTP ${
            err.response?.status || "Network Error"
          }`
        );
      })
      .finally(() => {
        if (active) setPlacementsLoading(false);
      });

    return () => {
      active = false;
    };
  }, [activePage]);

  const getAppBadgeClass = (status) => {
    switch ((status || "APPLIED").toUpperCase()) {
      case "UNDER_REVIEW":
        return "under_review";
      case "SHORTLISTED":
        return "shortlisted";
      case "SELECTED":
        return "selected";
      case "REJECTED":
        return "rejected";
      default:
        return "applied_status";
    }
  };

  const loadApplications = (filters) => {
    setApplicationsLoading(true);
    setApplicationsError("");

    const params = {};
    if (filters.keyword.trim()) params.keyword = filters.keyword.trim();
    if (filters.status) params.status = filters.status;

    axios.get(`${API}/api/applications/my-applications`, { ...getAuthHeaders(), params })
      .then(response => {
        setApplications(
          Array.isArray(response.data) ? response.data : []
        );
      })
      .catch(err => {
        console.error("Applications error:", err);
        setApplicationsError(
          err.response?.data?.message ||
          `Unable to load applications. HTTP ${
            err.response?.status || "Network Error"
          }`
        );
      })
      .finally(() => {
        setApplicationsLoading(false);
      });
  };

  const openApplicationDetails = (applicationId) => {
    setApplicationsError("");
    axios.get(`${API}/api/applications/${applicationId}`, getAuthHeaders())
      .then(response => {
        setSelectedApplication(response.data);
      })
      .catch(err => {
        setApplicationsError(
          err.response?.data?.message || "Unable to load application details."
        );
      });
  };

  // Load student applications
  useEffect(() => {
    if (activePage !== "My Applications") return;
    let active = true;

    axios.get(`${API}/api/applications/my-applications`, getAuthHeaders())
      .then(response => {
        if (!active) return;
        setApplications(Array.isArray(response.data) ? response.data : []);
        setApplicationsError("");
      })
      .catch(err => {
        if (!active) return;
        console.error("Applications error:", err);
        setApplicationsError(
          err.response?.data?.message ||
          `Unable to load applications. HTTP ${
            err.response?.status || "Network Error"
          }`
        );
      })
      .finally(() => {
        if (active) setApplicationsLoading(false);
      });

    return () => {
      active = false;
    };
  }, [activePage]);

  // Apply for a job
  const handleApply = async (jobId) => {
    setApplyingJob(jobId);

    setApplyMessage(prev => ({
      ...prev,
      [jobId]: ""
    }));

    try {
      await axios.post(
        `${API}/api/applications/${jobId}`,
        {},
        getAuthHeaders()
      );

      setAppliedJobIds(prev => {
        const next = new Set(prev);
        next.add(jobId);
        return next;
      });

      setApplyMessage(prev => ({
        ...prev,
        [jobId]: "Application submitted successfully!"
      }));

    } catch (err) {
      const message =
        err.response?.status === 409
          ? "You have already applied for this job."
          : err.response?.data?.message ||
            `Application failed. HTTP ${
              err.response?.status || "Network Error"
            }`;

      setApplyMessage(prev => ({
        ...prev,
        [jobId]: message
      }));

    } finally {
      setApplyingJob(null);
    }
  };
  // Save student profile
const handleProfileSave = async (e) => {
  e.preventDefault();

  setProfileSaving(true);
  setProfileMessage("");
  setProfileError("");

  try {
    const response = await axios.put(
      `${API}/api/students/profile`,
      {
        name: profileForm.name,
        department: profileForm.department,
        cgpa: Number(profileForm.cgpa)
      },
      getAuthHeaders()
    );

    setStudent(response.data);

    setProfileForm({
      name: response.data.name || "",
      department: response.data.department || "",
      cgpa: response.data.cgpa ?? ""
    });

    setEditMode(false);
    setProfileMessage("Profile updated successfully!");

  } catch (err) {
    setProfileError(
      err.response?.data?.detail ||
      err.response?.data?.message ||
      "Unable to update profile."
    );
  } finally {
    setProfileSaving(false);
  }
};

  // Logout
  const handleLogout = () => {
    localStorage.removeItem("token");
    window.location.reload();
  };

  // Sidebar menu
  const menuItems = [
    { name: "Overview", icon: "▦" },
    { name: "My Profile", icon: "♙" },
    { name: "Available Jobs", icon: "▤" },
    { name: "Companies", icon: "▣" },
    { name: "Placements", icon: "◈" },
    { name: "My Applications", icon: "✓" }
  ];

  if (loading) {
    return (
      <div className="dashboard-layout">
        <main className="dashboard-main">
          <p className="loading-text">
            Loading dashboard...
          </p>
        </main>
      </div>
    );
  }

  if (error) {
    return (
      <div className="dashboard-layout">
        <main className="dashboard-main">
          <p className="error-text">{error}</p>
          <button onClick={handleLogout}>Logout</button>
        </main>
      </div>
    );
  }

  return (
    <div className="dashboard-layout">

      {/* Sidebar */}
      <aside className="sidebar">

        <div className="brand">
          <div className="brand-icon">P</div>
          <span>
            Place<span className="brand-light">Track</span>
          </span>
        </div>

        <p className="menu-heading">MAIN MENU</p>

        <nav>
          {menuItems.map(item => (
            <button
              key={item.name}
              className={`nav-item ${
                activePage === item.name ? "active" : ""
              }`}
              aria-current={activePage === item.name ? "page" : undefined}
              onClick={() => setActivePage(item.name)}
            >
              <span className="nav-icon">{item.icon}</span>
              {item.name}
            </button>
          ))}
        </nav>

        <div className="sidebar-bottom">
          <button
            className="logout-button"
            onClick={handleLogout}
          >
            ↪ Logout
          </button>
        </div>

      </aside>

      {/* Main Dashboard */}
      <main className="dashboard-main">

        {/* Topbar */}
        <header className="topbar">

          <div>
            <h2>Student Portal</h2>
            <p>Manage your placement journey</p>
          </div>

          <div className="top-profile">
            <div className="avatar">
              {student?.name?.charAt(0)?.toUpperCase() || "S"}
            </div>

            <span>{student?.name || "Student"}</span>
          </div>

        </header>

        <section className="dashboard-content">

          {/* Welcome */}
          <div className="welcome-section">

            <div>
              <p className="eyebrow">STUDENT DASHBOARD</p>

              <h1>
                Welcome back, {student?.name || "Student"}!
              </h1>

              <p>
                Here's an overview of your placement profile.
              </p>
            </div>

            <div className="welcome-decoration">✦</div>

          </div>

          {/* OVERVIEW */}
          {activePage === "Overview" && (
            <>

              <h2 className="section-title">
                Your Overview
              </h2>

              <div className="stats-grid">

                <div className="stat-card">
                  <div className="stat-icon blue">♙</div>
                  <p>Department</p>
                  <h3>
                    {student?.department || "Not updated"}
                  </h3>
                </div>

                <div className="stat-card">
                  <div className="stat-icon purple">★</div>
                  <p>Academic CGPA</p>
                  <h3>
                    {student?.cgpa ?? "Not updated"}
                  </h3>
                </div>

                <div className="stat-card">
                  <div className="stat-icon green">✓</div>
                  <p>Account Status</p>
                  <h3>Active</h3>
                </div>

              </div>

              {statsError && (
                <p className="error-text">{statsError}</p>
              )}

              <h2 className="section-title">
                Application Progress
              </h2>

              <div className="stats-grid">

                <div className="stat-card">
                  <div className="stat-icon blue">▤</div>
                  <p>Available Jobs</p>
                  <h3>{dashboardStats ? dashboardStats.totalJobs : "..."}</h3>
                </div>

                <div className="stat-card">
                  <div className="stat-icon purple">✓</div>
                  <p>My Applications</p>
                  <h3>{dashboardStats ? dashboardStats.totalApplications : "..."}</h3>
                </div>

                <div className="stat-card">
                  <div className="stat-icon green">★</div>
                  <p>Selected</p>
                  <h3>{dashboardStats ? dashboardStats.selected : "..."}</h3>
                </div>

                <div className="stat-card">
                  <div className="stat-icon blue">◷</div>
                  <p>Under Review</p>
                  <h3>{dashboardStats ? dashboardStats.underReview : "..."}</h3>
                </div>

                <div className="stat-card">
                  <div className="stat-icon purple">▣</div>
                  <p>Shortlisted</p>
                  <h3>{dashboardStats ? dashboardStats.shortlisted : "..."}</h3>
                </div>

                <div className="stat-card">
                  <div className="stat-icon green">✕</div>
                  <p>Rejected</p>
                  <h3>{dashboardStats ? dashboardStats.rejected : "..."}</h3>
                </div>

              </div>

              <div className="content-card">

                <h2>Student Information</h2>

                <div className="profile-grid">

                  <div>
                    <label>Full Name</label>
                    <p>{student?.name}</p>
                  </div>

                  <div>
                    <label>Email Address</label>
                    <p>{student?.email}</p>
                  </div>

                  <div>
                    <label>Department</label>
                    <p>{student?.department || "Not updated"}</p>
                  </div>

                  <div>
                    <label>CGPA</label>
                    <p>{student?.cgpa ?? "Not updated"}</p>
                  </div>

                </div>
              </div>

              <div className="content-card">

                <h2>Quick Access</h2>

                <div className="quick-grid">

                  <button
                    onClick={() => setActivePage("Available Jobs")}
                  >
                    <span>▤</span>
                    <strong>Explore Jobs</strong>
                    <small>View job opportunities</small>
                  </button>

                  <button
                    onClick={() => setActivePage("Companies")}
                  >
                    <span>▣</span>
                    <strong>Explore Companies</strong>
                    <small>Discover recruiting companies</small>
                  </button>

                  <button
                    onClick={() => setActivePage("My Profile")}
                  >
                    <span>♙</span>
                    <strong>My Profile</strong>
                    <small>View your student details</small>
                  </button>

                  <button
                    onClick={() => setActivePage("My Applications")}
                  >
                    <span>✓</span>
                    <strong>My Applications</strong>
                    <small>Track your applications</small>
                  </button>

                </div>
              </div>

            </>
          )}

         
{/* MY PROFILE */}
{activePage === "My Profile" && (
  <div className="content-card">

    <div style={{
      display: "flex",
      justifyContent: "space-between",
      alignItems: "center",
      flexWrap: "wrap",
      gap: "12px"
    }}>
      <h2>My Profile</h2>

      {!editMode && (
        <button
          onClick={() => {
            setProfileMessage("");
            setProfileError("");
            setProfileForm({
              name: student?.name || "",
              department: student?.department || "",
              cgpa: student?.cgpa ?? ""
            });
            setEditMode(true);
          }}
          style={{
            padding: "10px 18px",
            background: "#2563eb",
            color: "white",
            border: "none",
            borderRadius: "7px",
            cursor: "pointer"
          }}
        >
          Edit Profile
        </button>
      )}
    </div>

    {profileMessage && (
      <p style={{ color: "green" }}>
        {profileMessage}
      </p>
    )}

    {profileError && (
      <p style={{ color: "red" }}>
        {profileError}
      </p>
    )}

    {editMode ? (

      <form onSubmit={handleProfileSave}>

        <div className="profile-grid">

          <div>
            <label>Full Name</label>
            <input
              type="text"
              value={profileForm.name}
              required
              onChange={(e) =>
                setProfileForm({
                  ...profileForm,
                  name: e.target.value
                })
              }
            />
          </div>

          <div>
            <label>Email Address (Read Only)</label>
            <input
              type="email"
              value={student?.email || ""}
              readOnly
            />
          </div>

          <div>
            <label>Department</label>
            <input
              type="text"
              value={profileForm.department}
              placeholder="Example: CSE"
              onChange={(e) =>
                setProfileForm({
                  ...profileForm,
                  department: e.target.value
                })
              }
            />
          </div>

          <div>
            <label>CGPA</label>
            <input
              type="number"
              min="0"
              max="10"
              step="0.01"
              required
              value={profileForm.cgpa}
              onChange={(e) =>
                setProfileForm({
                  ...profileForm,
                  cgpa: e.target.value
                })
              }
            />
          </div>

        </div>

        <div style={{
          display: "flex",
          gap: "12px",
          marginTop: "25px"
        }}>

          <button
            type="submit"
            disabled={profileSaving}
            style={{
              padding: "11px 20px",
              background: "#16a34a",
              color: "white",
              border: "none",
              borderRadius: "7px",
              cursor: "pointer"
            }}
          >
            {profileSaving ? "Saving..." : "Save Changes"}
          </button>

          <button
            type="button"
            onClick={() => {
              setEditMode(false);
              setProfileError("");
              setProfileForm({
                name: student?.name || "",
                department: student?.department || "",
                cgpa: student?.cgpa ?? ""
              });
            }}
            style={{
              padding: "11px 20px",
              background: "#64748b",
              color: "white",
              border: "none",
              borderRadius: "7px",
              cursor: "pointer"
            }}
          >
            Cancel
          </button>

        </div>

      </form>

    ) : (

      <div className="profile-grid">

        <div>
          <label>Full Name</label>
          <p>{student?.name}</p>
        </div>

        <div>
          <label>Email Address</label>
          <p>{student?.email}</p>
        </div>

        <div>
          <label>Department</label>
          <p>{student?.department || "Not updated"}</p>
        </div>

        <div>
          <label>CGPA</label>
          <p>{student?.cgpa ?? "Not updated"}</p>
        </div>

      </div>

    )}

  </div>
)}


          {/* AVAILABLE JOBS */}
          {activePage === "Available Jobs" && (
            <div className="content-card">

              <h2>Available Jobs</h2>

              <form
                className="job-filters"
                onSubmit={(event) => {
                  event.preventDefault();
                  loadJobs(jobFilters);
                }}
              >
                <input
                  type="search"
                  aria-label="Search by title, company, or description"
                  placeholder="Title, company, or description"
                  value={jobFilters.keyword}
                  onChange={(event) => setJobFilters({ ...jobFilters, keyword: event.target.value })}
                />
                <input
                  type="text"
                  aria-label="Filter by required skill"
                  placeholder="Skill (e.g. Java, React)"
                  value={jobFilters.skill}
                  onChange={(event) => setJobFilters({ ...jobFilters, skill: event.target.value })}
                />
                <select
                  aria-label="Filter by company"
                  value={jobFilters.companyId}
                  onChange={(event) => setJobFilters({ ...jobFilters, companyId: event.target.value })}
                >
                  <option value="">All companies</option>
                  {companies.map((company) => (
                    <option key={company.id} value={company.id}>{company.name}</option>
                  ))}
                </select>
                <input
                  type="text"
                  aria-label="Filter by location"
                  placeholder="Location"
                  value={jobFilters.location}
                  onChange={(event) => setJobFilters({ ...jobFilters, location: event.target.value })}
                />
                <select
                  aria-label="Filter by job type"
                  value={jobFilters.jobType}
                  onChange={(event) => setJobFilters({ ...jobFilters, jobType: event.target.value })}
                >
                  <option value="">All job types</option>
                  <option value="Full-time">Full-time</option>
                  <option value="Internship">Internship</option>
                  <option value="Part-time">Part-time</option>
                  <option value="Contract">Contract</option>
                </select>
                <input
                  type="text"
                  aria-label="Filter by eligibility criteria"
                  placeholder="Eligibility (e.g. CGPA, CSE)"
                  value={jobFilters.eligibility}
                  onChange={(event) => setJobFilters({ ...jobFilters, eligibility: event.target.value })}
                />
                <input
                  type="number"
                  aria-label="Minimum salary"
                  min="0"
                  placeholder="Min salary"
                  value={jobFilters.minSalary}
                  onChange={(event) => setJobFilters({ ...jobFilters, minSalary: event.target.value })}
                />
                <input
                  type="number"
                  aria-label="Maximum salary"
                  min="0"
                  placeholder="Max salary"
                  value={jobFilters.maxSalary}
                  onChange={(event) => setJobFilters({ ...jobFilters, maxSalary: event.target.value })}
                />
                <input
                  type="date"
                  aria-label="Application deadline on or before"
                  title="Deadline on or before"
                  value={jobFilters.deadlineBefore}
                  onChange={(event) => setJobFilters({ ...jobFilters, deadlineBefore: event.target.value })}
                />
                <select
                  aria-label="Filter by job status"
                  value={jobFilters.active}
                  onChange={(event) => setJobFilters({ ...jobFilters, active: event.target.value })}
                >
                  <option value="true">Active jobs only</option>
                  <option value="">All statuses</option>
                </select>
                <select
                  aria-label="Sort jobs"
                  value={jobFilters.sortBy}
                  onChange={(event) => setJobFilters({ ...jobFilters, sortBy: event.target.value })}
                >
                  <option value="newest">Sort: Newest first</option>
                  <option value="deadline">Sort: Deadline (soonest)</option>
                  <option value="salary_desc">Sort: Salary (high to low)</option>
                </select>
                <div style={{ display: "flex", gap: "8px" }}>
                  <button type="submit" style={{ flex: 1 }}>Search</button>
                  <button
                    type="button"
                    className="secondary-button"
                    style={{ flex: 1 }}
                    onClick={() => {
                      setJobFilters(DEFAULT_JOB_FILTERS);
                      loadJobs(DEFAULT_JOB_FILTERS);
                    }}
                  >
                    Clear
                  </button>
                </div>
              </form>

              <div className="job-filter-summary">
                <span>
                  {jobsLoading
                    ? "Searching jobs..."
                    : `${jobs.length} job${jobs.length === 1 ? "" : "s"} found`}
                </span>
              </div>

              {jobsLoading && (
                <p className="loading-text">Loading jobs...</p>
              )}

              {jobsError && (
                <p className="error-text">{jobsError}</p>
              )}

              {!jobsLoading &&
                !jobsError &&
                jobs.length === 0 && (
                  <p>No jobs match your search criteria.</p>
                )}

              <div className="job-grid">

                {jobs.map(job => {
                  const applied = appliedJobIds.has(job.id);
                  const expired = isDeadlinePassed(job);
                  const inactive = job.active === false;
                  const canApply = canApplyToJob(job);

                  return (
                    <div className="job-card" key={job.id}>

                      <div className="job-card-header">
                        <h3>{job.title}</h3>
                        <div className="job-badges">
                          {applied && <span className="job-badge applied">APPLIED</span>}
                          <span className={`job-badge ${inactive ? "inactive" : expired ? "expired" : "active"}`}>
                            {inactive ? "INACTIVE" : expired ? "CLOSED" : "ACTIVE"}
                          </span>
                        </div>
                      </div>

                      <p>
                        <strong>{job.companyName || "Company not specified"}</strong>
                      </p>

                      <p>
                        Location: {job.location || "Not specified"} · Type: {job.jobType || "Not specified"}
                      </p>

                      <p>
                        Salary: {job.salary != null
                          ? `₹${Number(job.salary).toLocaleString("en-IN")}`
                          : "Not specified"}
                      </p>

                      <p>
                        Deadline: {job.applicationDeadline || "Open"}
                      </p>

                      {job.requiredSkills && (
                        <p>Skills: {job.requiredSkills}</p>
                      )}

                      {job.eligibility && (
                        <p>Eligibility: {job.eligibility}</p>
                      )}

                      <div className="job-card-actions">
                        <button
                          type="button"
                          className="job-details-button"
                          onClick={() => setSelectedJob(job)}
                        >
                          View Details
                        </button>
                        <button
                          type="button"
                          className="job-apply-button"
                          onClick={() => handleApply(job.id)}
                          disabled={!canApply || applyingJob === job.id}
                        >
                          {applyingJob === job.id
                            ? "Applying..."
                            : applied
                              ? "Already Applied"
                              : inactive
                                ? "Inactive"
                                : expired
                                  ? "Deadline Passed"
                                  : "Apply Now"}
                        </button>
                      </div>

                      {applyMessage[job.id] && (
                        <p role="status">
                          {applyMessage[job.id]}
                        </p>
                      )}

                    </div>
                  );
                })}

              </div>

              {selectedJob && (
                <div className="job-modal-backdrop" onClick={() => setSelectedJob(null)}>
                  <div className="job-modal" onClick={(event) => event.stopPropagation()}>
                    <div className="job-modal-header">
                      <div>
                        <h2>{selectedJob.title}</h2>
                        <p style={{ margin: 0, color: "#64748b" }}>
                          {selectedJob.companyName || "Company not specified"}
                        </p>
                      </div>
                      <button
                        type="button"
                        className="job-details-button"
                        style={{ padding: "8px 14px", borderRadius: "8px", cursor: "pointer" }}
                        onClick={() => setSelectedJob(null)}
                      >
                        Close
                      </button>
                    </div>
                    <div className="job-modal-grid">
                      <div>
                        <span>Location</span>
                        <p>{selectedJob.location || "Not specified"}</p>
                      </div>
                      <div>
                        <span>Job Type</span>
                        <p>{selectedJob.jobType || "Not specified"}</p>
                      </div>
                      <div>
                        <span>Salary</span>
                        <p>{selectedJob.salary != null ? `₹${Number(selectedJob.salary).toLocaleString("en-IN")}` : "Not specified"}</p>
                      </div>
                      <div>
                        <span>Application Deadline</span>
                        <p>{selectedJob.applicationDeadline || "Open"}</p>
                      </div>
                      <div>
                        <span>Status</span>
                        <p>
                          {selectedJob.active === false
                            ? "Inactive"
                            : isDeadlinePassed(selectedJob)
                              ? "Deadline Passed"
                              : "Active"}
                        </p>
                      </div>
                      <div>
                        <span>Eligibility</span>
                        <p>{selectedJob.eligibility || "Not specified"}</p>
                      </div>
                      <div className="job-modal-full">
                        <span>Required Skills</span>
                        <p>{selectedJob.requiredSkills || "Not specified"}</p>
                      </div>
                      <div className="job-modal-full">
                        <span>Description</span>
                        <p>{selectedJob.description || "No description available."}</p>
                      </div>
                    </div>
                    <div className="job-card-actions">
                      <button
                        type="button"
                        className="job-apply-button"
                        onClick={() => handleApply(selectedJob.id)}
                        disabled={!canApplyToJob(selectedJob) || applyingJob === selectedJob.id}
                      >
                        {applyingJob === selectedJob.id
                          ? "Applying..."
                          : appliedJobIds.has(selectedJob.id)
                            ? "Already Applied"
                            : selectedJob.active === false
                              ? "Inactive"
                              : isDeadlinePassed(selectedJob)
                                ? "Deadline Passed"
                                : "Apply Now"}
                      </button>
                    </div>
                    {applyMessage[selectedJob.id] && (
                      <p role="status">{applyMessage[selectedJob.id]}</p>
                    )}
                  </div>
                </div>
              )}
            </div>
          )}

          {/* COMPANIES */}
          {activePage === "Companies" && (
            <div className="content-card">

              <h2>Recruiting Companies</h2>

              {companiesLoading && (
                <p>Loading companies...</p>
              )}

              {companiesError && (
                <p className="error-text">{companiesError}</p>
              )}

              {!companiesLoading &&
                !companiesError &&
                companies.length === 0 && (
                  <p>No companies available.</p>
                )}

              <div className="job-grid">

                {companies.map(company => (
                  <div className="job-card" key={company.id}>

                    <h3>{company.name}</h3>

                    <p>
                      Location: {company.location || "Not specified"}
                    </p>

                    <p>
                      {company.description || "No description available."}
                    </p>

                    {company.website && (
                      <a
                        href={company.website}
                        target="_blank"
                        rel="noreferrer"
                      >
                        Visit Website
                      </a>
                    )}

                  </div>
                ))}

              </div>
            </div>
          )}

          {/* PLACEMENTS */}
          {activePage === "Placements" && (
            <div className="content-card">

              <h2>Placement Records</h2>

              {placementsLoading && (
                <p>Loading placements...</p>
              )}

              {placementsError && (
                <p className="error-text">{placementsError}</p>
              )}

              {!placementsLoading &&
                !placementsError &&
                placements.length === 0 && (
                  <p>No placement records available.</p>
                )}

              <div className="job-grid">

                {placements.map(placement => (
                  <div className="job-card" key={placement.id}>

                    <h3>
                      {placement.jobRole ||
                        placement.jobTitle ||
                        "Placement Record"}
                    </h3>

                    <p>
                      Status: <strong>{placement.status || "UPCOMING"}</strong>
                    </p>

                    <p>
                      Company: {placement.companyName || "Not specified"}
                    </p>

                    <p>
                      Location: {placement.location || "Not specified"}
                    </p>

                    <p>
                      Drive Date: {placement.driveDate || "To be announced"}
                    </p>

                    <p>
                      Registration Deadline: {placement.registrationDeadline || "Not specified"}
                    </p>

                    <p>
                      Eligibility: {placement.eligibility || "Not specified"}
                    </p>

                    {placement.requiredSkills && (
                      <p>
                        Skills: {placement.requiredSkills}
                      </p>
                    )}

                    <p>
                      Salary: {placement.salary != null
                        ? `₹${Number(placement.salary).toLocaleString("en-IN")}`
                        : "Not specified"}
                    </p>

                    <p>
                      {placement.description || ""}
                    </p>

                  </div>
                ))}

              </div>
            </div>
          )}

          {/* MY APPLICATIONS */}
          {activePage === "My Applications" && (
            <div className="content-card">

              <h2>My Applications</h2>

              <form
                className="job-filters"
                onSubmit={(event) => {
                  event.preventDefault();
                  loadApplications(appFilters);
                }}
              >
                <input
                  type="search"
                  aria-label="Search applications by job title or company"
                  placeholder="Search job title, company, or location..."
                  value={appFilters.keyword}
                  onChange={(event) => setAppFilters({ ...appFilters, keyword: event.target.value })}
                />
                <select
                  aria-label="Filter applications by status"
                  value={appFilters.status}
                  onChange={(event) => setAppFilters({ ...appFilters, status: event.target.value })}
                >
                  <option value="">All statuses</option>
                  <option value="APPLIED">APPLIED</option>
                  <option value="UNDER_REVIEW">UNDER_REVIEW</option>
                  <option value="SHORTLISTED">SHORTLISTED</option>
                  <option value="SELECTED">SELECTED</option>
                  <option value="REJECTED">REJECTED</option>
                </select>
                <div style={{ display: "flex", gap: "8px" }}>
                  <button type="submit" style={{ flex: 1 }}>Search</button>
                  <button
                    type="button"
                    className="secondary-button"
                    style={{ flex: 1 }}
                    onClick={() => {
                      setAppFilters(DEFAULT_APP_FILTERS);
                      loadApplications(DEFAULT_APP_FILTERS);
                    }}
                  >
                    Clear
                  </button>
                </div>
              </form>

              <div className="job-filter-summary">
                <span>
                  {applicationsLoading
                    ? "Loading applications..."
                    : `${applications.length} application${applications.length === 1 ? "" : "s"}`}
                </span>
              </div>

              {applicationsLoading && (
                <p className="loading-text">
                  Loading applications...
                </p>
              )}

              {applicationsError && (
                <p className="error-text">
                  {applicationsError}
                </p>
              )}

              {!applicationsLoading &&
                !applicationsError &&
                applications.length === 0 && (
                  <p>
                    No applications found.
                  </p>
                )}

              <div className="job-grid">

                {applications.map(application => {
                  const status = (application.status || "APPLIED").toUpperCase();
                  const stepIndex = APPLICATION_STEPS.indexOf(status);

                  return (
                    <div
                      className="job-card"
                      key={application.id}
                    >

                      <div className="job-card-header">
                        <h3>{application.jobTitle || "Job Details"}</h3>
                        <span className={`job-badge ${getAppBadgeClass(status)}`}>
                          {status.replace("_", " ")}
                        </span>
                      </div>

                      <p>
                        <strong>{application.companyName || "Not specified"}</strong>
                      </p>

                      <p>
                        Location: {application.location || "Not specified"}
                      </p>

                      <p>
                        Application ID: {application.id} · Applied: {application.appliedAt
                          ? new Date(application.appliedAt).toLocaleString()
                          : "Not available"}
                      </p>

                      <div className="status-timeline" aria-label="Application progress">
                        {APPLICATION_STEPS.map((step, index) => {
                          let cls = "timeline-step";
                          if (status === "REJECTED") {
                            if ((application.statusHistory || []).some(e => e.status === step)) {
                              cls += " done";
                            }
                          } else if (index < stepIndex) {
                            cls += " done";
                          } else if (index === stepIndex) {
                            cls += status === "SELECTED" ? " done" : " current";
                          }
                          return (
                            <span key={step} className={cls}>
                              {step.replace("_", " ")}
                            </span>
                          );
                        })}
                        {status === "REJECTED" && (
                          <span className="timeline-step rejected">REJECTED</span>
                        )}
                      </div>

                      <div className="job-card-actions">
                        <button
                          type="button"
                          className="job-details-button"
                          onClick={() => openApplicationDetails(application.id)}
                        >
                          View Details
                        </button>
                      </div>

                    </div>
                  );
                })}

              </div>

              {selectedApplication && (
                <div className="job-modal-backdrop" onClick={() => setSelectedApplication(null)}>
                  <div className="job-modal" onClick={(event) => event.stopPropagation()}>
                    <div className="job-modal-header">
                      <div>
                        <h2>{selectedApplication.jobTitle || "Application Details"}</h2>
                        <p style={{ margin: 0, color: "#64748b" }}>
                          {selectedApplication.companyName || "Company not specified"}
                        </p>
                      </div>
                      <button
                        type="button"
                        className="job-details-button"
                        style={{ padding: "8px 14px", borderRadius: "8px", cursor: "pointer" }}
                        onClick={() => setSelectedApplication(null)}
                      >
                        Close
                      </button>
                    </div>
                    <div className="job-modal-grid">
                      <div>
                        <span>Application ID</span>
                        <p>{selectedApplication.id}</p>
                      </div>
                      <div>
                        <span>Current Status</span>
                        <p>
                          <span className={`job-badge ${getAppBadgeClass(selectedApplication.status)}`}>
                            {(selectedApplication.status || "APPLIED").replace("_", " ")}
                          </span>
                        </p>
                      </div>
                      <div>
                        <span>Location</span>
                        <p>{selectedApplication.location || "Not specified"}</p>
                      </div>
                      <div>
                        <span>Applied At</span>
                        <p>
                          {selectedApplication.appliedAt
                            ? new Date(selectedApplication.appliedAt).toLocaleString()
                            : "Not available"}
                        </p>
                      </div>
                      <div className="job-modal-full">
                        <span>Status History</span>
                        <ul className="status-history">
                          {(selectedApplication.statusHistory || []).map((event, index) => (
                            <li key={`${selectedApplication.id}-${index}`}>
                              <strong>{event.status.replace("_", " ")}</strong>
                              <span>
                                {event.changedAt
                                  ? new Date(event.changedAt).toLocaleString()
                                  : "Not available"}
                              </span>
                            </li>
                          ))}
                        </ul>
                      </div>
                    </div>
                  </div>
                </div>
              )}
            </div>
          )}

        </section>
      </main>
    </div>
  );
}

export default Dashboard;
