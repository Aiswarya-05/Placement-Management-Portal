import { describe, it, expect, vi, beforeEach } from 'vitest'
import { render, screen, fireEvent, waitFor } from '@testing-library/react'
import axios from 'axios'
import Dashboard from '../Dashboard'

vi.mock('axios')

describe('Student Dashboard flows', () => {
  beforeEach(() => {
    localStorage.setItem('token', 'fake.jwt.token')
    vi.clearAllMocks()
    axios.interceptors = {
      response: { use: vi.fn(() => 1), eject: vi.fn() },
    }
  })

  it('loads overview, searches jobs, views details, and applies', async () => {
    const jobs = [
      {
        id: 10,
        title: 'Backend Engineer',
        companyName: 'Acme Corp',
        location: 'Bengaluru',
        jobType: 'Full-time',
        salary: 1200000,
        eligibility: 'CGPA >= 7.5',
        requiredSkills: 'Java, Spring Boot',
        applicationDeadline: '2099-12-31',
        active: true,
        description: 'Build APIs',
      },
      {
        id: 11,
        title: 'Closed Role',
        companyName: 'Globex',
        location: 'Pune',
        jobType: 'Full-time',
        salary: 600000,
        active: false,
      },
    ]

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
            totalJobs: 2,
            totalApplications: 0,
            underReview: 0,
            shortlisted: 0,
            selected: 0,
            rejected: 0,
          },
        })
      }
      if (url.includes('/api/jobs')) {
        return Promise.resolve({ data: jobs })
      }
      if (url.includes('/api/companies')) {
        return Promise.resolve({ data: [{ id: 1, name: 'Acme Corp' }] })
      }
      if (url.includes('/api/applications/my-applications')) {
        return Promise.resolve({ data: [] })
      }
      return Promise.resolve({ data: [] })
    })

    axios.post.mockResolvedValueOnce({ data: { id: 99, status: 'APPLIED' } })

    render(<Dashboard />)
    expect(await screen.findByText(/Welcome back, Ananya!/i)).toBeInTheDocument()

    // Navigate to Available Jobs
    fireEvent.click(screen.getByRole('button', { name: /Available Jobs/i }))
    expect(await screen.findByText('Backend Engineer')).toBeInTheDocument()
    expect(screen.getByText('Closed Role')).toBeInTheDocument()

    // Closed job apply button is disabled
    expect(screen.getByRole('button', { name: /^Inactive$/i })).toBeDisabled()

    // View details modal
    fireEvent.click(screen.getAllByRole('button', { name: /View Details/i })[0])
    expect(await screen.findByText(/Build APIs/i)).toBeInTheDocument()

    // Close modal and apply on card
    fireEvent.click(screen.getByRole('button', { name: /^Close$/i }))
    fireEvent.click(screen.getByRole('button', { name: /Apply Now/i }))

    await waitFor(() => {
      expect(screen.getByText(/Application submitted successfully!/i)).toBeInTheDocument()
    })
    expect(screen.getByRole('button', { name: /Already Applied/i })).toBeDisabled()
  })

  it('displays applications with status timeline and details modal', async () => {
    const appRecord = {
      id: 42,
      jobId: 10,
      jobTitle: 'Backend Engineer',
      companyName: 'Acme Corp',
      location: 'Bengaluru',
      status: 'SHORTLISTED',
      appliedAt: '2026-12-01T10:00:00',
      statusHistory: [
        { status: 'APPLIED', changedAt: '2026-12-01T10:00:00' },
        { status: 'SHORTLISTED', changedAt: '2026-12-02T10:00:00' },
      ],
    }

    axios.get.mockImplementation((url) => {
      if (url.includes('/api/students/profile')) {
        return Promise.resolve({
          data: { id: 1, name: 'Ananya', email: 'ananya@example.com', department: 'CSE', cgpa: 8.8 },
        })
      }
      if (url.includes('/api/students/dashboard')) {
        return Promise.resolve({ data: { totalJobs: 1, totalApplications: 1, underReview: 0, shortlisted: 1, selected: 0, rejected: 0 } })
      }
      if (url.includes('/api/applications/my-applications')) {
        return Promise.resolve({ data: [appRecord] })
      }
      if (url.includes('/api/applications/42')) {
        return Promise.resolve({ data: appRecord })
      }
      return Promise.resolve({ data: [] })
    })

    render(<Dashboard />)
    expect(await screen.findByText(/Welcome back, Ananya!/i)).toBeInTheDocument()

    fireEvent.click(screen.getAllByRole('button', { name: /My Applications/i })[0])
    expect(await screen.findByText('Backend Engineer')).toBeInTheDocument()

    fireEvent.click(screen.getByRole('button', { name: /View Details/i }))
    expect(await screen.findByText(/Status History/i)).toBeInTheDocument()
  })
})
