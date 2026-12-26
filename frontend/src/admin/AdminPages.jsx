import { useEffect, useState } from "react";
import { api } from "./api";

const emptyStudent = {
  name: "",
  email: "",
  department: "",
  cgpa: "",
  password: ""
};

const emptyCompany = {
  name: "",
  location: "",
  website: "",
  description: ""
};

const emptyJob = {
  title: "",
  description: "",
  location: "",
  jobType: "Full-time",
  salary: "",
  companyId: "",
  eligibility: "",
  requiredSkills: "",
  applicationDeadline: "",
  active: true
};

const JOB_TYPES = ["Full-time", "Internship", "Part-time", "Contract"];

const emptyJobFilters = {
  keyword: "",
  companyId: "",
  location: "",
  jobType: "",
  active: ""
};

const emptyPlacement = {
  companyName: "",
  jobRole: "",
  location: "",
  salary: "",
  eligibility: "",
  requiredSkills: "",
  driveDate: "",
  registrationDeadline: "",
  status: "UPCOMING",
  active: true,
  description: ""
};

const PLACEMENT_STATUSES = ["UPCOMING", "ONGOING", "COMPLETED", "CANCELLED"];

const emptyPlacementFilters = {
  keyword: "",
  status: "",
  driveDate: "",
  active: ""
};

function placementStatusClass(status) {
  switch ((status || "UPCOMING").toUpperCase()) {
    case "ONGOING":
      return "under_review";
    case "COMPLETED":
      return "selected";
    case "CANCELLED":
      return "rejected";
    default:
      return "applied";
  }
}

function Editor({ title, children, onSubmit, onCancel, saving }) {
  return (
    <form className="admin-form" onSubmit={onSubmit}>
      <h3>{title}</h3>
      <div className="admin-form-grid">{children}</div>
      <div className="admin-form-actions">
        <button className="admin-update-button" type="submit" disabled={saving}>
          {saving ? "Saving..." : "Save"}
        </button>
        <button className="admin-refresh-button" type="button" onClick={onCancel}>
          Cancel
        </button>
      </div>
    </form>
  );
}

function Field({ label, children }) {
  return (
    <label className="admin-field">
      <span>{label}</span>
      {children}
    </label>
  );
}

function PageShell({ title, description, error, notice, onAdd, children }) {
  return (
    <div className="admin-table-card">
      <div className="admin-table-header">
        <div>
          <h2>{title}</h2>
          <p>{description}</p>
        </div>
        <button className="admin-refresh-button" type="button" onClick={onAdd}>
          Add
        </button>
      </div>
      {error && <div className="admin-error">{error}</div>}
      {notice && <div className="admin-success">{notice}</div>}
      {children}
    </div>
  );
}

const emptyStudentFilters = {
  keyword: "",
  department: "",
  minCgpa: ""
};

export function StudentsPage() {
  const [rows, setRows] = useState([]);
  const [loading, setLoading] = useState(true);
  const [filters, setFilters] = useState({ ...emptyStudentFilters });
  const [activeFilters, setActiveFilters] = useState({ ...emptyStudentFilters });
  const [form, setForm] = useState(null);
  const [editingId, setEditingId] = useState(null);
  const [confirmDeleteId, setConfirmDeleteId] = useState(null);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [saving, setSaving] = useState(false);

  const fetchStudents = async (filterValues) => {
    const params = new URLSearchParams();
    if (filterValues.keyword.trim()) params.set("keyword", filterValues.keyword.trim());
    if (filterValues.department.trim()) params.set("department", filterValues.department.trim());
    if (filterValues.minCgpa !== "") params.set("minCgpa", filterValues.minCgpa);
    const query = params.toString();
    const data = await api(`/api/admin/students${query ? `?${query}` : ""}`);
    return Array.isArray(data) ? data : [];
  };

  const load = async (filterValues = activeFilters) => {
    setLoading(true);
    setError("");
    try {
      setRows(await fetchStudents(filterValues));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    let active = true;
    fetchStudents(emptyStudentFilters)
      .then((data) => {
        if (active) setRows(data);
      })
      .catch((err) => {
        if (active) setError(err.message);
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const handleSearch = (event) => {
    event.preventDefault();
    const nextFilters = { ...filters };
    setActiveFilters(nextFilters);
    load(nextFilters).catch((err) => setError(err.message));
  };

  const handleClearFilters = () => {
    const cleared = { ...emptyStudentFilters };
    setFilters(cleared);
    setActiveFilters(cleared);
    load(cleared).catch((err) => setError(err.message));
  };

  const submit = async (event) => {
    event.preventDefault();
    setSaving(true);
    setError("");
    setNotice("");
    const body = {
      name: form.name.trim(),
      email: form.email.trim(),
      department: form.department.trim(),
      cgpa: Number(form.cgpa)
    };
    if (form.password) {
      body.password = form.password;
    }
    try {
      if (editingId) {
        await api(`/api/admin/students/${editingId}`, {
          method: "PUT",
          body: JSON.stringify(body)
        });
        setNotice("Student updated.");
      } else {
        await api("/api/admin/students", {
          method: "POST",
          body: JSON.stringify(body)
        });
        setNotice("Student added. They can log in with the password you set.");
      }
      setForm(null);
      setEditingId(null);
      await load();
    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(false);
    }
  };

  const remove = async (id) => {
    setError("");
    setNotice("");
    try {
      await api(`/api/admin/students/${id}`, { method: "DELETE" });
      setConfirmDeleteId(null);
      setNotice("Student deleted.");
      await load();
    } catch (err) {
      setError(err.message);
    }
  };

  return (
    <PageShell
      title="Students"
      description="Create a login, search records, update profile details, or remove a student."
      error={error}
      notice={notice}
      onAdd={() => {
        setEditingId(null);
        setConfirmDeleteId(null);
        setError("");
        setNotice("");
        setForm({ ...emptyStudent });
      }}
    >
      {form && (
        <Editor
          title={editingId ? "Edit student" : "Add student"}
          onSubmit={submit}
          onCancel={() => setForm(null)}
          saving={saving}
        >
          <Field label="Full name">
            <input value={form.name} required maxLength={100} onChange={(e) => setForm({ ...form, name: e.target.value })} />
          </Field>
          <Field label="Email">
            <input type="email" value={form.email} required onChange={(e) => setForm({ ...form, email: e.target.value })} />
          </Field>
          <Field label="Department">
            <input value={form.department} maxLength={100} placeholder="Example: CSE" onChange={(e) => setForm({ ...form, department: e.target.value })} />
          </Field>
          <Field label="CGPA">
            <input type="number" min="0" max="10" step="0.01" required value={form.cgpa} onChange={(e) => setForm({ ...form, cgpa: e.target.value })} />
          </Field>
          <Field label={editingId ? "New password (optional)" : "Password"}>
            <input
              type="password"
              required={!editingId}
              minLength={form.password || !editingId ? 6 : undefined}
              maxLength={100}
              placeholder={editingId ? "Leave blank to keep current password" : "Minimum 6 characters"}
              value={form.password}
              onChange={(e) => setForm({ ...form, password: e.target.value })}
            />
          </Field>
        </Editor>
      )}
      <form className="admin-filter-bar" onSubmit={handleSearch}>
        <input
          type="search"
          aria-label="Search students by name or email"
          placeholder="Search name or email..."
          value={filters.keyword}
          onChange={(e) => setFilters({ ...filters, keyword: e.target.value })}
        />
        <input
          type="text"
          aria-label="Filter by department"
          placeholder="Department (e.g. CSE)"
          value={filters.department}
          onChange={(e) => setFilters({ ...filters, department: e.target.value })}
        />
        <input
          type="number"
          aria-label="Filter by minimum CGPA"
          min="0"
          max="10"
          step="0.01"
          placeholder="Min CGPA"
          value={filters.minCgpa}
          onChange={(e) => setFilters({ ...filters, minCgpa: e.target.value })}
        />
        <button className="admin-refresh-button" type="submit" disabled={loading}>
          Search
        </button>
        <button className="admin-secondary-button" type="button" onClick={handleClearFilters} disabled={loading}>
          Clear
        </button>
        <span className="admin-filter-count">
          {loading ? "Loading..." : `${rows.length} student${rows.length === 1 ? "" : "s"}`}
        </span>
      </form>
      <div className="admin-table-wrapper">
        <table className="admin-table">
          <thead>
            <tr>
              <th>ID</th>
              <th>Name</th>
              <th>Email</th>
              <th>Department</th>
              <th>CGPA</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            {loading ? (
              <tr><td colSpan="6" className="admin-loading">Loading students...</td></tr>
            ) : rows.length === 0 ? (
              <tr><td colSpan="6" className="admin-empty">No students found.</td></tr>
            ) : rows.map((student) => (
              <tr key={student.id}>
                <td>{student.id}</td>
                <td>{student.name}</td>
                <td>{student.email}</td>
                <td>{student.department || "Not specified"}</td>
                <td>{student.cgpa}</td>
                <td>
                  <div className="admin-action-cell">
                    {confirmDeleteId === student.id ? (
                      <>
                        <span className="admin-confirm-text">Delete login &amp; applications?</span>
                        <button className="admin-delete-button" type="button" onClick={() => remove(student.id)}>Confirm</button>
                        <button className="admin-secondary-button" type="button" onClick={() => setConfirmDeleteId(null)}>Cancel</button>
                      </>
                    ) : (
                      <>
                        <button className="admin-refresh-button" type="button" onClick={() => {
                          setConfirmDeleteId(null);
                          setEditingId(student.id);
                          setError("");
                          setNotice("");
                          setForm({
                            name: student.name || "",
                            email: student.email || "",
                            department: student.department || "",
                            cgpa: student.cgpa ?? "",
                            password: ""
                          });
                        }}>Edit</button>
                        <button className="admin-delete-button" type="button" onClick={() => setConfirmDeleteId(student.id)}>Delete</button>
                      </>
                    )}
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </PageShell>
  );
}

const emptyCompanyFilters = {
  keyword: "",
  location: ""
};

export function CompaniesPage() {
  const [rows, setRows] = useState([]);
  const [loading, setLoading] = useState(true);
  const [filters, setFilters] = useState({ ...emptyCompanyFilters });
  const [activeFilters, setActiveFilters] = useState({ ...emptyCompanyFilters });
  const [form, setForm] = useState(null);
  const [editingId, setEditingId] = useState(null);
  const [viewingCompany, setViewingCompany] = useState(null);
  const [confirmDeleteId, setConfirmDeleteId] = useState(null);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [saving, setSaving] = useState(false);

  const fetchCompanies = async (filterValues) => {
    const params = new URLSearchParams();
    if (filterValues.keyword.trim()) params.set("keyword", filterValues.keyword.trim());
    if (filterValues.location.trim()) params.set("location", filterValues.location.trim());
    const query = params.toString();
    const data = await api(`/api/companies${query ? `?${query}` : ""}`);
    return Array.isArray(data) ? data : [];
  };

  const load = async (filterValues = activeFilters) => {
    setLoading(true);
    setError("");
    try {
      setRows(await fetchCompanies(filterValues));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    let active = true;
    fetchCompanies(emptyCompanyFilters)
      .then((data) => {
        if (active) setRows(data);
      })
      .catch((err) => {
        if (active) setError(err.message);
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const handleSearch = (event) => {
    event.preventDefault();
    const nextFilters = { ...filters };
    setActiveFilters(nextFilters);
    load(nextFilters).catch((err) => setError(err.message));
  };

  const handleClearFilters = () => {
    const cleared = { ...emptyCompanyFilters };
    setFilters(cleared);
    setActiveFilters(cleared);
    load(cleared).catch((err) => setError(err.message));
  };

  const viewCompany = async (id) => {
    setError("");
    setForm(null);
    setConfirmDeleteId(null);
    try {
      const company = await api(`/api/companies/${id}`);
      setViewingCompany(company);
    } catch (err) {
      setError(err.message);
    }
  };

  const openEdit = (company) => {
    setViewingCompany(null);
    setConfirmDeleteId(null);
    setEditingId(company.id);
    setError("");
    setNotice("");
    setForm({
      name: company.name || "",
      location: company.location || "",
      website: company.website || "",
      description: company.description || ""
    });
  };

  const submit = async (event) => {
    event.preventDefault();
    setSaving(true);
    setError("");
    setNotice("");
    const body = {
      name: form.name.trim(),
      location: form.location.trim(),
      website: form.website.trim(),
      description: form.description.trim()
    };
    try {
      if (editingId) {
        const updated = await api(`/api/companies/${editingId}`, { method: "PUT", body: JSON.stringify(body) });
        if (viewingCompany?.id === editingId) {
          setViewingCompany(updated);
        }
        setNotice("Company updated.");
      } else {
        await api("/api/companies", { method: "POST", body: JSON.stringify(body) });
        setNotice("Company added.");
      }
      setForm(null);
      setEditingId(null);
      await load();
    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(false);
    }
  };

  const remove = async (id) => {
    setError("");
    setNotice("");
    try {
      await api(`/api/companies/${id}`, { method: "DELETE" });
      setConfirmDeleteId(null);
      if (viewingCompany?.id === id) {
        setViewingCompany(null);
      }
      setNotice("Company deleted.");
      await load();
    } catch (err) {
      setError(err.message);
    }
  };

  return (
    <PageShell
      title="Companies"
      description="Recruiting companies shown to students."
      error={error}
      notice={notice}
      onAdd={() => {
        setEditingId(null);
        setViewingCompany(null);
        setConfirmDeleteId(null);
        setError("");
        setNotice("");
        setForm({ ...emptyCompany });
      }}
    >
      {form && (
        <Editor title={editingId ? "Edit company" : "Add company"} onSubmit={submit} onCancel={() => setForm(null)} saving={saving}>
          <Field label="Name">
            <input required maxLength={150} value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
          </Field>
          <Field label="Location">
            <input required maxLength={150} value={form.location} onChange={(e) => setForm({ ...form, location: e.target.value })} />
          </Field>
          <Field label="Website">
            <input
              type="url"
              required
              pattern="https?://.+"
              placeholder="https://example.com"
              title="Enter a valid website starting with http:// or https://"
              value={form.website}
              onChange={(e) => setForm({ ...form, website: e.target.value })}
            />
          </Field>
          <Field label="Description">
            <textarea maxLength={1000} value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
          </Field>
        </Editor>
      )}
      {viewingCompany && (
        <div className="admin-detail-card">
          <div className="admin-detail-header">
            <h3>{viewingCompany.name}</h3>
            <div className="admin-action-cell">
              <button className="admin-refresh-button" type="button" onClick={() => openEdit(viewingCompany)}>Edit</button>
              <button className="admin-secondary-button" type="button" onClick={() => setViewingCompany(null)}>Close</button>
            </div>
          </div>
          <div className="admin-detail-grid">
            <div>
              <span>Company ID</span>
              <p>{viewingCompany.id}</p>
            </div>
            <div>
              <span>Location</span>
              <p>{viewingCompany.location || "Not specified"}</p>
            </div>
            <div className="admin-detail-full">
              <span>Website</span>
              <p>
                {viewingCompany.website ? (
                  <a className="admin-link" href={viewingCompany.website} target="_blank" rel="noreferrer">
                    {viewingCompany.website}
                  </a>
                ) : "Not specified"}
              </p>
            </div>
            <div className="admin-detail-full">
              <span>Description</span>
              <p>{viewingCompany.description || "No description available."}</p>
            </div>
          </div>
        </div>
      )}
      <form className="admin-filter-bar" onSubmit={handleSearch}>
        <input
          type="search"
          aria-label="Search companies by name, website, or description"
          placeholder="Search company name, website, or description..."
          value={filters.keyword}
          onChange={(e) => setFilters({ ...filters, keyword: e.target.value })}
        />
        <input
          type="text"
          aria-label="Filter companies by location"
          placeholder="Location (e.g. Bengaluru)"
          value={filters.location}
          onChange={(e) => setFilters({ ...filters, location: e.target.value })}
        />
        <button className="admin-refresh-button" type="submit" disabled={loading}>
          Search
        </button>
        <button className="admin-secondary-button" type="button" onClick={handleClearFilters} disabled={loading}>
          Clear
        </button>
        <span className="admin-filter-count">
          {loading ? "Loading..." : `${rows.length} compan${rows.length === 1 ? "y" : "ies"}`}
        </span>
      </form>
      <div className="admin-table-wrapper">
        <table className="admin-table">
          <thead>
            <tr><th>ID</th><th>Name</th><th>Location</th><th>Website</th><th>Actions</th></tr>
          </thead>
          <tbody>
            {loading ? (
              <tr><td colSpan="5" className="admin-loading">Loading companies...</td></tr>
            ) : rows.length === 0 ? (
              <tr><td colSpan="5" className="admin-empty">No companies found.</td></tr>
            ) : rows.map((company) => (
              <tr key={company.id}>
                <td>{company.id}</td>
                <td>{company.name}</td>
                <td>{company.location}</td>
                <td>
                  {company.website ? (
                    <a className="admin-link" href={company.website} target="_blank" rel="noreferrer">
                      {company.website}
                    </a>
                  ) : "Not specified"}
                </td>
                <td>
                  <div className="admin-action-cell">
                    {confirmDeleteId === company.id ? (
                      <>
                        <span className="admin-confirm-text">Delete company?</span>
                        <button className="admin-delete-button" type="button" onClick={() => remove(company.id)}>Confirm</button>
                        <button className="admin-secondary-button" type="button" onClick={() => setConfirmDeleteId(null)}>Cancel</button>
                      </>
                    ) : (
                      <>
                        <button className="admin-secondary-button" type="button" onClick={() => viewCompany(company.id)}>View</button>
                        <button className="admin-refresh-button" type="button" onClick={() => openEdit(company)}>Edit</button>
                        <button className="admin-delete-button" type="button" onClick={() => setConfirmDeleteId(company.id)}>Delete</button>
                      </>
                    )}
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </PageShell>
  );
}

export function JobsPage() {
  const [rows, setRows] = useState([]);
  const [companies, setCompanies] = useState([]);
  const [loading, setLoading] = useState(true);
  const [filters, setFilters] = useState({ ...emptyJobFilters });
  const [activeFilters, setActiveFilters] = useState({ ...emptyJobFilters });
  const [form, setForm] = useState(null);
  const [editingId, setEditingId] = useState(null);
  const [viewingJob, setViewingJob] = useState(null);
  const [confirmDeleteId, setConfirmDeleteId] = useState(null);
  const [togglingId, setTogglingId] = useState(null);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [saving, setSaving] = useState(false);

  const fetchJobs = async (filterValues) => {
    const params = new URLSearchParams();
    if (filterValues.keyword.trim()) params.set("keyword", filterValues.keyword.trim());
    if (filterValues.companyId) params.set("companyId", filterValues.companyId);
    if (filterValues.location.trim()) params.set("location", filterValues.location.trim());
    if (filterValues.jobType) params.set("jobType", filterValues.jobType);
    if (filterValues.active !== "") params.set("active", filterValues.active);
    const query = params.toString();
    const data = await api(`/api/jobs${query ? `?${query}` : ""}`);
    return Array.isArray(data) ? data : [];
  };

  const load = async (filterValues = activeFilters) => {
    setLoading(true);
    setError("");
    try {
      const [jobs, companyRows] = await Promise.all([
        fetchJobs(filterValues),
        api("/api/companies")
      ]);
      setRows(jobs);
      setCompanies(Array.isArray(companyRows) ? companyRows : []);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    let active = true;
    Promise.all([fetchJobs(emptyJobFilters), api("/api/companies")])
      .then(([jobs, companyRows]) => {
        if (!active) return;
        setRows(jobs);
        setCompanies(Array.isArray(companyRows) ? companyRows : []);
      })
      .catch((err) => {
        if (active) setError(err.message);
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const handleSearch = (event) => {
    event.preventDefault();
    const nextFilters = { ...filters };
    setActiveFilters(nextFilters);
    load(nextFilters).catch((err) => setError(err.message));
  };

  const handleClearFilters = () => {
    const cleared = { ...emptyJobFilters };
    setFilters(cleared);
    setActiveFilters(cleared);
    load(cleared).catch((err) => setError(err.message));
  };

  const openEdit = (job) => {
    setViewingJob(null);
    setConfirmDeleteId(null);
    setEditingId(job.id);
    setError("");
    setNotice("");
    setForm({
      title: job.title || "",
      description: job.description || "",
      location: job.location || "",
      jobType: job.jobType || "Full-time",
      salary: job.salary ?? "",
      companyId: job.companyId ? String(job.companyId) : "",
      eligibility: job.eligibility || "",
      requiredSkills: job.requiredSkills || "",
      applicationDeadline: job.applicationDeadline || "",
      active: job.active !== false
    });
  };

  const viewJob = async (id) => {
    setError("");
    setForm(null);
    setConfirmDeleteId(null);
    try {
      const job = await api(`/api/jobs/${id}`);
      setViewingJob(job);
    } catch (err) {
      setError(err.message);
    }
  };

  const buildPayload = (source) => ({
    title: source.title.trim(),
    description: source.description.trim(),
    location: source.location.trim(),
    jobType: source.jobType.trim(),
    salary: Number(source.salary),
    companyId: Number(source.companyId),
    eligibility: source.eligibility ? source.eligibility.trim() : "",
    requiredSkills: source.requiredSkills ? source.requiredSkills.trim() : "",
    applicationDeadline: source.applicationDeadline || null,
    active: source.active !== false
  });

  const submit = async (event) => {
    event.preventDefault();
    setSaving(true);
    setError("");
    setNotice("");
    const body = buildPayload(form);
    try {
      if (editingId) {
        const updated = await api(`/api/jobs/${editingId}`, { method: "PUT", body: JSON.stringify(body) });
        if (viewingJob?.id === editingId) {
          setViewingJob(updated);
        }
        setNotice("Job updated.");
      } else {
        await api("/api/jobs", { method: "POST", body: JSON.stringify(body) });
        setNotice("Job added.");
      }
      setForm(null);
      setEditingId(null);
      await load();
    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(false);
    }
  };

  const toggleActive = async (job) => {
    if (!job.companyId) {
      setError("Assign a company before updating job status.");
      return;
    }
    setTogglingId(job.id);
    setError("");
    setNotice("");
    try {
      const nextActive = job.active === false;
      const body = {
        title: job.title,
        description: job.description || "",
        location: job.location,
        jobType: job.jobType,
        salary: Number(job.salary ?? 0),
        companyId: Number(job.companyId),
        eligibility: job.eligibility || "",
        requiredSkills: job.requiredSkills || "",
        applicationDeadline: job.applicationDeadline || null,
        active: nextActive
      };
      const updated = await api(`/api/jobs/${job.id}`, { method: "PUT", body: JSON.stringify(body) });
      if (viewingJob?.id === job.id) {
        setViewingJob(updated);
      }
      setNotice(nextActive ? "Job marked active." : "Job marked inactive.");
      await load();
    } catch (err) {
      setError(err.message);
    } finally {
      setTogglingId(null);
    }
  };

  const remove = async (id) => {
    setError("");
    setNotice("");
    try {
      await api(`/api/jobs/${id}`, { method: "DELETE" });
      setConfirmDeleteId(null);
      if (viewingJob?.id === id) {
        setViewingJob(null);
      }
      setNotice("Job deleted.");
      await load();
    } catch (err) {
      setError(err.message);
    }
  };

  return (
    <PageShell
      title="Jobs"
      description="Openings students can search and apply for. Jobs with applications cannot be deleted—mark them inactive instead."
      error={error}
      notice={notice}
      onAdd={() => {
        setEditingId(null);
        setViewingJob(null);
        setConfirmDeleteId(null);
        setError("");
        setNotice("");
        setForm({ ...emptyJob, companyId: companies[0] ? String(companies[0].id) : "" });
      }}
    >
      {form && (
        <Editor title={editingId ? "Edit job" : "Add job"} onSubmit={submit} onCancel={() => setForm(null)} saving={saving}>
          <Field label="Title">
            <input required maxLength={150} value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} />
          </Field>
          <Field label="Company">
            <select required value={form.companyId} onChange={(e) => setForm({ ...form, companyId: e.target.value })}>
              <option value="">Select a company</option>
              {companies.map((company) => (
                <option key={company.id} value={company.id}>{company.name}</option>
              ))}
            </select>
          </Field>
          <Field label="Location">
            <input required value={form.location} onChange={(e) => setForm({ ...form, location: e.target.value })} />
          </Field>
          <Field label="Job type">
            <select required value={form.jobType} onChange={(e) => setForm({ ...form, jobType: e.target.value })}>
              {JOB_TYPES.map((type) => (
                <option key={type} value={type}>{type}</option>
              ))}
            </select>
          </Field>
          <Field label="Salary">
            <input required type="number" min="0" step="1" value={form.salary} onChange={(e) => setForm({ ...form, salary: e.target.value })} />
          </Field>
          <Field label="Application deadline">
            <input type="date" value={form.applicationDeadline} onChange={(e) => setForm({ ...form, applicationDeadline: e.target.value })} />
          </Field>
          <Field label="Eligibility criteria">
            <input maxLength={500} placeholder="e.g. CGPA >= 7.0, CSE/IT" value={form.eligibility} onChange={(e) => setForm({ ...form, eligibility: e.target.value })} />
          </Field>
          <Field label="Required skills">
            <input maxLength={500} placeholder="e.g. Java, Spring Boot, React" value={form.requiredSkills} onChange={(e) => setForm({ ...form, requiredSkills: e.target.value })} />
          </Field>
          <Field label="Status">
            <select value={form.active ? "true" : "false"} onChange={(e) => setForm({ ...form, active: e.target.value === "true" })}>
              <option value="true">Active</option>
              <option value="false">Inactive</option>
            </select>
          </Field>
          <Field label="Description">
            <textarea maxLength={2000} value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
          </Field>
        </Editor>
      )}
      {viewingJob && (
        <div className="admin-detail-card">
          <div className="admin-detail-header">
            <h3>{viewingJob.title}</h3>
            <div className="admin-action-cell">
              <span className={`admin-status ${viewingJob.active === false ? "rejected" : "selected"}`}>
                {viewingJob.active === false ? "INACTIVE" : "ACTIVE"}
              </span>
              <button
                className="admin-secondary-button"
                type="button"
                disabled={togglingId === viewingJob.id}
                onClick={() => toggleActive(viewingJob)}
              >
                {viewingJob.active === false ? "Activate" : "Deactivate"}
              </button>
              <button className="admin-refresh-button" type="button" onClick={() => openEdit(viewingJob)}>Edit</button>
              <button className="admin-secondary-button" type="button" onClick={() => setViewingJob(null)}>Close</button>
            </div>
          </div>
          <div className="admin-detail-grid">
            <div>
              <span>Job ID</span>
              <p>{viewingJob.id}</p>
            </div>
            <div>
              <span>Company</span>
              <p>{viewingJob.companyName || "Not specified"}</p>
            </div>
            <div>
              <span>Location</span>
              <p>{viewingJob.location || "Not specified"}</p>
            </div>
            <div>
              <span>Job Type</span>
              <p>{viewingJob.jobType || "Not specified"}</p>
            </div>
            <div>
              <span>Salary</span>
              <p>{viewingJob.salary != null ? `₹${Number(viewingJob.salary).toLocaleString("en-IN")}` : "Not specified"}</p>
            </div>
            <div>
              <span>Application Deadline</span>
              <p>{viewingJob.applicationDeadline || "No deadline"}</p>
            </div>
            <div>
              <span>Eligibility</span>
              <p>{viewingJob.eligibility || "Not specified"}</p>
            </div>
            <div>
              <span>Required Skills</span>
              <p>{viewingJob.requiredSkills || "Not specified"}</p>
            </div>
            <div className="admin-detail-full">
              <span>Description</span>
              <p>{viewingJob.description || "No description available."}</p>
            </div>
          </div>
        </div>
      )}
      <form className="admin-filter-bar" onSubmit={handleSearch}>
        <input
          type="search"
          aria-label="Search jobs by title, company, or skills"
          placeholder="Search title, company, or skills..."
          value={filters.keyword}
          onChange={(e) => setFilters({ ...filters, keyword: e.target.value })}
        />
        <select
          aria-label="Filter jobs by company"
          value={filters.companyId}
          onChange={(e) => setFilters({ ...filters, companyId: e.target.value })}
        >
          <option value="">All companies</option>
          {companies.map((company) => (
            <option key={company.id} value={company.id}>{company.name}</option>
          ))}
        </select>
        <input
          type="text"
          aria-label="Filter jobs by location"
          placeholder="Location"
          value={filters.location}
          onChange={(e) => setFilters({ ...filters, location: e.target.value })}
        />
        <select
          aria-label="Filter jobs by job type"
          value={filters.jobType}
          onChange={(e) => setFilters({ ...filters, jobType: e.target.value })}
        >
          <option value="">All types</option>
          {JOB_TYPES.map((type) => (
            <option key={type} value={type}>{type}</option>
          ))}
        </select>
        <select
          aria-label="Filter jobs by status"
          value={filters.active}
          onChange={(e) => setFilters({ ...filters, active: e.target.value })}
        >
          <option value="">All statuses</option>
          <option value="true">Active</option>
          <option value="false">Inactive</option>
        </select>
        <button className="admin-refresh-button" type="submit" disabled={loading}>Search</button>
        <button className="admin-secondary-button" type="button" onClick={handleClearFilters} disabled={loading}>Clear</button>
        <span className="admin-filter-count">
          {loading ? "Loading..." : `${rows.length} job${rows.length === 1 ? "" : "s"}`}
        </span>
      </form>
      <div className="admin-table-wrapper">
        <table className="admin-table">
          <thead>
            <tr><th>ID</th><th>Title</th><th>Company</th><th>Location</th><th>Type</th><th>Salary</th><th>Deadline</th><th>Status</th><th>Actions</th></tr>
          </thead>
          <tbody>
            {loading ? (
              <tr><td colSpan="9" className="admin-loading">Loading jobs...</td></tr>
            ) : rows.length === 0 ? (
              <tr><td colSpan="9" className="admin-empty">No jobs found.</td></tr>
            ) : rows.map((job) => (
              <tr key={job.id}>
                <td>{job.id}</td>
                <td>{job.title}</td>
                <td>{job.companyName || "Not specified"}</td>
                <td>{job.location}</td>
                <td>{job.jobType}</td>
                <td>{job.salary != null ? `₹${Number(job.salary).toLocaleString("en-IN")}` : "N/A"}</td>
                <td>{job.applicationDeadline || "Open"}</td>
                <td>
                  <span className={`admin-status ${job.active === false ? "rejected" : "selected"}`}>
                    {job.active === false ? "INACTIVE" : "ACTIVE"}
                  </span>
                </td>
                <td>
                  <div className="admin-action-cell">
                    {confirmDeleteId === job.id ? (
                      <>
                        <span className="admin-confirm-text">Delete job?</span>
                        <button className="admin-delete-button" type="button" onClick={() => remove(job.id)}>Confirm</button>
                        <button className="admin-secondary-button" type="button" onClick={() => setConfirmDeleteId(null)}>Cancel</button>
                      </>
                    ) : (
                      <>
                        <button className="admin-secondary-button" type="button" onClick={() => viewJob(job.id)}>View</button>
                        <button className="admin-refresh-button" type="button" onClick={() => openEdit(job)}>Edit</button>
                        <button
                          className="admin-secondary-button"
                          type="button"
                          disabled={togglingId === job.id}
                          onClick={() => toggleActive(job)}
                        >
                          {job.active === false ? "Activate" : "Deactivate"}
                        </button>
                        <button className="admin-delete-button" type="button" onClick={() => setConfirmDeleteId(job.id)}>Delete</button>
                      </>
                    )}
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </PageShell>
  );
}

export function PlacementsPage() {
  const [rows, setRows] = useState([]);
  const [loading, setLoading] = useState(true);
  const [filters, setFilters] = useState({ ...emptyPlacementFilters });
  const [activeFilters, setActiveFilters] = useState({ ...emptyPlacementFilters });
  const [form, setForm] = useState(null);
  const [editingId, setEditingId] = useState(null);
  const [viewingPlacement, setViewingPlacement] = useState(null);
  const [confirmDeleteId, setConfirmDeleteId] = useState(null);
  const [togglingId, setTogglingId] = useState(null);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [saving, setSaving] = useState(false);

  const fetchPlacements = async (filterValues) => {
    const params = new URLSearchParams();
    if (filterValues.keyword.trim()) params.set("keyword", filterValues.keyword.trim());
    if (filterValues.status) params.set("status", filterValues.status);
    if (filterValues.driveDate) params.set("driveDate", filterValues.driveDate);
    if (filterValues.active !== "") params.set("active", filterValues.active);
    const query = params.toString();
    const data = await api(`/api/placements${query ? `?${query}` : ""}`);
    return Array.isArray(data) ? data : [];
  };

  const load = async (filterValues = activeFilters) => {
    setLoading(true);
    setError("");
    try {
      setRows(await fetchPlacements(filterValues));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    let active = true;
    fetchPlacements(emptyPlacementFilters)
      .then((data) => {
        if (active) setRows(data);
      })
      .catch((err) => {
        if (active) setError(err.message);
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const handleSearch = (event) => {
    event.preventDefault();
    const nextFilters = { ...filters };
    setActiveFilters(nextFilters);
    load(nextFilters).catch((err) => setError(err.message));
  };

  const handleClearFilters = () => {
    const cleared = { ...emptyPlacementFilters };
    setFilters(cleared);
    setActiveFilters(cleared);
    load(cleared).catch((err) => setError(err.message));
  };

  const openEdit = (placement) => {
    setViewingPlacement(null);
    setConfirmDeleteId(null);
    setEditingId(placement.id);
    setError("");
    setNotice("");
    setForm({
      companyName: placement.companyName || "",
      jobRole: placement.jobRole || "",
      location: placement.location || "",
      salary: placement.salary ?? "",
      eligibility: placement.eligibility || "",
      requiredSkills: placement.requiredSkills || "",
      driveDate: placement.driveDate || "",
      registrationDeadline: placement.registrationDeadline || "",
      status: placement.status || "UPCOMING",
      active: placement.active !== false,
      description: placement.description || ""
    });
  };

  const viewPlacement = async (id) => {
    setError("");
    setForm(null);
    setConfirmDeleteId(null);
    try {
      const placement = await api(`/api/placements/${id}`);
      setViewingPlacement(placement);
    } catch (err) {
      setError(err.message);
    }
  };

  const submit = async (event) => {
    event.preventDefault();
    if (form.driveDate && form.registrationDeadline && form.registrationDeadline > form.driveDate) {
      setError("Registration deadline cannot be after the drive date.");
      return;
    }
    setSaving(true);
    setError("");
    setNotice("");
    const body = {
      companyName: form.companyName.trim(),
      jobRole: form.jobRole.trim(),
      location: form.location.trim(),
      salary: Number(form.salary),
      eligibility: form.eligibility.trim(),
      requiredSkills: form.requiredSkills.trim(),
      driveDate: form.driveDate || null,
      registrationDeadline: form.registrationDeadline || null,
      status: form.status || "UPCOMING",
      active: form.active !== false,
      description: form.description.trim()
    };
    try {
      if (editingId) {
        const updated = await api(`/api/placements/${editingId}`, { method: "PUT", body: JSON.stringify(body) });
        if (viewingPlacement?.id === editingId) {
          setViewingPlacement(updated);
        }
        setNotice("Placement record updated.");
      } else {
        await api("/api/placements", { method: "POST", body: JSON.stringify(body) });
        setNotice("Placement record added.");
      }
      setForm(null);
      setEditingId(null);
      await load();
    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(false);
    }
  };

  const toggleActive = async (placement) => {
    setTogglingId(placement.id);
    setError("");
    setNotice("");
    try {
      const nextActive = placement.active === false;
      const body = {
        companyName: placement.companyName,
        jobRole: placement.jobRole,
        location: placement.location,
        salary: Number(placement.salary ?? 0),
        eligibility: placement.eligibility || "",
        requiredSkills: placement.requiredSkills || "",
        driveDate: placement.driveDate || null,
        registrationDeadline: placement.registrationDeadline || null,
        status: placement.status || "UPCOMING",
        active: nextActive,
        description: placement.description || ""
      };
      const updated = await api(`/api/placements/${placement.id}`, { method: "PUT", body: JSON.stringify(body) });
      if (viewingPlacement?.id === placement.id) {
        setViewingPlacement(updated);
      }
      setNotice(nextActive ? "Placement announcement activated." : "Placement announcement deactivated.");
      await load();
    } catch (err) {
      setError(err.message);
    } finally {
      setTogglingId(null);
    }
  };

  const remove = async (id) => {
    setError("");
    setNotice("");
    try {
      await api(`/api/placements/${id}`, { method: "DELETE" });
      setConfirmDeleteId(null);
      if (viewingPlacement?.id === id) {
        setViewingPlacement(null);
      }
      setNotice("Placement record deleted.");
      await load();
    } catch (err) {
      setError(err.message);
    }
  };

  return (
    <PageShell
      title="Placements"
      description="Standalone placement drive announcements shown to students (inactive announcements are hidden from students)."
      error={error}
      notice={notice}
      onAdd={() => {
        setEditingId(null);
        setViewingPlacement(null);
        setConfirmDeleteId(null);
        setError("");
        setNotice("");
        setForm({ ...emptyPlacement });
      }}
    >
      {form && (
        <Editor title={editingId ? "Edit placement" : "Add placement"} onSubmit={submit} onCancel={() => setForm(null)} saving={saving}>
          <Field label="Company">
            <input required maxLength={150} value={form.companyName} onChange={(e) => setForm({ ...form, companyName: e.target.value })} />
          </Field>
          <Field label="Drive title / Role">
            <input required maxLength={150} value={form.jobRole} onChange={(e) => setForm({ ...form, jobRole: e.target.value })} />
          </Field>
          <Field label="Location">
            <input required maxLength={150} value={form.location} onChange={(e) => setForm({ ...form, location: e.target.value })} />
          </Field>
          <Field label="Salary">
            <input required type="number" min="0" step="1" value={form.salary} onChange={(e) => setForm({ ...form, salary: e.target.value })} />
          </Field>
          <Field label="Drive date">
            <input type="date" value={form.driveDate} onChange={(e) => setForm({ ...form, driveDate: e.target.value })} />
          </Field>
          <Field label="Registration deadline">
            <input type="date" value={form.registrationDeadline} onChange={(e) => setForm({ ...form, registrationDeadline: e.target.value })} />
          </Field>
          <Field label="Drive status">
            <select value={form.status} onChange={(e) => setForm({ ...form, status: e.target.value })}>
              {PLACEMENT_STATUSES.map((status) => (
                <option key={status} value={status}>{status}</option>
              ))}
            </select>
          </Field>
          <Field label="Visibility">
            <select value={form.active ? "true" : "false"} onChange={(e) => setForm({ ...form, active: e.target.value === "true" })}>
              <option value="true">Active (visible to students)</option>
              <option value="false">Inactive (hidden from students)</option>
            </select>
          </Field>
          <Field label="Eligibility">
            <input maxLength={500} placeholder="e.g. CGPA >= 7.0, final year" value={form.eligibility} onChange={(e) => setForm({ ...form, eligibility: e.target.value })} />
          </Field>
          <Field label="Required skills">
            <input maxLength={500} placeholder="e.g. Java, SQL, Communication" value={form.requiredSkills} onChange={(e) => setForm({ ...form, requiredSkills: e.target.value })} />
          </Field>
          <Field label="Description">
            <textarea maxLength={2000} value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
          </Field>
        </Editor>
      )}
      {viewingPlacement && (
        <div className="admin-detail-card">
          <div className="admin-detail-header">
            <h3>{viewingPlacement.jobRole} — {viewingPlacement.companyName}</h3>
            <div className="admin-action-cell">
              <span className={`admin-status ${placementStatusClass(viewingPlacement.status)}`}>
                {viewingPlacement.status || "UPCOMING"}
              </span>
              <span className={`admin-status ${viewingPlacement.active === false ? "rejected" : "selected"}`}>
                {viewingPlacement.active === false ? "INACTIVE" : "ACTIVE"}
              </span>
              <button
                className="admin-secondary-button"
                type="button"
                disabled={togglingId === viewingPlacement.id}
                onClick={() => toggleActive(viewingPlacement)}
              >
                {viewingPlacement.active === false ? "Activate" : "Deactivate"}
              </button>
              <button className="admin-refresh-button" type="button" onClick={() => openEdit(viewingPlacement)}>Edit</button>
              <button className="admin-secondary-button" type="button" onClick={() => setViewingPlacement(null)}>Close</button>
            </div>
          </div>
          <div className="admin-detail-grid">
            <div>
              <span>Placement ID</span>
              <p>{viewingPlacement.id}</p>
            </div>
            <div>
              <span>Location</span>
              <p>{viewingPlacement.location || "Not specified"}</p>
            </div>
            <div>
              <span>Salary</span>
              <p>{viewingPlacement.salary != null ? `₹${Number(viewingPlacement.salary).toLocaleString("en-IN")}` : "Not specified"}</p>
            </div>
            <div>
              <span>Drive Date</span>
              <p>{viewingPlacement.driveDate || "To be announced"}</p>
            </div>
            <div>
              <span>Registration Deadline</span>
              <p>{viewingPlacement.registrationDeadline || "Not specified"}</p>
            </div>
            <div>
              <span>Eligibility</span>
              <p>{viewingPlacement.eligibility || "Not specified"}</p>
            </div>
            <div className="admin-detail-full">
              <span>Required Skills</span>
              <p>{viewingPlacement.requiredSkills || "Not specified"}</p>
            </div>
            <div className="admin-detail-full">
              <span>Description</span>
              <p>{viewingPlacement.description || "No description available."}</p>
            </div>
          </div>
        </div>
      )}
      <form className="admin-filter-bar" onSubmit={handleSearch}>
        <input
          type="search"
          aria-label="Search placements"
          placeholder="Search company, role, location, or skills..."
          value={filters.keyword}
          onChange={(e) => setFilters({ ...filters, keyword: e.target.value })}
        />
        <select
          aria-label="Filter placements by status"
          value={filters.status}
          onChange={(e) => setFilters({ ...filters, status: e.target.value })}
        >
          <option value="">All statuses</option>
          {PLACEMENT_STATUSES.map((status) => (
            <option key={status} value={status}>{status}</option>
          ))}
        </select>
        <input
          type="date"
          aria-label="Filter placements by drive date"
          value={filters.driveDate}
          onChange={(e) => setFilters({ ...filters, driveDate: e.target.value })}
        />
        <select
          aria-label="Filter placements by visibility"
          value={filters.active}
          onChange={(e) => setFilters({ ...filters, active: e.target.value })}
        >
          <option value="">All visibility</option>
          <option value="true">Active</option>
          <option value="false">Inactive</option>
        </select>
        <button className="admin-refresh-button" type="submit" disabled={loading}>Search</button>
        <button className="admin-secondary-button" type="button" onClick={handleClearFilters} disabled={loading}>Clear</button>
        <span className="admin-filter-count">
          {loading ? "Loading..." : `${rows.length} drive${rows.length === 1 ? "" : "s"}`}
        </span>
      </form>
      <div className="admin-table-wrapper">
        <table className="admin-table">
          <thead>
            <tr><th>ID</th><th>Company</th><th>Role</th><th>Location</th><th>Salary</th><th>Drive Date</th><th>Deadline</th><th>Status</th><th>Visibility</th><th>Actions</th></tr>
          </thead>
          <tbody>
            {loading ? (
              <tr><td colSpan="10" className="admin-loading">Loading placements...</td></tr>
            ) : rows.length === 0 ? (
              <tr><td colSpan="10" className="admin-empty">No placement records found.</td></tr>
            ) : rows.map((placement) => (
              <tr key={placement.id}>
                <td>{placement.id}</td>
                <td>{placement.companyName}</td>
                <td>{placement.jobRole}</td>
                <td>{placement.location}</td>
                <td>{placement.salary != null ? `₹${Number(placement.salary).toLocaleString("en-IN")}` : "N/A"}</td>
                <td>{placement.driveDate || "TBA"}</td>
                <td>{placement.registrationDeadline || "Open"}</td>
                <td>
                  <span className={`admin-status ${placementStatusClass(placement.status)}`}>
                    {placement.status || "UPCOMING"}
                  </span>
                </td>
                <td>
                  <span className={`admin-status ${placement.active === false ? "rejected" : "selected"}`}>
                    {placement.active === false ? "INACTIVE" : "ACTIVE"}
                  </span>
                </td>
                <td>
                  <div className="admin-action-cell">
                    {confirmDeleteId === placement.id ? (
                      <>
                        <span className="admin-confirm-text">Delete drive?</span>
                        <button className="admin-delete-button" type="button" onClick={() => remove(placement.id)}>Confirm</button>
                        <button className="admin-secondary-button" type="button" onClick={() => setConfirmDeleteId(null)}>Cancel</button>
                      </>
                    ) : (
                      <>
                        <button className="admin-secondary-button" type="button" onClick={() => viewPlacement(placement.id)}>View</button>
                        <button className="admin-refresh-button" type="button" onClick={() => openEdit(placement)}>Edit</button>
                        <button
                          className="admin-secondary-button"
                          type="button"
                          disabled={togglingId === placement.id}
                          onClick={() => toggleActive(placement)}
                        >
                          {placement.active === false ? "Activate" : "Deactivate"}
                        </button>
                        <button className="admin-delete-button" type="button" onClick={() => setConfirmDeleteId(placement.id)}>Delete</button>
                      </>
                    )}
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </PageShell>
  );
}
