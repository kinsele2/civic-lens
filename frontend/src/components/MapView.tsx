import { useEffect, useRef, useCallback } from 'react'
import mapboxgl from 'mapbox-gl'
import 'mapbox-gl/dist/mapbox-gl.css'

const MAPBOX_TOKEN = import.meta.env.VITE_MAPBOX_TOKEN as string

const IRELAND_CENTER: [number, number] = [-8.2, 53.4]
const IRELAND_ZOOM = 6.5

interface MapViewProps {
  onCouncilSelect: (slug: string | null) => void
  selectedCouncil: string | null
}

const WICKLOW_COUNTY = 'WICKLOW'


export function MapView({ onCouncilSelect, selectedCouncil }: MapViewProps) {
  const containerRef = useRef<HTMLDivElement>(null)
  const mapRef = useRef<mapboxgl.Map | null>(null)
  const tooltipRef = useRef<mapboxgl.Popup | null>(null)
  // Keep a ref so the click handler always sees the current value without recreating the map
  const selectedCouncilRef = useRef(selectedCouncil)
  useEffect(() => { selectedCouncilRef.current = selectedCouncil }, [selectedCouncil])

  const handleMapLoad = useCallback((map: mapboxgl.Map) => {
    fetch('/counties.geojson')
      .then(r => r.ok ? r.json() : null)
      .then(geojson => {
        if (!geojson) return

        map.addSource('counties', {
          type: 'geojson',
          data: geojson,
          generateId: true,
        })

        // Wicklow — accent blue, brightens on hover
        map.addLayer({
          id: 'wicklow-fill',
          type: 'fill',
          source: 'counties',
          filter: ['==', ['get', 'COUNTY'], WICKLOW_COUNTY],
          paint: {
            'fill-color': '#4a9eff',
            'fill-opacity': ['case',
              ['boolean', ['feature-state', 'hover'], false], 0.45, 0
            ],
          },
        })

        // County borders
        map.addLayer({
          id: 'counties-line',
          type: 'line',
          source: 'counties',
          paint: {
            'line-color': '#3a4a3a',
            'line-width': 0.8,
          },
        })

        // Thicker border on Wicklow when selected
        map.addLayer({
          id: 'wicklow-line',
          type: 'line',
          source: 'counties',
          filter: ['==', ['get', 'COUNTY'], WICKLOW_COUNTY],
          paint: {
            'line-color': '#4a9eff',
            'line-width': 1.5,
            'line-opacity': 0.7,
          },
        })

        let hoveredId: number | null = null

        map.on('mousemove', 'wicklow-fill', e => {
          map.getCanvas().style.cursor = 'pointer'
          if (e.features && e.features.length > 0) {
            if (hoveredId !== null) {
              map.setFeatureState({ source: 'counties', id: hoveredId }, { hover: false })
            }
            hoveredId = e.features[0].id as number
            map.setFeatureState({ source: 'counties', id: hoveredId }, { hover: true })

            tooltipRef.current
              ?.setLngLat(e.lngLat)
              .setHTML('<div style="color:#fff;background:#13131a;padding:6px 10px;border-radius:6px;font-size:13px;font-family:system-ui">Wicklow County Council</div>')
              .addTo(map)
          }
        })

        map.on('mouseleave', 'wicklow-fill', () => {
          map.getCanvas().style.cursor = ''
          if (hoveredId !== null) {
            map.setFeatureState({ source: 'counties', id: hoveredId }, { hover: false })
            hoveredId = null
          }
          tooltipRef.current?.remove()
        })

        map.on('click', 'wicklow-fill', () => {
          onCouncilSelect(selectedCouncilRef.current === 'wicklow' ? null : 'wicklow')
        })
      })
      .catch(() => {
        // Map still renders without county overlays
      })
  }, [onCouncilSelect])  // selectedCouncil intentionally excluded — using ref instead

  useEffect(() => {
    if (!containerRef.current) return
    if (!MAPBOX_TOKEN) {
      console.warn('VITE_MAPBOX_TOKEN not set — map will not render')
      return
    }

    mapboxgl.accessToken = MAPBOX_TOKEN

    const map = new mapboxgl.Map({
      container: containerRef.current,
      style: 'mapbox://styles/mapbox/outdoors-v12',
      center: IRELAND_CENTER,
      zoom: IRELAND_ZOOM,
      attributionControl: false,
    })

    tooltipRef.current = new mapboxgl.Popup({
      closeButton: false,
      closeOnClick: false,
      offset: 10,
    })

    map.on('load', () => handleMapLoad(map))
    mapRef.current = map

    return () => {
      tooltipRef.current?.remove()
      map.remove()
    }
  }, [handleMapLoad])

  if (!MAPBOX_TOKEN) {
    return (
      <div className="w-full h-full flex items-center justify-center bg-[#0a0a0f] text-[#4a9eff]">
        <div className="text-center">
          <div className="text-lg font-medium mb-2">Mapbox token not configured</div>
          <div className="text-sm opacity-60">Set VITE_MAPBOX_TOKEN in frontend/.env</div>
        </div>
      </div>
    )
  }

  return <div ref={containerRef} className="w-full h-full" />
}
