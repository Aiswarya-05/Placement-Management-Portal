
import { lazy, Suspense, useState } from "react";
import axios from "axios";
import { API_URL } from "./admin/api";
import "./App.css";

const Dashboard = lazy(() => import("./Dashboard"));
const AdminDashboard = lazy(() => import("./AdminDashboard"));

// Decode JWT, verify expiration, and extract user role
const getRoleFromToken = (token) => {
  try {
    if (!token) return "";

    const parts = token.split(".");
    if (parts.length !== 3) return "";

    const base64 = parts[1]
      .replace(/-/g, "+")
      .replace(/_/g, "/");

    const decoded = atob(base64);

    const data = JSON.parse(decoded);

    if (typeof data.exp === "number" && data.exp * 1000 <= Date.now()) {
      return "";
    }

    return (data.role || "").replace(/^ROLE_/, "").toUpperCase();

  } catch (error) {
    console.error("JWT decoding error:", error);
    return "";
  }
};

function App() {
  const [loginMode, setLoginMode] = useState("STUDENT");
  const [isRegister, setIsRegister] = useState(false);

  const [userRole, setUserRole] = useState(() => {
    const token = localStorage.getItem("token");

    const role = getRoleFromToken(token);

    if (token && !role) {
      localStorage.removeItem("token");
    }

    return role;
  });

  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");

  const [message, setMessage] = useState(() => {
    const notice = sessionStorage.getItem("authNotice");
    if (notice) {
      sessionStorage.removeItem("authNotice");
      return notice;
    }
    return "";
  });
  const [loading, setLoading] = useState(false);

  // Student Login
  const handleLogin = async (e) => {
    e.preventDefault();

    setLoading(true);
    setMessage("Logging in...");

    try {
      const response = await axios.post(
        `${API_URL}/api/auth/login`,
        { email: email.trim(), password }
      );

      const token =
        typeof response.data === "string"
          ? response.data.replace(/^"|"$/g, "").trim()
          : response.data.token;

      if (!token) {
        throw new Error("JWT token was not received.");
      }

      const role = getRoleFromToken(token);

      if (role !== "ADMIN" && role !== "STUDENT") {
        throw new Error("Invalid user role in JWT token.");
      }

      if (loginMode === "ADMIN" && role !== "ADMIN") {
        throw new Error("This account is not an administrator.");
      }

      localStorage.setItem("token", token);

      setUserRole(role);

    } catch (error) {
      console.error("Login error:", error);

      const data = error.response?.data;

      setMessage(
        typeof data === "string"
          ? data
          : data?.message ||
            data?.error ||
            error.message ||
            "Login failed."
      );

    } finally {
      setLoading(false);
    }
  };

  // Student Registration
  const handleRegister = async (e) => {
    e.preventDefault();

    if (name.trim().length < 2) {
      setMessage("Enter your full name.");
      return;
    }

    if (password.length < 6) {
      setMessage("Password must be at least 6 characters.");
      return;
    }

    setLoading(true);
    setMessage("Creating your account...");

    try {
      await axios.post(
        `${API_URL}/api/auth/register`,
        {
          name: name.trim(),
          email: email.trim(),
          password
        }
      );

      setMessage("Registration successful! Please login.");

      setIsRegister(false);
      setName("");
      setPassword("");

    } catch (error) {
      console.error("Registration error:", error);

      const data = error.response?.data;

      setMessage(
        typeof data === "string"
          ? data
          : data?.message ||
            data?.error ||
            "Registration failed."
      );

    } finally {
      setLoading(false);
    }
  };

  // Role-based Dashboard Navigation (lazy-loaded to keep login bundle small)
  if (userRole === "ADMIN") {
    return (
      <Suspense fallback={<div className="login-container"><p>Loading admin portal...</p></div>}>
        <AdminDashboard />
      </Suspense>
    );
  }

  if (userRole === "STUDENT") {
    return (
      <Suspense fallback={<div className="login-container"><p>Loading student portal...</p></div>}>
        <Dashboard />
      </Suspense>
    );
  }

  return (
    <div className="login-container">
      <div className="login-card">

        <h1>Placement Portal</h1>

        <div className="login-mode-toggle" role="tablist" aria-label="Login role selection">
          <button
            type="button"
            role="tab"
            aria-selected={loginMode === "STUDENT"}
            className={`login-mode-btn ${loginMode === "STUDENT" ? "active" : ""}`}
            onClick={() => {
              setLoginMode("STUDENT");
              setMessage("");
            }}
          >
            Student Login
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={loginMode === "ADMIN"}
            className={`login-mode-btn ${loginMode === "ADMIN" ? "active" : ""}`}
            onClick={() => {
              setLoginMode("ADMIN");
              setIsRegister(false);
              setMessage("");
            }}
          >
            Admin Login
          </button>
        </div>

        <p>
          {loginMode === "ADMIN"
            ? "Sign in to manage students, companies, jobs, and placements."
            : isRegister
              ? "Create your student account"
              : "Welcome back! Please login to continue."}
        </p>

        <form onSubmit={loginMode === "STUDENT" && isRegister ? handleRegister : handleLogin}>

          {loginMode === "STUDENT" && isRegister && (
            <>
              <label>Full Name</label>

              <input
                type="text"
                placeholder="Enter your full name"
                value={name}
                onChange={(e) => setName(e.target.value)}
                required
              />
            </>
          )}

          <label>Email Address</label>

          <input
            type="email"
            placeholder="Enter your email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            required
          />

          <label>Password</label>

          <input
            type="password"
            placeholder="Enter your password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            required
          />

          <button type="submit" disabled={loading}>
            {loading
              ? "Please wait..."
              : loginMode === "ADMIN"
                ? "Login as Admin"
                : isRegister
                  ? "Register"
                  : "Login"}
          </button>

        </form>

        {loginMode === "STUDENT" && (
          <p className="register-text">
            {isRegister
              ? "Already have an account?"
              : "Don't have an account?"}

            <a
              href="#"
              onClick={(e) => {
                e.preventDefault();
                setIsRegister(!isRegister);
                setMessage("");
              }}
            >
              {isRegister ? " Login" : " Register"}
            </a>
          </p>
        )}

        {message && (
          <p className="login-message">{message}</p>
        )}

      </div>
    </div>
  );
}

export default App;
