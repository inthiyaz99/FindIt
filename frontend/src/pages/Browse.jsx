import { useCallback, useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { PlusCircle, RotateCcw, Search } from 'lucide-react'
import { itemService } from '../services/itemService'
import { ITEM_CATEGORIES } from '../utils/formatters'
import ItemCard from '../components/ItemCard'
import EmptyState from '../components/EmptyState'
import LoadingSpinner from '../components/LoadingSpinner'
import Pagination from '../components/Pagination'

export default function Browse() {
  const [searchParams, setSearchParams] = useSearchParams()

  const [q, setQ] = useState(searchParams.get('q') || '')
  const [type, setType] = useState(searchParams.get('type') || '')
  const [category, setCategory] = useState(searchParams.get('category') || '')
  const [location, setLocation] = useState(searchParams.get('location') || '')
  const [status, setStatus] = useState(searchParams.get('status') || 'ACTIVE')
  const [sort, setSort] = useState(searchParams.get('sort') || 'newest')
  const [page, setPage] = useState(Number(searchParams.get('page') || 0))

  const [data, setData] = useState({ content: [], totalElements: 0, totalPages: 0, page: 0 })
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const fetchItems = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      const result = await itemService.searchItems({
        q: searchParams.get('q') || '',
        type: searchParams.get('type') || '',
        category: searchParams.get('category') || '',
        location: searchParams.get('location') || '',
        status: searchParams.get('status') || 'ACTIVE',
        sort: searchParams.get('sort') || 'newest',
        page: Number(searchParams.get('page') || 0),
        size: 12,
      })
      setData(result)
    } catch (err) {
      setError(err.message || 'Failed to load items.')
    } finally {
      setLoading(false)
    }
  }, [searchParams])

  useEffect(() => {
    const timer = setTimeout(() => {
      fetchItems()
    }, 0)
    return () => clearTimeout(timer)
  }, [fetchItems])

  function applyFilters(overrides = {}) {
    const next = {
      q,
      type,
      category,
      location,
      status,
      sort,
      page: 0,
      ...overrides,
    }
    const params = {}
    Object.entries(next).forEach(([k, v]) => {
      if (v !== '' && v !== null && v !== undefined && !(k === 'page' && v === 0)) {
        params[k] = String(v)
      }
    })
    setPage(next.page)
    setSearchParams(params)
  }

  function handleReset() {
    setQ('')
    setType('')
    setCategory('')
    setLocation('')
    setStatus('ACTIVE')
    setSort('newest')
    setPage(0)
    setSearchParams({})
  }

  function handleSubmit(e) {
    e.preventDefault()
    applyFilters({ page: 0 })
  }

  return (
    <div className="container page-section">
      <div className="page-header">
        <div>
          <h1 className="page-title">Browse Lost &amp; Found Items</h1>
          <p className="page-subtitle">
            Search verified community listings. Public view hides personal contact information.
          </p>
        </div>
        <Link to="/report" className="btn btn-primary">
          <PlusCircle size={16} /> Report an Item
        </Link>
      </div>

      <form className="filter-bar" onSubmit={handleSubmit}>
        <input
          type="text"
          className="form-control"
          placeholder="Search by item name, keyword, or code..."
          value={q}
          onChange={(e) => setQ(e.target.value)}
        />

        <select
          className="form-control"
          value={type}
          onChange={(e) => {
            setType(e.target.value)
            applyFilters({ type: e.target.value, page: 0 })
          }}
          aria-label="Filter by type"
        >
          <option value="">All Types</option>
          <option value="LOST">Lost Items</option>
          <option value="FOUND">Found Items</option>
        </select>

        <select
          className="form-control"
          value={category}
          onChange={(e) => {
            setCategory(e.target.value)
            applyFilters({ category: e.target.value, page: 0 })
          }}
          aria-label="Filter by category"
        >
          <option value="">All Categories</option>
          {ITEM_CATEGORIES.map((c) => (
            <option key={c.value} value={c.value}>
              {c.label}
            </option>
          ))}
        </select>

        <input
          type="text"
          className="form-control"
          placeholder="Location..."
          value={location}
          onChange={(e) => setLocation(e.target.value)}
          aria-label="Filter by location"
        />

        <select
          className="form-control"
          value={`${status}:${sort}`}
          onChange={(e) => {
            const [nextStatus, nextSort] = e.target.value.split(':')
            setStatus(nextStatus)
            setSort(nextSort)
            applyFilters({ status: nextStatus, sort: nextSort, page: 0 })
          }}
          aria-label="Status and Sort"
        >
          <option value="ACTIVE:newest">Active · Newest</option>
          <option value="ACTIVE:oldest">Active · Oldest</option>
          <option value="ACTIVE:incidentDateDesc">Active · Recent Incident</option>
          <option value="ACTIVE:incidentDateAsc">Active · Earliest Incident</option>
          <option value="RETURNED:newest">Returned Items</option>
        </select>

        <div style={{ display: 'flex', gap: 8 }}>
          <button type="submit" className="btn btn-primary">
            <Search size={15} /> Filter
          </button>
          <button type="button" className="btn btn-secondary" onClick={handleReset} title="Reset filters">
            <RotateCcw size={15} />
          </button>
        </div>
      </form>

      {loading ? (
        <LoadingSpinner label="Searching listings..." />
      ) : error ? (
        <div className="alert alert-error">{error}</div>
      ) : data.content.length === 0 ? (
        <EmptyState
          icon={Search}
          title="No matching items found"
          description="Try adjusting your search keywords, location, or category filters."
          action={
            <button type="button" className="btn btn-secondary btn-sm" onClick={handleReset}>
              Clear All Filters
            </button>
          }
        />
      ) : (
        <>
          <div style={{ marginBottom: 16, fontSize: '0.9rem', color: 'var(--text-muted)' }}>
            Showing <strong>{data.content.length}</strong> of <strong>{data.totalElements}</strong>{' '}
            {data.totalElements === 1 ? 'listing' : 'listings'}
          </div>

          <div className="items-grid">
            {data.content.map((item) => (
              <ItemCard key={item.id} item={item} />
            ))}
          </div>

          <Pagination
            page={page}
            totalPages={data.totalPages}
            onPageChange={(nextPage) => applyFilters({ page: nextPage })}
          />
        </>
      )}
    </div>
  )
}
