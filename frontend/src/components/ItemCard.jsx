import { Link } from 'react-router-dom'
import { Calendar, MapPin, Package, Tag } from 'lucide-react'
import { resolveAssetUrl } from '../services/apiClient'
import { formatCategory, formatDate } from '../utils/formatters'
import StatusBadge from './StatusBadge'

export default function ItemCard({ item }) {
  const imageSrc = resolveAssetUrl(item.imageUrl)

  return (
    <Link to={`/items/${item.id}`} className="item-card">
      <div className="item-card-media">
        {imageSrc ? (
          <img src={imageSrc} alt={item.title} loading="lazy" />
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 6 }}>
            <Package size={32} strokeWidth={1.5} />
            <span style={{ fontSize: '0.78rem' }}>No photo provided</span>
          </div>
        )}
        <div className="item-card-badges">
          <StatusBadge value={item.type} />
          <StatusBadge value={item.status} />
        </div>
      </div>

      <div className="item-card-body">
        <span className="item-card-code">{item.publicCode}</span>
        <h3 className="item-card-title">{item.title}</h3>
        <p className="item-card-desc">{item.description}</p>

        <div className="item-card-meta">
          <div className="meta-line">
            <Tag size={14} />
            <span>{formatCategory(item.category)}</span>
          </div>
          <div className="meta-line">
            <MapPin size={14} />
            <span>{item.location}</span>
          </div>
          <div className="meta-line">
            <Calendar size={14} />
            <span>
              {item.type === 'LOST' ? 'Lost' : 'Found'} on {formatDate(item.incidentDate)}
            </span>
          </div>
        </div>
      </div>
    </Link>
  )
}
