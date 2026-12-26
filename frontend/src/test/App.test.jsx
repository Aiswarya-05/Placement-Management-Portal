import { describe, it, expect, vi, beforeEach } from 'vitest'
import { render, screen, fireEvent, waitFor } from '@testing-library/react'
import axios from 'axios'
import App from '../App'

vi.mock('axios')

function makeJwt(payload) {
  const header = btoa(JSON.stringify({ alg: 'HS256', typ: 'JWT' }))
  const body = btoa(JSON.stringify(payload))
  return `${header}.${body}.signature`
}

describe('App authentication and routing', () => {
  beforeEach(() => {
    localStorage.clear()
    sessionStorage.clear()
    vi.clearAllMocks()
  })

  it('renders login form and validates registration inputs', async () => {
    render(<App />)
    expect(screen.getByRole('heading', { name: /Placement Portal/i })).toBeInTheDocument()

    fireEvent.click(screen.getByText(/Register/i))
    expect(screen.getByText(/Create your student account/i)).toBeInTheDocument()

    fireEvent.change(screen.getByPlaceholderText(/Enter your full name/i), { target: { value: 'A' } })
    fireEvent.change(screen.getByPlaceholderText(/Enter your email/i), { target: { value: 'test@example.com' } })
    fireEvent.change(screen.getByPlaceholderText(/Enter your password/i), { target: { value: '123456' } })
    fireEvent.click(screen.getByRole('button', { name: /^Register$/i }))

    expect(await screen.findByText(/Enter your full name/i)).toBeInTheDocument()
    expect(axios.post).not.toHaveBeenCalled()

    fireEvent.change(screen.getByPlaceholderText(/Enter your full name/i), { target: { value: 'Ananya Rao' } })
    fireEvent.change(screen.getByPlaceholderText(/Enter your password/i), { target: { value: '123' } })
    fireEvent.click(screen.getByRole('button', { name: /^Register$/i }))

    expect(await screen.findByText(/Password must be at least 6 characters/i)).toBeInTheDocument()
    expect(axios.post).not.toHaveBeenCalled()
  })

  it('logs in student with plain-string JWT and renders student portal', async () => {
    const token = makeJwt({
      sub: 'ananya@example.com',
      role: 'STUDENT',
      exp: Math.floor(Date.now() / 1000) + 3600,
    })

    axios.post.mockResolvedValueOnce({ data: token })
    axios.interceptors = {
      response: { use: vi.fn(() => 1), eject: vi.fn() },
    }
    axios.get.mockImplementation((url) => {
      if (url.includes('/api/students/profile')) {
        return Promise.resolve({
          data: { id: 1, name: 'Ananya', email: 'ananya@example.com', department: 'CSE', cgpa: 8.8 },
        })
      }
      if (url.includes('/api/students/dashboard')) {
        return Promise.resolve({
          data: {
            studentName: 'Ananya',
            totalJobs: 4,
            totalApplications: 1,
            underReview: 0,
            shortlisted: 1,
            selected: 0,
            rejected: 0,
          },
        })
      }
      return Promise.resolve({ data: [] })
    })

    render(<App />)

    fireEvent.change(screen.getByPlaceholderText(/Enter your email/i), { target: { value: 'ananya@example.com' } })
    fireEvent.change(screen.getByPlaceholderText(/Enter your password/i), { target: { value: 'Password123' } })
    fireEvent.click(screen.getByRole('button', { name: /^Login$/i }))

    expect(await screen.findByText(/Student Portal/i)).toBeInTheDocument()
    expect(localStorage.getItem('token')).toBe(token)
  })

  it('clears expired JWT from localStorage on load', () => {
    const expired = makeJwt({
      sub: 'expired@example.com',
      role: 'STUDENT',
      exp: Math.floor(Date.now() / 1000) - 60,
    })
    localStorage.setItem('token', expired)

    render(<App />)

    expect(screen.getByRole('heading', { name: /Placement Portal/i })).toBeInTheDocument()
    expect(localStorage.getItem('token')).toBeNull()
  })

  it('displays backend error on invalid login', async () => {
    axios.post.mockRejectedValueOnce({
      response: { status: 401, data: { message: 'Invalid email or password' } },
    })

    render(<App />)
    fireEvent.change(screen.getByPlaceholderText(/Enter your email/i), { target: { value: 'bad@example.com' } })
    fireEvent.change(screen.getByPlaceholderText(/Enter your password/i), { target: { value: 'wrongpass' } })
    fireEvent.click(screen.getByRole('button', { name: /^Login$/i }))

    await waitFor(() => {
      expect(screen.getByText(/Invalid email or password/i)).toBeInTheDocument()
    })
    expect(localStorage.getItem('token')).toBeNull()
  })

  it('hides Register in Admin Login mode and rejects STUDENT tokens without storing them', async () => {
    const studentToken = makeJwt({
      sub: 'student@example.com',
      role: 'STUDENT',
      exp: Math.floor(Date.now() / 1000) + 3600,
    })
    axios.post.mockResolvedValueOnce({ data: studentToken })

    render(<App />)

    fireEvent.click(screen.getByRole('tab', { name: /Admin Login/i }))
    expect(screen.getByText(/Sign in to manage students, companies, jobs, and placements\./i)).toBeInTheDocument()
    expect(screen.queryByText(/Don't have an account\?/i)).not.toBeInTheDocument()

    fireEvent.change(screen.getByPlaceholderText(/Enter your email/i), { target: { value: 'student@example.com' } })
    fireEvent.change(screen.getByPlaceholderText(/Enter your password/i), { target: { value: 'Password123' } })
    fireEvent.click(screen.getByRole('button', { name: /Login as Admin/i }))

    expect(await screen.findByText(/This account is not an administrator\./i)).toBeInTheDocument()
    expect(localStorage.getItem('token')).toBeNull()
  })

  it('logs in ADMIN account in Admin Login mode and stores token', async () => {
    const adminToken = makeJwt({
      sub: 'admin@gmail.com',
      role: 'ADMIN',
      exp: Math.floor(Date.now() / 1000) + 3600,
    })
    axios.post.mockResolvedValueOnce({ data: adminToken })
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: async () => [],
      text: async () => '[]',
    })

    render(<App />)

    fireEvent.click(screen.getByRole('tab', { name: /Admin Login/i }))
    fireEvent.change(screen.getByPlaceholderText(/Enter your email/i), { target: { value: 'admin@gmail.com' } })
    fireEvent.change(screen.getByPlaceholderText(/Enter your password/i), { target: { value: 'AdminPass123' } })
    fireEvent.click(screen.getByRole('button', { name: /Login as Admin/i }))

    await waitFor(() => {
      expect(localStorage.getItem('token')).toBe(adminToken)
    })
  })
})
