import { describe, it, expect, vi, beforeEach } from 'vitest'
import { render, screen, fireEvent } from '@testing-library/react'
import { StudentsPage, CompaniesPage, JobsPage, PlacementsPage } from '../admin/AdminPages'

function mockFetchJson(handler) {
  globalThis.fetch = vi.fn(async (url, options = {}) => {
    const result = await handler(url, options)
    const status = result.status ?? 200
    const body = result.body ?? null
    return {
      ok: status >= 200 && status < 300,
      status,
      text: async () => (typeof body === 'string' ? body : body == null ? '' : JSON.stringify(body)),
    }
  })
}

describe('Admin management pages', () => {
  beforeEach(() => {
    localStorage.setItem('token', 'admin.jwt.token')
    vi.clearAllMocks()
  })

  it('StudentsPage lists students and uses inline delete confirmation', async () => {
    mockFetchJson((url, options) => {
      if (options.method === 'DELETE') {
        return { body: 'Student deleted successfully' }
      }
      return {
        body: [
          { id: 1, name: 'Alice Smith', email: 'alice@example.com', department: 'CSE', cgpa: 8.9 },
        ],
      }
    })

    render(<StudentsPage />)
    expect(await screen.findByText('Alice Smith')).toBeInTheDocument()
    expect(screen.getByText('1 student')).toBeInTheDocument()

    fireEvent.click(screen.getByRole('button', { name: /^Delete$/i }))
    expect(screen.getByText(/Delete login & applications\?/i)).toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: /^Cancel$/i }))
    expect(screen.queryByText(/Delete login & applications\?/i)).not.toBeInTheDocument()
  })

  it('CompaniesPage shows company details and handles 409 conflict on delete', async () => {
    const company = {
      id: 2,
      name: 'Acme Corp',
      location: 'Bengaluru',
      website: 'https://acme.example.com',
      description: 'Cloud company',
    }
    mockFetchJson((url, options) => {
      if (options.method === 'DELETE') {
        return { status: 409, body: { message: "Delete this company's jobs before deleting the company" } }
      }
      if (url.endsWith('/api/companies/2')) {
        return { body: company }
      }
      return { body: [company] }
    })

    render(<CompaniesPage />)
    expect(await screen.findByText('Acme Corp')).toBeInTheDocument()

    fireEvent.click(screen.getByRole('button', { name: /^View$/i }))
    expect(await screen.findByText('Cloud company')).toBeInTheDocument()

    fireEvent.click(screen.getByRole('button', { name: /^Delete$/i }))
    fireEvent.click(screen.getByRole('button', { name: /^Confirm$/i }))
    expect(await screen.findByText(/Delete this company's jobs before deleting the company/i)).toBeInTheDocument()
  })

  it('JobsPage lists jobs and displays active/inactive badges', async () => {
    mockFetchJson((url) => {
      if (url.includes('/api/companies')) {
        return { body: [{ id: 1, name: 'Acme Corp' }] }
      }
      return {
        body: [
          {
            id: 5,
            title: 'Java Developer',
            companyId: 1,
            companyName: 'Acme Corp',
            location: 'Bengaluru',
            jobType: 'Full-time',
            salary: 900000,
            applicationDeadline: '2099-05-01',
            active: true,
          },
        ],
      }
    })

    render(<JobsPage />)
    expect(await screen.findByText('Java Developer')).toBeInTheDocument()
    expect(screen.getByText('ACTIVE')).toBeInTheDocument()
    expect(screen.getByText('2099-05-01')).toBeInTheDocument()
  })

  it('PlacementsPage rejects registration deadline after drive date', async () => {
    mockFetchJson(() => ({ body: [] }))

    const { container } = render(<PlacementsPage />)
    expect(await screen.findByText(/No placement records found\./i)).toBeInTheDocument()

    fireEvent.click(screen.getByRole('button', { name: /^Add$/i }))

    const textInputs = container.querySelectorAll('form.admin-form input')
    // Order: Company, Role, Location, Salary, Drive date, Registration deadline, ...
    fireEvent.change(textInputs[0], { target: { value: 'TechNova' } })
    fireEvent.change(textInputs[1], { target: { value: 'Engineer Drive' } })
    fireEvent.change(textInputs[2], { target: { value: 'Chennai' } })
    fireEvent.change(textInputs[3], { target: { value: '700000' } })
    fireEvent.change(textInputs[4], { target: { value: '2027-01-10' } })
    fireEvent.change(textInputs[5], { target: { value: '2027-01-20' } })

    fireEvent.click(screen.getByRole('button', { name: /^Save$/i }))
    expect(await screen.findByText(/Registration deadline cannot be after the drive date/i)).toBeInTheDocument()
  })
})
