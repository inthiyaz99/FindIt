export const ITEM_CATEGORIES = [
  { value: 'ELECTRONICS', label: 'Electronics' },
  { value: 'DOCUMENTS', label: 'Documents' },
  { value: 'ACCESSORIES', label: 'Accessories' },
  { value: 'CLOTHING', label: 'Clothing' },
  { value: 'PERSONAL_ITEMS', label: 'Personal Items' },
  { value: 'KEYS', label: 'Keys' },
  { value: 'BAGS', label: 'Bags & Wallets' },
  { value: 'OTHER', label: 'Other' },
]

export function formatCategory(category) {
  const found = ITEM_CATEGORIES.find((c) => c.value === category)
  return found ? found.label : category || 'Other'
}

export function formatDate(value) {
  if (!value) return '—'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return String(value)
  return date.toLocaleDateString(undefined, {
    year: 'numeric',
    month: 'short',
    day: 'numeric',
  })
}

export function formatDateTime(value) {
  if (!value) return '—'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return String(value)
  return date.toLocaleString(undefined, {
    month: 'short',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  })
}
